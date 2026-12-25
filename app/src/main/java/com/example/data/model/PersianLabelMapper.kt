package com.example.data.model

data class MappedLabel(
    val persianName: String,
    val category: DetectionCategory
)

/**
 * Maps COCO class names emitted by MediaPipe EfficientDet-Lite0 into accurate Persian labels
 * grouped into guard-relevant categories (VEHICLE, PERSON, ANIMAL, OTHER).
 */
object PersianLabelMapper {

    private val dictionary: Map<String, MappedLabel> = mapOf(
        // Person
        "person" to MappedLabel("شخص", DetectionCategory.PERSON),

        // Vehicles
        "car" to MappedLabel("سواری", DetectionCategory.VEHICLE),
        "truck" to MappedLabel("کامیون", DetectionCategory.VEHICLE),
        "bus" to MappedLabel("اتوبوس", DetectionCategory.VEHICLE),
        "motorcycle" to MappedLabel("موتورسیکلت", DetectionCategory.VEHICLE),
        "bicycle" to MappedLabel("دوچرخه", DetectionCategory.VEHICLE),
        "train" to MappedLabel("قطار", DetectionCategory.VEHICLE),
        "airplane" to MappedLabel("هواپیما", DetectionCategory.VEHICLE),
        "boat" to MappedLabel("قایق", DetectionCategory.VEHICLE),

        // Animals
        "dog" to MappedLabel("سگ", DetectionCategory.ANIMAL),
        "cat" to MappedLabel("گربه", DetectionCategory.ANIMAL),
        "horse" to MappedLabel("اسب", DetectionCategory.ANIMAL),
        "sheep" to MappedLabel("گوسفند", DetectionCategory.ANIMAL),
        "cow" to MappedLabel("گاو", DetectionCategory.ANIMAL),
        "bird" to MappedLabel("پرنده", DetectionCategory.ANIMAL),
        "bear" to MappedLabel("خرس", DetectionCategory.ANIMAL),
        "elephant" to MappedLabel("فیل", DetectionCategory.ANIMAL),
        "zebra" to MappedLabel("گورخر", DetectionCategory.ANIMAL),
        "giraffe" to MappedLabel("زرافه", DetectionCategory.ANIMAL),

        // Common security-adjacent objects (OTHER)
        "backpack" to MappedLabel("کوله‌پشتی", DetectionCategory.OTHER),
        "handbag" to MappedLabel("کیف دستی", DetectionCategory.OTHER),
        "suitcase" to MappedLabel("چمدان", DetectionCategory.OTHER),
        "umbrella" to MappedLabel("چتر", DetectionCategory.OTHER),
        "knife" to MappedLabel("چاقو", DetectionCategory.OTHER),
        "scissors" to MappedLabel("قیچی", DetectionCategory.OTHER),
        "baseball bat" to MappedLabel("چوب‌دستی", DetectionCategory.OTHER),
        "cell phone" to MappedLabel("تلفن همراه", DetectionCategory.OTHER),
        "laptop" to MappedLabel("لپ‌تاپ", DetectionCategory.OTHER),
        "tv" to MappedLabel("نمایشگر", DetectionCategory.OTHER),
        "chair" to MappedLabel("صندلی", DetectionCategory.OTHER),
        "couch" to MappedLabel("مبل", DetectionCategory.OTHER),
        "bed" to MappedLabel("تخت", DetectionCategory.OTHER),
        "dining table" to MappedLabel("میز", DetectionCategory.OTHER),
        "bottle" to MappedLabel("بطری", DetectionCategory.OTHER),
        "cup" to MappedLabel("فنجان", DetectionCategory.OTHER),
        "book" to MappedLabel("کتاب", DetectionCategory.OTHER),
        "clock" to MappedLabel("ساعت", DetectionCategory.OTHER),
        "traffic light" to MappedLabel("چراغ راهنما", DetectionCategory.OTHER),
        "stop sign" to MappedLabel("تابلو توقف", DetectionCategory.OTHER),
        "fire hydrant" to MappedLabel("شیر آتش‌نشانی", DetectionCategory.OTHER),
        "bench" to MappedLabel("نیمکت", DetectionCategory.OTHER),
        "potted plant" to MappedLabel("گلدان", DetectionCategory.OTHER),
        "remote" to MappedLabel("کنترل", DetectionCategory.OTHER),
        "keyboard" to MappedLabel("صفحه‌کلید", DetectionCategory.OTHER),
        "mouse" to MappedLabel("ماوس", DetectionCategory.OTHER),
        "refrigerator" to MappedLabel("یخچال", DetectionCategory.OTHER),
        "microwave" to MappedLabel("مایکروویو", DetectionCategory.OTHER),
        "oven" to MappedLabel("فر", DetectionCategory.OTHER),
        "vase" to MappedLabel("گلدان تزئینی", DetectionCategory.OTHER),
        "bowl" to MappedLabel("کاسه", DetectionCategory.OTHER),
        "banana" to MappedLabel("موز", DetectionCategory.OTHER),
        "apple" to MappedLabel("سیب", DetectionCategory.OTHER),
        "orange" to MappedLabel("پرتقال", DetectionCategory.OTHER),
        "sports ball" to MappedLabel("توپ", DetectionCategory.OTHER),
        "kite" to MappedLabel("بادبادک", DetectionCategory.OTHER),
        "skateboard" to MappedLabel("اسکیت‌بورد", DetectionCategory.OTHER)
    )

    fun map(rawEnglishLabel: String): MappedLabel {
        val key = rawEnglishLabel.trim().lowercase()
        return dictionary[key] ?: MappedLabel(
            persianName = rawEnglishLabel.ifBlank { "شیء ناشناس" },
            category = DetectionCategory.OTHER
        )
    }
}
