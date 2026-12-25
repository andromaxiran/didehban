package com.example.data.model

data class DetectedObjectBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val rawLabel: String,
    val persianLabel: String,
    val category: DetectionCategory,
    val confidence: Float
)

data class GuardSettings(
    val supervisorPhone: String = "",
    val postName: String = "ورودی اصلی",
    val activeCategories: Set<DetectionCategory> = setOf(
        DetectionCategory.VEHICLE,
        DetectionCategory.PERSON,
        DetectionCategory.ANIMAL
    ),
    val msgVehicle: String = "خودرو وارد شد",
    val msgPerson: String = "انسان وارد شد",
    val msgAnimal: String = "حیوان مشاهده شد",
    val msgOther: String = "شیء ناشناس شناسایی شد",
    val confidenceThreshold: Float = 0.52f,
    val cooldownSeconds: Int = 30,
    val alarmEnabled: Boolean = true,
    val alarmTone: AlarmTone = AlarmTone.SIREN,
    val vibrateEnabled: Boolean = true,
    val smsEnabled: Boolean = true,
    val autoCaptureEnabled: Boolean = true
) {
    fun messageFor(category: DetectionCategory): String = when (category) {
        DetectionCategory.VEHICLE -> msgVehicle.ifBlank { category.defaultAlertText }
        DetectionCategory.PERSON -> msgPerson.ifBlank { category.defaultAlertText }
        DetectionCategory.ANIMAL -> msgAnimal.ifBlank { category.defaultAlertText }
        DetectionCategory.OTHER -> msgOther.ifBlank { category.defaultAlertText }
    }
}
