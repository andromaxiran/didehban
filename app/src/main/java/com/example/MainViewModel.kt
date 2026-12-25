package com.example

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DetectionEventEntity
import com.example.data.model.AlarmTone
import com.example.data.model.DetectedObjectBox
import com.example.data.model.DetectionCategory
import com.example.data.model.GuardSettings
import com.example.data.model.SmsStatus
import com.example.engine.PersianUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class AlertBannerState(
    val category: DetectionCategory,
    val title: String,
    val subtitle: String,
    val smsStatus: SmsStatus,
    val timestampMillis: Long
)

data class MonitorUiState(
    val isArmed: Boolean = false,
    val activeBoxes: List<DetectedObjectBox> = emptyList(),
    val frameWidth: Int = 1,
    val frameHeight: Int = 1,
    val inferenceTimeMs: Long = 0L,
    val detectorReady: Boolean = false,
    val detectorError: String? = null,
    val lastBannerAlert: AlertBannerState? = null,
    val cooldownRemainingSeconds: Map<DetectionCategory, Int> = emptyMap(),
    val totalEventsToday: Int = 0,
    val useFrontCamera: Boolean = false,
    val flashEnabled: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DidehbanApp
    private val repository = app.detectionRepository
    private val settingsStore = app.settingsStore
    private val alarmPlayer = app.alarmPlayer
    private val smsAlertSender = app.smsAlertSender
    val evidenceStorage = app.evidenceStorage

    val settings: StateFlow<GuardSettings> = settingsStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GuardSettings()
        )

    val allEvents: StateFlow<List<DetectionEventEntity>> = repository.allEvents
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedLogFilter = MutableStateFlow<DetectionCategory?>(null)
    val selectedLogFilter: StateFlow<DetectionCategory?> = _selectedLogFilter.asStateFlow()

    val filteredEvents: StateFlow<List<DetectionEventEntity>> = combine(
        allEvents,
        _selectedLogFilter
    ) { events, filter ->
        if (filter == null) events else events.filter { it.category == filter }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _monitorState = MutableStateFlow(MonitorUiState())
    val monitorState: StateFlow<MonitorUiState> = _monitorState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val lastAlertTimeByCategory = ConcurrentHashMap<DetectionCategory, Long>()
    private val lastAutoPhotoTimeByCategory = ConcurrentHashMap<DetectionCategory, Long>()

    @Volatile
    private var latestFrameBitmap: Bitmap? = null

    init {
        // Track today's count reactively
        viewModelScope.launch {
            allEvents.collect { events ->
                val now = System.currentTimeMillis()
                val todayCount = events.count { PersianUtils.isSameDay(it.timestampMillis, now) }
                _monitorState.update { it.copy(totalEventsToday = todayCount) }
            }
        }

        // Update live per-category cooldown ticker every second
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val cooldownMs = settings.value.cooldownSeconds * 1000L
                val remainingMap = mutableMapOf<DetectionCategory, Int>()
                for ((cat, lastTime) in lastAlertTimeByCategory) {
                    val leftMs = cooldownMs - (now - lastTime)
                    if (leftMs > 0) {
                        remainingMap[cat] = ((leftMs + 999L) / 1000L).toInt()
                    }
                }
                _monitorState.update { state ->
                    val clearedBanner = state.lastBannerAlert?.let { banner ->
                        if (now - banner.timestampMillis > 5500L) null else banner
                    }
                    state.copy(
                        cooldownRemainingSeconds = remainingMap,
                        lastBannerAlert = clearedBanner
                    )
                }
            }
        }
    }

    fun observeEvent(id: Long): Flow<DetectionEventEntity?> = repository.observeEventById(id)

    fun setLogFilter(category: DetectionCategory?) {
        _selectedLogFilter.value = category
    }

    fun toggleArmed() {
        val next = !_monitorState.value.isArmed
        _monitorState.update { it.copy(isArmed = next) }
        val msg = if (next) "نگهبانی فعال شد — در حال پایش هوشمند" else "نگهبانی متوقف شد"
        _snackbarMessage.tryEmit(msg)
    }

    fun toggleCameraLens() {
        _monitorState.update {
            it.copy(
                useFrontCamera = !it.useFrontCamera,
                flashEnabled = if (!it.useFrontCamera) false else it.flashEnabled
            )
        }
    }

    fun toggleFlash() {
        if (_monitorState.value.useFrontCamera) {
            _snackbarMessage.tryEmit("چراغ قوه فقط برای دوربین پشت فعال است")
            return
        }
        _monitorState.update { it.copy(flashEnabled = !it.flashEnabled) }
    }

    fun toggleAlarmQuick() {
        val next = !settings.value.alarmEnabled
        viewModelScope.launch {
            settingsStore.setAlarmEnabled(next)
            _snackbarMessage.tryEmit(if (next) "آژیر هشدار روشن شد" else "آژیر هشدار خاموش شد")
        }
    }

    fun toggleQuickCategory(category: DetectionCategory) {
        viewModelScope.launch {
            settingsStore.toggleCategory(category)
        }
    }

    fun updateSettings(newSettings: GuardSettings) {
        viewModelScope.launch {
            settingsStore.update(newSettings)
            _snackbarMessage.tryEmit("تنظیمات با موفقیت ذخیره شد")
        }
    }

    fun onDetectorError(message: String?) {
        _monitorState.update {
            it.copy(
                detectorReady = message == null,
                detectorError = message
            )
        }
    }

    fun onFrameProcessed(
        boxes: List<DetectedObjectBox>,
        frameWidth: Int,
        frameHeight: Int,
        inferenceTimeMs: Long,
        frameBitmap: Bitmap?,
        error: String?
    ) {
        if (frameBitmap != null && !frameBitmap.isRecycled) {
            latestFrameBitmap = frameBitmap.copy(Bitmap.Config.ARGB_8888, false)
        }

        _monitorState.update {
            it.copy(
                activeBoxes = boxes,
                frameWidth = frameWidth.coerceAtLeast(1),
                frameHeight = frameHeight.coerceAtLeast(1),
                inferenceTimeMs = inferenceTimeMs,
                detectorReady = error == null,
                detectorError = error
            )
        }

        val currentSettings = settings.value
        if (boxes.isEmpty()) return

        val now = System.currentTimeMillis()
        val cooldownMs = currentSettings.cooldownSeconds * 1000L

        if (!_monitorState.value.isArmed) {
            // Even before pressing "شروع نگهبانی", automatically capture a photo (no alarm/SMS)
            // whenever a vehicle or person is detected, using a smart cooldown to avoid flooding storage.
            if (!currentSettings.autoCaptureEnabled) return
            val photoCooldownMs = currentSettings.cooldownSeconds.coerceIn(10, 30) * 1000L
            val autoPhotoCandidate = boxes
                .filter {
                    (it.category == DetectionCategory.VEHICLE || it.category == DetectionCategory.PERSON) &&
                        it.confidence >= currentSettings.confidenceThreshold
                }
                .sortedWith(
                    compareByDescending<DetectedObjectBox> { categoryPriority(it.category) }
                        .thenByDescending { it.confidence }
                )
                .firstOrNull { box ->
                    val lastPhoto = lastAutoPhotoTimeByCategory[box.category] ?: 0L
                    now - lastPhoto >= photoCooldownMs
                } ?: return

            lastAutoPhotoTimeByCategory[autoPhotoCandidate.category] = now
            val snapshotCopy = frameBitmap?.let {
                if (!it.isRecycled) it.copy(Bitmap.Config.ARGB_8888, false) else null
            } ?: return

            captureAutoEvidenceOnly(
                primaryBox = autoPhotoCandidate,
                allBoxes = boxes,
                snapshotBitmap = snapshotCopy,
                currentSettings = currentSettings,
                timestampMillis = now
            )
            return
        }

        // Armed mode: find highest-priority eligible detection that passed alert cooldown
        val candidate = boxes
            .filter {
                it.category in currentSettings.activeCategories &&
                    it.confidence >= currentSettings.confidenceThreshold
            }
            .sortedWith(
                compareByDescending<DetectedObjectBox> { categoryPriority(it.category) }
                    .thenByDescending { it.confidence }
            )
            .firstOrNull { box ->
                val lastTime = lastAlertTimeByCategory[box.category] ?: 0L
                now - lastTime >= cooldownMs
            } ?: return

        lastAlertTimeByCategory[candidate.category] = now
        lastAutoPhotoTimeByCategory[candidate.category] = now
        val snapshotCopy = frameBitmap?.let {
            if (!it.isRecycled) it.copy(Bitmap.Config.ARGB_8888, false) else null
        }
        triggerAlertWorkflow(
            primaryBox = candidate,
            allBoxes = boxes,
            snapshotBitmap = snapshotCopy,
            currentSettings = currentSettings,
            timestampMillis = now
        )
    }

    private fun captureAutoEvidenceOnly(
        primaryBox: DetectedObjectBox,
        allBoxes: List<DetectedObjectBox>,
        snapshotBitmap: Bitmap,
        currentSettings: GuardSettings,
        timestampMillis: Long
    ) {
        val shamsiStamp = PersianUtils.formatDateTime(timestampMillis)
        val confidenceText = PersianUtils.formatPercent(primaryBox.confidence)
        viewModelScope.launch(Dispatchers.IO) {
            val event = DetectionEventEntity(
                categoryKey = primaryBox.category.name,
                persianLabel = primaryBox.persianLabel,
                rawLabel = primaryBox.rawLabel,
                confidence = primaryBox.confidence,
                timestampMillis = timestampMillis,
                imagePath = null,
                postName = currentSettings.postName,
                alarmPlayed = false,
                smsStatusKey = SmsStatus.MANUAL.name,
                smsRecipient = currentSettings.supervisorPhone,
                smsBody = "ثبت خودکار تصویر ${primaryBox.persianLabel} ($confidenceText) در ${currentSettings.postName} - $shamsiStamp"
            )
            repository.saveEvent(event, snapshotBitmap, allBoxes)
            snapshotBitmap.recycle()
            _snackbarMessage.tryEmit("عکس ${primaryBox.persianLabel} با تاریخ شمسی ثبت شد")
        }
    }

    private fun categoryPriority(category: DetectionCategory): Int = when (category) {
        DetectionCategory.VEHICLE -> 4
        DetectionCategory.PERSON -> 3
        DetectionCategory.ANIMAL -> 2
        DetectionCategory.OTHER -> 1
    }

    private fun triggerAlertWorkflow(
        primaryBox: DetectedObjectBox,
        allBoxes: List<DetectedObjectBox>,
        snapshotBitmap: Bitmap?,
        currentSettings: GuardSettings,
        timestampMillis: Long
    ) {
        val alertPhrase = currentSettings.messageFor(primaryBox.category)
        val shamsiDateText = PersianUtils.formatShamsiDate(timestampMillis)
        val timeText = PersianUtils.formatShortTime(timestampMillis)
        val confidenceText = PersianUtils.formatPercent(primaryBox.confidence)
        val smsBody = buildString {
            append("هشدار دیده‌بان (")
            append(currentSettings.postName)
            append("): ")
            append(alertPhrase)
            append(" | ")
            append(primaryBox.persianLabel)
            append(" ")
            append(confidenceText)
            append(" - ")
            append(shamsiDateText)
            append(" ساعت ")
            append(timeText)
        }

        // Play audio alarm + vibration immediately
        if (currentSettings.alarmEnabled) {
            viewModelScope.launch {
                alarmPlayer.playAlert(currentSettings.alarmTone, currentSettings.vibrateEnabled)
            }
        }

        // Send SMS and persist event with annotated JPEG
        viewModelScope.launch(Dispatchers.IO) {
            val smsResultStatus = if (currentSettings.smsEnabled) {
                smsAlertSender.sendSms(currentSettings.supervisorPhone, smsBody).status
            } else {
                SmsStatus.DISABLED
            }

            val event = DetectionEventEntity(
                categoryKey = primaryBox.category.name,
                persianLabel = primaryBox.persianLabel,
                rawLabel = primaryBox.rawLabel,
                confidence = primaryBox.confidence,
                timestampMillis = timestampMillis,
                imagePath = null,
                postName = currentSettings.postName,
                alarmPlayed = currentSettings.alarmEnabled,
                smsStatusKey = smsResultStatus.name,
                smsRecipient = currentSettings.supervisorPhone,
                smsBody = smsBody
            )

            val shouldCapture = currentSettings.autoCaptureEnabled ||
                primaryBox.category == DetectionCategory.VEHICLE ||
                primaryBox.category == DetectionCategory.PERSON
            val bitmapToSave = if (shouldCapture) snapshotBitmap else null
            repository.saveEvent(event, bitmapToSave, allBoxes)
            snapshotBitmap?.recycle()

            _monitorState.update {
                it.copy(
                    lastBannerAlert = AlertBannerState(
                        category = primaryBox.category,
                        title = alertPhrase,
                        subtitle = "${primaryBox.persianLabel} • اطمینان $confidenceText • ساعت $timeText",
                        smsStatus = smsResultStatus,
                        timestampMillis = timestampMillis
                    )
                )
            }
        }
    }

    fun captureManualSnapshot() {
        val frame = latestFrameBitmap
        if (frame == null || frame.isRecycled) {
            _snackbarMessage.tryEmit("فریم دوربین برای ثبت تصویر آماده نیست")
            return
        }
        val copy = frame.copy(Bitmap.Config.ARGB_8888, false)
        val boxes = _monitorState.value.activeBoxes
        val currentSettings = settings.value
        val now = System.currentTimeMillis()
        val topBox = boxes.maxByOrNull { it.confidence }

        viewModelScope.launch(Dispatchers.IO) {
            val event = DetectionEventEntity(
                categoryKey = (topBox?.category ?: DetectionCategory.OTHER).name,
                persianLabel = topBox?.persianLabel ?: "ثبت دستی",
                rawLabel = topBox?.rawLabel ?: "manual",
                confidence = topBox?.confidence ?: 1f,
                timestampMillis = now,
                imagePath = null,
                postName = currentSettings.postName,
                alarmPlayed = false,
                smsStatusKey = SmsStatus.MANUAL.name,
                smsRecipient = currentSettings.supervisorPhone,
                smsBody = "تصویر دستی از ${currentSettings.postName} - ساعت ${PersianUtils.formatShortTime(now)}"
            )
            repository.saveEvent(event, copy, boxes)
            copy.recycle()
            _snackbarMessage.tryEmit("تصویر در گزارش‌ها ذخیره شد")
        }
    }

    fun testAlarm(tone: AlarmTone = settings.value.alarmTone) {
        viewModelScope.launch {
            alarmPlayer.playAlert(tone, settings.value.vibrateEnabled)
        }
    }

    fun sendTestSms(phone: String, postName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val timeText = PersianUtils.formatShortTime(System.currentTimeMillis())
            val body = "پیامک آزمایشی دیده‌بان ($postName): اتصال ارسال پیامک آفلاین فعال است - ساعت $timeText"
            val result = smsAlertSender.sendSms(phone, body)
            _snackbarMessage.tryEmit(result.detailMessage)
        }
    }

    fun resendSmsForEvent(event: DetectionEventEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val recipient = event.smsRecipient.ifBlank { settings.value.supervisorPhone }
            val result = smsAlertSender.sendSms(recipient, event.smsBody)
            repository.updateSmsStatus(event.id, result.status)
            _snackbarMessage.tryEmit(result.detailMessage)
        }
    }

    fun deleteEvent(event: DetectionEventEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteEvent(event)
            _snackbarMessage.tryEmit("رخداد حذف شد")
        }
    }

    fun clearAllEvents() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAll()
            lastAlertTimeByCategory.clear()
            lastAutoPhotoTimeByCategory.clear()
            _snackbarMessage.tryEmit("تمام گزارش‌ها و تصاویر پاک شدند")
        }
    }

    override fun onCleared() {
        super.onCleared()
        latestFrameBitmap?.recycle()
        latestFrameBitmap = null
    }
}
