package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.AnimalCyan
import com.example.ui.theme.DangerRed
import com.example.ui.theme.OtherSlate

enum class DetectionCategory(
    val persianTitle: String,
    val defaultAlertText: String,
    val color: Color,
    val colorInt: Int
) {
    VEHICLE(
        persianTitle = "خودرو",
        defaultAlertText = "خودرو وارد شد",
        color = DangerRed,
        colorInt = 0xFFEF4444.toInt()
    ),
    PERSON(
        persianTitle = "انسان",
        defaultAlertText = "انسان وارد شد",
        color = AmberPrimary,
        colorInt = 0xFFF59E0B.toInt()
    ),
    ANIMAL(
        persianTitle = "حیوان",
        defaultAlertText = "حیوان مشاهده شد",
        color = AnimalCyan,
        colorInt = 0xFF06B6D4.toInt()
    ),
    OTHER(
        persianTitle = "سایر",
        defaultAlertText = "شیء ناشناس شناسایی شد",
        color = OtherSlate,
        colorInt = 0xFF60A5FA.toInt()
    );

    companion object {
        fun fromKey(key: String): DetectionCategory =
            entries.firstOrNull { it.name == key } ?: OTHER
    }
}

enum class SmsStatus(val persianLabel: String) {
    SENT("ارسال شد"),
    FAILED("ناموفق"),
    DISABLED("غیرفعال"),
    NO_PERMISSION("بدون مجوز"),
    NO_NUMBER("بدون شماره"),
    MANUAL("ثبت دستی");

    companion object {
        fun fromKey(key: String): SmsStatus =
            entries.firstOrNull { it.name == key } ?: DISABLED
    }
}

enum class AlarmTone(val persianLabel: String) {
    SIREN("آژیر صنعتی"),
    BEEP("بوق هشدار سریع"),
    BELL("زنگ اضطراری");

    companion object {
        fun fromKey(key: String): AlarmTone =
            entries.firstOrNull { it.name == key } ?: SIREN
    }
}
