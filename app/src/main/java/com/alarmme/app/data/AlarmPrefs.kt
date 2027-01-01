package com.alarmme.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AlarmState(
    val intervalMillis: Long = 15 * 60 * 1000L, // Default 15 min
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isRinging: Boolean = false,
    val nextTriggerAtMillis: Long = 0L,
    val remainingMillisWhenPaused: Long = 0L,
    val vibrationEnabled: Boolean = true,
    val customSoundUri: String? = null,
    val customSoundName: String = "Default Alarm Sound"
)

object AlarmPrefs {
    private const val PREF_NAME = "alarm_me_prefs"
    private const val KEY_INTERVAL = "interval_ms"
    private const val KEY_RUNNING = "is_running"
    private const val KEY_PAUSED = "is_paused"
    private const val KEY_RINGING = "is_ringing"
    private const val KEY_TRIGGER = "next_trigger_ms"
    private const val KEY_REMAINING_PAUSED = "remaining_paused_ms"
    private const val KEY_VIBRATION = "vibration_enabled"
    private const val KEY_SOUND_URI = "sound_uri"
    private const val KEY_SOUND_NAME = "sound_name"

    private val _state = MutableStateFlow(AlarmState())
    val state: StateFlow<AlarmState> = _state.asStateFlow()

    fun load(context: Context): AlarmState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val loaded = AlarmState(
            intervalMillis = prefs.getLong(KEY_INTERVAL, 15 * 60 * 1000L),
            isRunning = prefs.getBoolean(KEY_RUNNING, false),
            isPaused = prefs.getBoolean(KEY_PAUSED, false),
            isRinging = prefs.getBoolean(KEY_RINGING, false),
            nextTriggerAtMillis = prefs.getLong(KEY_TRIGGER, 0L),
            remainingMillisWhenPaused = prefs.getLong(KEY_REMAINING_PAUSED, 0L),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            customSoundUri = prefs.getString(KEY_SOUND_URI, null),
            customSoundName = prefs.getString(KEY_SOUND_NAME, "Default Alarm Sound") ?: "Default Alarm Sound"
        )
        _state.value = loaded
        return loaded
    }

    fun update(context: Context, transform: (AlarmState) -> AlarmState): AlarmState {
        val current = load(context)
        val updated = transform(current)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_INTERVAL, updated.intervalMillis)
            .putBoolean(KEY_RUNNING, updated.isRunning)
            .putBoolean(KEY_PAUSED, updated.isPaused)
            .putBoolean(KEY_RINGING, updated.isRinging)
            .putLong(KEY_TRIGGER, updated.nextTriggerAtMillis)
            .putLong(KEY_REMAINING_PAUSED, updated.remainingMillisWhenPaused)
            .putBoolean(KEY_VIBRATION, updated.vibrationEnabled)
            .putString(KEY_SOUND_URI, updated.customSoundUri)
            .putString(KEY_SOUND_NAME, updated.customSoundName)
            .apply()
        _state.value = updated
        return updated
    }
}
