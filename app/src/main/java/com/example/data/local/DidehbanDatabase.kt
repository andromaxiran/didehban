package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DetectionEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DidehbanDatabase : RoomDatabase() {
    abstract fun detectionEventDao(): DetectionEventDao

    companion object {
        @Volatile
        private var INSTANCE: DidehbanDatabase? = null

        fun getInstance(context: Context): DidehbanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DidehbanDatabase::class.java,
                    "didehban_events.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
