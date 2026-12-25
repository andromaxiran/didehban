package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AlarmTone
import com.example.data.model.GuardSettings
import com.example.engine.PersianUtils
import com.example.ui.components.SectionHeaderCard
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.AmberPrimaryContainer
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SurfaceElevated

@Composable
fun SettingsScreen(
    settings: GuardSettings,
    onSaveSettings: (GuardSettings) -> Unit,
    onSendTestSms: (String, String) -> Unit,
    onTestAlarm: (AlarmTone) -> Unit,
    modifier: Modifier = Modifier
) {
    var supervisorPhone by remember { mutableStateOf(settings.supervisorPhone) }
    var postName by remember { mutableStateOf(settings.postName) }
    var msgVehicle by remember { mutableStateOf(settings.msgVehicle) }
    var msgPerson by remember { mutableStateOf(settings.msgPerson) }
    var msgAnimal by remember { mutableStateOf(settings.msgAnimal) }
    var confidence by remember { mutableFloatStateOf(settings.confidenceThreshold) }
    var cooldown by remember { mutableIntStateOf(settings.cooldownSeconds) }
    var alarmEnabled by remember { mutableStateOf(settings.alarmEnabled) }
    var alarmTone by remember { mutableStateOf(settings.alarmTone) }
    var vibrateEnabled by remember { mutableStateOf(settings.vibrateEnabled) }
    var smsEnabled by remember { mutableStateOf(settings.smsEnabled) }
    var autoCaptureEnabled by remember { mutableStateOf(settings.autoCaptureEnabled) }

    LaunchedEffect(settings) {
        supervisorPhone = settings.supervisorPhone
        postName = settings.postName
        msgVehicle = settings.msgVehicle
        msgPerson = settings.msgPerson
        msgAnimal = settings.msgAnimal
        confidence = settings.confidenceThreshold
        cooldown = settings.cooldownSeconds
        alarmEnabled = settings.alarmEnabled
        alarmTone = settings.alarmTone
        vibrateEnabled = settings.vibrateEnabled
        smsEnabled = settings.smsEnabled
        autoCaptureEnabled = settings.autoCaptureEnabled
    }

    val isPhoneValidOrEmpty = supervisorPhone.isBlank() ||
        PersianUtils.isValidSupervisorPhone(supervisorPhone)

    val buildDraft = {
        settings.copy(
            supervisorPhone = supervisorPhone.trim(),
            postName = postName.trim().ifEmpty { "ورودی اصلی" },
            msgVehicle = msgVehicle.trim().ifEmpty { "خودرو وارد شد" },
            msgPerson = msgPerson.trim().ifEmpty { "انسان وارد شد" },
            msgAnimal = msgAnimal.trim().ifEmpty { "حیوان مشاهده شد" },
            confidenceThreshold = confidence,
            cooldownSeconds = cooldown,
            alarmEnabled = alarmEnabled,
            alarmTone = alarmTone,
            vibrateEnabled = vibrateEnabled,
            smsEnabled = smsEnabled,
            autoCaptureEnabled = autoCaptureEnabled
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "تنظیمات نگهبانی",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "پیکربندی شماره سرپرست، آژیر صوتی، زمان وقفه و پردازش آفلاین",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. SMS & Supervisor
            SectionHeaderCard(
                title = "پیامک خودکار و سرپرست",
                subtitle = "ارسال مستقیم آفلاین با سیم‌کارت دستگاه",
                icon = Icons.Rounded.Sms,
                accent = AmberPrimary
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsSwitchRow(
                        label = "فعال‌سازی ارسال خودکار پیامک",
                        checked = smsEnabled,
                        onCheckedChange = { smsEnabled = it },
                        testTag = "switch_sms_enabled"
                    )

                    OutlinedTextField(
                        value = supervisorPhone,
                        onValueChange = { supervisorPhone = it },
                        label = { Text("شماره تلفن سرپرست") },
                        placeholder = { Text("مثلاً 09123456789") },
                        singleLine = true,
                        isError = !isPhoneValidOrEmpty,
                        supportingText = {
                            if (!isPhoneValidOrEmpty) {
                                Text("شماره معتبر نیست (مثال: 09123456789)")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_supervisor_phone")
                    )

                    OutlinedTextField(
                        value = postName,
                        onValueChange = { postName = it },
                        label = { Text("نام محل / پست نگهبانی") },
                        placeholder = { Text("مثلاً ورودی اصلی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_post_name")
                    )

                    OutlinedButton(
                        onClick = { onSendTestSms(supervisorPhone, postName.ifBlank { "ورودی اصلی" }) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_sms_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ارسال پیامک آزمایشی")
                    }
                }
            }

            // 2. Alert Message Templates
            SectionHeaderCard(
                title = "الگوهای متن هشدار",
                subtitle = "متن ارسالی در پیامک و بنر هشدار",
                icon = Icons.Rounded.Message,
                accent = MaterialTheme.colorScheme.tertiary
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = msgVehicle,
                        onValueChange = { msgVehicle = it },
                        label = { Text("متن هشدار خودرو") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_msg_vehicle")
                    )
                    OutlinedTextField(
                        value = msgPerson,
                        onValueChange = { msgPerson = it },
                        label = { Text("متن هشدار انسان") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_msg_person")
                    )
                    OutlinedTextField(
                        value = msgAnimal,
                        onValueChange = { msgAnimal = it },
                        label = { Text("متن هشدار حیوان") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_msg_animal")
                    )
                }
            }

            // 3. AI Sensitivity & Cooldown Timing
            SectionHeaderCard(
                title = "هوش مصنوعی و زمان‌بندی وقفه",
                subtitle = "تنظیم دقت تشخیص و جلوگیری از پیامک تکراری",
                icon = Icons.Rounded.Timer,
                accent = SafeEmerald
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Confidence threshold slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "آستانه اطمینان تشخیص",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = PersianUtils.formatPercent(confidence),
                                style = MaterialTheme.typography.labelLarge,
                                color = SafeEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = confidence,
                            onValueChange = { confidence = it },
                            valueRange = 0.35f..0.85f,
                            colors = SliderDefaults.colors(
                                thumbColor = SafeEmerald,
                                activeTrackColor = SafeEmerald
                            ),
                            modifier = Modifier.testTag("slider_confidence")
                        )
                    }

                    // Cooldown slider (5s to 300s)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "وقفه بین هشدارهای تکراری (Cooldown)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = PersianUtils.formatCooldownDuration(cooldown),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = cooldown.toFloat(),
                            onValueChange = { cooldown = (it.toInt() / 5) * 5 },
                            valueRange = 5f..300f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberPrimary,
                                activeTrackColor = AmberPrimary
                            ),
                            modifier = Modifier.testTag("slider_cooldown")
                        )
                    }

                    SettingsSwitchRow(
                        label = "عکاسی خودکار خودرو و انسان (با تاریخ شمسی و ساعت)",
                        checked = autoCaptureEnabled,
                        onCheckedChange = { autoCaptureEnabled = it },
                        testTag = "switch_auto_capture"
                    )
                }
            }

            // 4. Alarm & Sound
            SectionHeaderCard(
                title = "آلارم صوتی و لرزش",
                subtitle = "انتخاب نوع صدای آژیر و آزمایش خروجی",
                icon = Icons.Rounded.NotificationsActive,
                accent = DangerRed
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSwitchRow(
                        label = "پخش آژیر صوتی هنگام هشدار",
                        checked = alarmEnabled,
                        onCheckedChange = { alarmEnabled = it },
                        testTag = "switch_alarm_enabled"
                    )
                    SettingsSwitchRow(
                        label = "لرزش گوشی هنگام شناسایی",
                        checked = vibrateEnabled,
                        onCheckedChange = { vibrateEnabled = it },
                        testTag = "switch_vibrate_enabled"
                    )

                    Text(
                        text = "نوع صدای هشدار:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    AlarmTone.entries.forEach { tone ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (alarmTone == tone) AmberPrimaryContainer else SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (alarmTone == tone) AmberPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { alarmTone = tone }
                                .testTag("alarm_tone_${tone.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = alarmTone == tone,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = AmberPrimary)
                                )
                                Text(
                                    text = tone.persianLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (alarmTone == tone) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onTestAlarm(alarmTone) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_alarm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("پخش آزمایشی صدای انتخاب‌شده")
                    }
                }
            }

            // Primary Save Button
            Button(
                onClick = { onSaveSettings(buildDraft()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = BackgroundDark
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ذخیره تنظیمات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // 5. About & Creator Credit (احمد شمسایی)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_creator_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(AmberPrimaryContainer.copy(alpha = 0.55f), MaterialTheme.colorScheme.surface)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(AmberPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = "دیده‌بان",
                                    tint = AmberPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "اپلیکیشن دیده‌بان",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "نسخه ${PersianUtils.toPersianDigits(BuildConfig.VERSION_NAME)} • کاملاً آفلاین و محلی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberPrimary
                                )
                            }
                        }

                        // Creator Highlight Badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BackgroundDark.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "سازنده",
                                    tint = AmberPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "سازنده برنامه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "احمد شمسایی",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "موتور تشخیص: MediaPipe EfficientDet-Lite0 (INT8)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = SafeEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "تمام تصاویر و داده‌ها بدون اینترنت و فقط روی حافظه گوشی پردازش و نگهداری می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BackgroundDark,
                checkedTrackColor = AmberPrimary
            )
        )
    }
}
