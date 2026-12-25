package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Display
import android.view.Surface as AndroidSurface
import android.view.WindowManager
import android.hardware.display.DisplayManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.MainViewModel
import com.example.data.model.DetectionCategory
import com.example.data.model.GuardSettings
import com.example.engine.ObjectDetectorEngine
import com.example.engine.PersianUtils
import com.example.ui.components.DetectionOverlay
import com.example.ui.components.HudMetricPill
import com.example.ui.components.SmsStatusChip
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SafeEmerald
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun MonitorScreen(
    viewModel: MainViewModel,
    monitorState: com.example.MonitorUiState,
    settings: GuardSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasSmsPermission = result[Manifest.permission.SEND_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }

    // Request runtime permissions gently on first open if camera missing
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            val perms = buildList {
                add(Manifest.permission.CAMERA)
                add(Manifest.permission.SEND_SMS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            permissionsLauncher.launch(perms.toTypedArray())
        }
    }

    // Keep screen awake while actively guarding
    DisposableEffect(monitorState.isArmed) {
        val window = (context as? Activity)?.window
        if (monitorState.isArmed) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        if (hasCameraPermission) {
            CameraDetectionViewport(
                viewModel = viewModel,
                settings = settings,
                useFrontCamera = monitorState.useFrontCamera,
                flashEnabled = monitorState.flashEnabled,
                rotation = view.display?.rotation
                    ?: context.getSystemService(DisplayManager::class.java)
                        ?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: AndroidSurface.ROTATION_0
            )

            // Live Detection Bounding Box Overlay
            DetectionOverlay(
                boxes = monitorState.activeBoxes,
                frameWidth = monitorState.frameWidth,
                frameHeight = monitorState.frameHeight,
                isArmed = monitorState.isArmed,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PermissionRequiredState(
                onRequestPermissions = {
                    val perms = buildList {
                        add(Manifest.permission.CAMERA)
                        add(Manifest.permission.SEND_SMS)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    permissionsLauncher.launch(perms.toTypedArray())
                },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                }
            )
        }

        // Top dark gradient scrim for crisp HUD contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD90B0F14), Color(0x660B0F14), Color.Transparent)
                    )
                )
        )

        // Bottom dark gradient scrim for controls
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(230.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xA60B0F14), Color(0xEE0B0F14))
                    )
                )
        )

        // TOP HUD BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudMetricPill(
                        label = if (monitorState.isArmed) "نگهبانی فعال" else "آفلاین آماده",
                        accent = if (monitorState.isArmed) DangerRed else SafeEmerald,
                        leadingDot = true
                    )
                    if (monitorState.activeBoxes.isNotEmpty()) {
                        HudMetricPill(
                            label = "${PersianUtils.toPersianDigits(monitorState.activeBoxes.size)} شیء",
                            accent = AmberPrimary
                        )
                    }
                    if (monitorState.inferenceTimeMs > 0L) {
                        HudMetricPill(
                            label = "${PersianUtils.toPersianDigits(monitorState.inferenceTimeMs.toInt())} ms",
                            accent = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                // Quick alarm mute/unmute button (48dp touch target)
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC0B0F14),
                    border = BorderStroke(
                        1.dp,
                        if (settings.alarmEnabled) AmberPrimary.copy(alpha = 0.65f)
                        else Color.White.copy(alpha = 0.25f)
                    )
                ) {
                    IconButton(
                        onClick = { viewModel.toggleAlarmQuick() },
                        modifier = Modifier.testTag("toggle_alarm_button")
                    ) {
                        Icon(
                            imageVector = if (settings.alarmEnabled) Icons.Rounded.VolumeUp
                            else Icons.Rounded.VolumeOff,
                            contentDescription = "خاموش یا روشن کردن آژیر",
                            tint = if (settings.alarmEnabled) AmberPrimary else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Optional setup warning strip if SMS permission missing or no phone set
            if (hasCameraPermission && monitorState.isArmed && settings.smsEnabled &&
                (!hasSmsPermission || settings.supervisorPhone.isBlank())
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberPrimary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (!hasSmsPermission) {
                                "مجوز ارسال پیامک فعال نیست؛ فقط آژیر و ثبت تصویر انجام می‌شود."
                            } else {
                                "شماره سرپرست در تنظیمات وارد نشده است."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Detector error strip if model failed
            monitorState.detectorError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRed.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, DangerRed)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Live transient alert banner
            AnimatedVisibility(
                visible = monitorState.lastBannerAlert != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                monitorState.lastBannerAlert?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_alert_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xEB1A0F10),
                        border = BorderStroke(1.5.dp, banner.category.color)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(banner.category.color.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = banner.title,
                                    tint = banner.category.color,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = banner.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = banner.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            SmsStatusChip(status = banner.smsStatus)
                        }
                    }
                }
            }
        }

        // BOTTOM CONTROL DECK
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Category Toggles + Cooldown ticker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                listOf(
                    DetectionCategory.VEHICLE,
                    DetectionCategory.PERSON,
                    DetectionCategory.ANIMAL
                ).forEach { category ->
                    val enabled = category in settings.activeCategories
                    val cooldownLeft = monitorState.cooldownRemainingSeconds[category] ?: 0
                    QuickCategoryChip(
                        category = category,
                        enabled = enabled,
                        cooldownSeconds = cooldownLeft,
                        onClick = { viewModel.toggleQuickCategory(category) }
                    )
                }
            }

            // Main Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Flash toggle
                Surface(
                    shape = CircleShape,
                    color = if (monitorState.flashEnabled) AmberPrimary else Color(0xCC131A22),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = { viewModel.toggleFlash() },
                        modifier = Modifier.testTag("toggle_flash_button")
                    ) {
                        Icon(
                            imageVector = if (monitorState.flashEnabled) Icons.Rounded.FlashOn
                            else Icons.Rounded.FlashOff,
                            contentDescription = "روشن یا خاموش کردن چراغ قوه",
                            tint = if (monitorState.flashEnabled) BackgroundDark else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Manual snapshot button
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC131A22),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = { viewModel.captureManualSnapshot() },
                        modifier = Modifier.testTag("manual_snapshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "ثبت دستی تصویر",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Central pulsing ARM / DISARM button
                ArmGuardButton(
                    isArmed = monitorState.isArmed,
                    onClick = { viewModel.toggleArmed() }
                )

                // Test alarm quick chirp
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC131A22),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = { viewModel.testAlarm() },
                        modifier = Modifier.testTag("quick_test_alarm_button")
                    ) {
                        Icon(
                            imageVector = if (settings.alarmEnabled) Icons.Rounded.NotificationsActive
                            else Icons.Rounded.NotificationsOff,
                            contentDescription = "تست سریع آژیر",
                            tint = AmberPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Switch camera lens
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC131A22),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = { viewModel.toggleCameraLens() },
                        modifier = Modifier.testTag("switch_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "تغییر دوربین جلو و عقب",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCategoryChip(
    category: DetectionCategory,
    enabled: Boolean,
    cooldownSeconds: Int,
    onClick: () -> Unit
) {
    val label = if (cooldownSeconds > 0) {
        "${category.persianTitle} (${PersianUtils.toPersianDigits(cooldownSeconds)})"
    } else {
        category.persianTitle
    }
    val bgColor = if (enabled) category.color.copy(alpha = 0.24f) else Color(0x99131A22)
    val borderColor = if (enabled) category.color else Color.White.copy(alpha = 0.18f)
    val textColor = if (enabled) Color.White else Color.White.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag("quick_category_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.persianTitle,
                tint = if (enabled) category.color else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun ArmGuardButton(
    isArmed: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "arm_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val buttonColor = if (isArmed) DangerRed else AmberPrimary

    Box(contentAlignment = Alignment.Center) {
        if (isArmed) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(DangerRed.copy(alpha = 0.28f))
            )
        }
        Surface(
            shape = CircleShape,
            color = buttonColor,
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag("arm_guard_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isArmed) Icons.Rounded.Security else Icons.Rounded.Shield,
                    contentDescription = if (isArmed) "توقف نگهبانی" else "شروع نگهبانی",
                    tint = if (isArmed) Color.White else BackgroundDark,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = if (isArmed) "فعال" else "شروع",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isArmed) Color.White else BackgroundDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PermissionRequiredState(
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(AmberPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "دسترسی دوربین",
                tint = AmberPrimary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "نیاز به دسترسی دوربین و پیامک",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "برای تشخیص آفلاین خودرو، انسان و حیوان و ارسال خودکار پیامک هشدار به سرپرست، دسترسی دوربین و پیامک را فعال کنید. تمام پردازش‌ها فقط روی گوشی شما انجام می‌شوند.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermissions,
            colors = ButtonDefaults.buttonColors(
                containerColor = AmberPrimary,
                contentColor = BackgroundDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("grant_permissions_button")
        ) {
            Text("فعال‌سازی دسترسی‌ها", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_app_settings_button")
        ) {
            Text("باز کردن تنظیمات گوشی")
        }
    }
}

@Composable
private fun CameraDetectionViewport(
    viewModel: MainViewModel,
    settings: GuardSettings,
    useFrontCamera: Boolean,
    flashEnabled: Boolean,
    rotation: Int
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentSettings by rememberUpdatedState(settings)
    val currentUseFront by rememberUpdatedState(useFrontCamera)

    val detectorEngine = remember(context) {
        ObjectDetectorEngine(context.applicationContext)
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val isAnalyzing = remember { AtomicBoolean(false) }

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            detectorEngine.close()
            analysisExecutor.shutdown()
        }
    }

    // Apply torch/flash state dynamically
    LaunchedEffect(flashEnabled, boundCamera, useFrontCamera) {
        runCatching {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(flashEnabled && !useFrontCamera)
            }
        }
    }

    LaunchedEffect(previewView, useFrontCamera, rotation) {
        val pv = previewView ?: return@LaunchedEffect
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()

                val preview = Preview.Builder()
                    .setTargetRotation(rotation)
                    .build()
                    .also { it.surfaceProvider = pv.surfaceProvider }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setTargetRotation(rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    if (!isAnalyzing.compareAndSet(false, true)) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    try {
                        val rawBitmap = imageProxy.toBitmap()
                        val rotated = detectorEngine.rotateAndMirror(
                            source = rawBitmap,
                            rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                            mirrorHorizontally = currentUseFront
                        )
                        val result = detectorEngine.detect(
                            bitmap = rotated,
                            scoreThreshold = currentSettings.confidenceThreshold
                        )
                        viewModel.onFrameProcessed(
                            boxes = result.boxes,
                            frameWidth = result.frameWidth,
                            frameHeight = result.frameHeight,
                            inferenceTimeMs = result.inferenceTimeMs,
                            frameBitmap = rotated,
                            error = result.error
                        )
                        if (rotated !== rawBitmap) rawBitmap.recycle()
                        rotated.recycle()
                    } catch (e: Exception) {
                        viewModel.onDetectorError(e.localizedMessage ?: "خطا در خواندن تصویر دوربین")
                    } finally {
                        isAnalyzing.set(false)
                        imageProxy.close()
                    }
                }

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
            }.onFailure { e ->
                viewModel.onDetectorError(e.localizedMessage ?: "دوربین در دسترس نیست")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                previewView = this
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
