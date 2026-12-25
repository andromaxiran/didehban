package com.example

import android.app.Application
import com.example.data.local.DidehbanDatabase
import com.example.data.local.EvidenceStorage
import com.example.data.local.GuardSettingsStore
import com.example.data.repository.DetectionRepository
import com.example.engine.AlarmPlayer
import com.example.engine.SmsAlertSender

class DidehbanApp : Application() {

    lateinit var database: DidehbanDatabase
        private set
    lateinit var settingsStore: GuardSettingsStore
        private set
    lateinit var evidenceStorage: EvidenceStorage
        private set
    lateinit var detectionRepository: DetectionRepository
        private set
    lateinit var alarmPlayer: AlarmPlayer
        private set
    lateinit var smsAlertSender: SmsAlertSender
        private set

    override fun onCreate() {
        super.onCreate()
        database = DidehbanDatabase.getInstance(this)
        settingsStore = GuardSettingsStore(this)
        evidenceStorage = EvidenceStorage(this)
        detectionRepository = DetectionRepository(
            dao = database.detectionEventDao(),
            evidenceStorage = evidenceStorage
        )
        alarmPlayer = AlarmPlayer(this)
        smsAlertSender = SmsAlertSender(this)
    }
}
