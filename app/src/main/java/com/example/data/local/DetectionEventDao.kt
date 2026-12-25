package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DetectionEventDao {

    @Query("SELECT * FROM detection_events ORDER BY timestampMillis DESC")
    fun getAllEvents(): Flow<List<DetectionEventEntity>>

    @Query("SELECT * FROM detection_events WHERE id = :eventId LIMIT 1")
    fun observeEventById(eventId: Long): Flow<DetectionEventEntity?>

    @Query("SELECT * FROM detection_events WHERE id = :eventId LIMIT 1")
    suspend fun getEventById(eventId: Long): DetectionEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: DetectionEventEntity): Long

    @Query("UPDATE detection_events SET smsStatusKey = :statusKey WHERE id = :eventId")
    suspend fun updateSmsStatus(eventId: Long, statusKey: String)

    @Query("DELETE FROM detection_events WHERE id = :eventId")
    suspend fun deleteById(eventId: Long)

    @Query("DELETE FROM detection_events")
    suspend fun deleteAll()

    @Query("SELECT * FROM detection_events WHERE imagePath IS NOT NULL ORDER BY timestampMillis ASC LIMIT :limit")
    suspend fun getOldestWithImages(limit: Int): List<DetectionEventEntity>

    @Query("SELECT COUNT(*) FROM detection_events WHERE imagePath IS NOT NULL")
    suspend fun countWithImages(): Int

    @Query("UPDATE detection_events SET imagePath = NULL WHERE id = :eventId")
    suspend fun clearImagePath(eventId: Long)
}
