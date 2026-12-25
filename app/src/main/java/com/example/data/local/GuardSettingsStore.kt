package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AlarmTone
import com.example.data.model.DetectionCategory
import com.example.data.model.GuardSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.guardSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "didehban_settings"
)

class GuardSettingsStore(private val context: Context) {

    private object Keys {
        val SUPERVISOR_PHONE = stringPreferencesKey("supervisor_phone")
        val POST_NAME = stringPreferencesKey("post_name")
        val ACTIVE_CATEGORIES = stringSetPreferencesKey("active_categories")
        val MSG_VEHICLE = stringPreferencesKey("msg_vehicle")
        val MSG_PERSON = stringPreferencesKey("msg_person")
        val MSG_ANIMAL = stringPreferencesKey("msg_animal")
        val MSG_OTHER = stringPreferencesKey("msg_other")
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val COOLDOWN_SECONDS = intPreferencesKey("cooldown_seconds")
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_TONE = stringPreferencesKey("alarm_tone")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val SMS_ENABLED = booleanPreferencesKey("sms_enabled")
        val AUTO_CAPTURE_ENABLED = booleanPreferencesKey("auto_capture_enabled")
    }

    val settingsFlow: Flow<GuardSettings> = context.guardSettingsDataStore.data.map { prefs ->
        val rawCategories = prefs[Keys.ACTIVE_CATEGORIES]
        val categories = if (rawCategories != null) {
            rawCategories.mapNotNull { name ->
                DetectionCategory.entries.firstOrNull { it.name == name }
            }.toSet()
        } else {
            setOf(
                DetectionCategory.VEHICLE,
                DetectionCategory.PERSON,
                DetectionCategory.ANIMAL
            )
        }

        GuardSettings(
            supervisorPhone = prefs[Keys.SUPERVISOR_PHONE] ?: "",
            postName = prefs[Keys.POST_NAME] ?: "ورودی اصلی",
            activeCategories = categories,
            msgVehicle = prefs[Keys.MSG_VEHICLE] ?: "خودرو وارد شد",
            msgPerson = prefs[Keys.MSG_PERSON] ?: "انسان وارد شد",
            msgAnimal = prefs[Keys.MSG_ANIMAL] ?: "حیوان مشاهده شد",
            msgOther = prefs[Keys.MSG_OTHER] ?: "شیء ناشناس شناسایی شد",
            confidenceThreshold = (prefs[Keys.CONFIDENCE_THRESHOLD] ?: 0.52f).coerceIn(0.30f, 0.90f),
            cooldownSeconds = (prefs[Keys.COOLDOWN_SECONDS] ?: 30).coerceIn(5, 300),
            alarmEnabled = prefs[Keys.ALARM_ENABLED] ?: true,
            alarmTone = AlarmTone.fromKey(prefs[Keys.ALARM_TONE] ?: AlarmTone.SIREN.name),
            vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
            smsEnabled = prefs[Keys.SMS_ENABLED] ?: true,
            autoCaptureEnabled = prefs[Keys.AUTO_CAPTURE_ENABLED] ?: true
        )
    }

    suspend fun update(settings: GuardSettings) {
        context.guardSettingsDataStore.edit { prefs ->
            prefs[Keys.SUPERVISOR_PHONE] = settings.supervisorPhone.trim()
            prefs[Keys.POST_NAME] = settings.postName.trim().ifEmpty { "ورودی اصلی" }
            prefs[Keys.ACTIVE_CATEGORIES] = settings.activeCategories.map { it.name }.toSet()
            prefs[Keys.MSG_VEHICLE] = settings.msgVehicle.trim().ifEmpty { "خودرو وارد شد" }
            prefs[Keys.MSG_PERSON] = settings.msgPerson.trim().ifEmpty { "انسان وارد شد" }
            prefs[Keys.MSG_ANIMAL] = settings.msgAnimal.trim().ifEmpty { "حیوان مشاهده شد" }
            prefs[Keys.MSG_OTHER] = settings.msgOther.trim().ifEmpty { "شیء ناشناس شناسایی شد" }
            prefs[Keys.CONFIDENCE_THRESHOLD] = settings.confidenceThreshold.coerceIn(0.30f, 0.90f)
            prefs[Keys.COOLDOWN_SECONDS] = settings.cooldownSeconds.coerceIn(5, 300)
            prefs[Keys.ALARM_ENABLED] = settings.alarmEnabled
            prefs[Keys.ALARM_TONE] = settings.alarmTone.name
            prefs[Keys.VIBRATE_ENABLED] = settings.vibrateEnabled
            prefs[Keys.SMS_ENABLED] = settings.smsEnabled
            prefs[Keys.AUTO_CAPTURE_ENABLED] = settings.autoCaptureEnabled
        }
    }

    suspend fun toggleCategory(category: DetectionCategory) {
        context.guardSettingsDataStore.edit { prefs ->
            val current = prefs[Keys.ACTIVE_CATEGORIES]?.toMutableSet() ?: mutableSetOf(
                DetectionCategory.VEHICLE.name,
                DetectionCategory.PERSON.name,
                DetectionCategory.ANIMAL.name
            )
            if (current.contains(category.name)) {
                current.remove(category.name)
            } else {
                current.add(category.name)
            }
            prefs[Keys.ACTIVE_CATEGORIES] = current
        }
    }

    suspend fun setAlarmEnabled(enabled: Boolean) {
        context.guardSettingsDataStore.edit { prefs ->
            prefs[Keys.ALARM_ENABLED] = enabled
        }
    }
}
