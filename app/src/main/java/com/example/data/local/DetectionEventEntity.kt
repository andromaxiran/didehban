package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DetectionCategory
import com.example.data.model.SmsStatus

@Entity(tableName = "detection_events")
data class DetectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryKey: String,
    val persianLabel: String,
    val rawLabel: String,
    val confidence: Float,
    val timestampMillis: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val postName: String,
    val alarmPlayed: Boolean,
    val smsStatusKey: String,
    val smsRecipient: String,
    val smsBody: String
) {
    val category: DetectionCategory
        get() = DetectionCategory.fromKey(categoryKey)

    val smsStatus: SmsStatus
        get() = SmsStatus.fromKey(smsStatusKey)
}
