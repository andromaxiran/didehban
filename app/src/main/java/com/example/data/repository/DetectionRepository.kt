package com.example.data.repository

import android.graphics.Bitmap
import com.example.data.local.DetectionEventDao
import com.example.data.local.DetectionEventEntity
import com.example.data.local.EvidenceStorage
import com.example.data.model.DetectedObjectBox
import com.example.data.model.SmsStatus
import kotlinx.coroutines.flow.Flow

class DetectionRepository(
    private val dao: DetectionEventDao,
    private val evidenceStorage: EvidenceStorage
) {
    private val maxStoredImages = 200

    val allEvents: Flow<List<DetectionEventEntity>> = dao.getAllEvents()

    fun observeEventById(id: Long): Flow<DetectionEventEntity?> = dao.observeEventById(id)

    suspend fun getEventById(id: Long): DetectionEventEntity? = dao.getEventById(id)

    suspend fun saveEvent(
        event: DetectionEventEntity,
        snapshotBitmap: Bitmap?,
        boxes: List<DetectedObjectBox>
    ): Long {
        val savedPath = if (snapshotBitmap != null) {
            evidenceStorage.saveAnnotatedSnapshot(
                source = snapshotBitmap,
                boxes = boxes,
                postName = event.postName,
                timestampMillis = event.timestampMillis
            )
        } else {
            null
        }
        val id = dao.insertEvent(event.copy(imagePath = savedPath))
        pruneOldImagesIfNeeded()
        return id
    }

    suspend fun updateSmsStatus(eventId: Long, status: SmsStatus) {
        dao.updateSmsStatus(eventId, status.name)
    }

    suspend fun deleteEvent(event: DetectionEventEntity) {
        evidenceStorage.deleteFile(event.imagePath)
        dao.deleteById(event.id)
    }

    suspend fun deleteAll() {
        evidenceStorage.deleteAllFiles()
        dao.deleteAll()
    }

    private suspend fun pruneOldImagesIfNeeded() {
        val count = dao.countWithImages()
        if (count > maxStoredImages) {
            val overflow = count - maxStoredImages
            val oldest = dao.getOldestWithImages(overflow)
            for (item in oldest) {
                evidenceStorage.deleteFile(item.imagePath)
                dao.clearImagePath(item.id)
            }
        }
    }
}
