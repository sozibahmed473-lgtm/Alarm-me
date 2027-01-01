package com.alarmme.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alarmme.app.data.AlarmPrefs

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.alarmme.app.ACTION_TRIGGER_ALARM"
        const val ACTION_PAUSE_RESUME = "com.alarmme.app.ACTION_PAUSE_RESUME"
        const val ACTION_STOP_LOOP = "com.alarmme.app.ACTION_STOP_LOOP"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TRIGGER_ALARM -> {
                AlarmService.startRinging(context)
            }
            ACTION_PAUSE_RESUME -> {
                val state = AlarmPrefs.load(context)
                if (state.isPaused) {
                    AlarmScheduler.resumeLoop(context)
                } else {
                    AlarmScheduler.pauseLoop(context)
                }
            }
            ACTION_STOP_LOOP -> {
                AlarmScheduler.stopLoop(context)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                val state = AlarmPrefs.load(context)
                if (state.isRunning && !state.isPaused) {
                    val now = System.currentTimeMillis()
                    if (state.nextTriggerAtMillis > now) {
                        AlarmScheduler.scheduleExact(context, state.nextTriggerAtMillis)
                        AlarmService.startCountdown(context)
                    } else {
                        AlarmScheduler.startNewLoop(context, state.intervalMillis)
                    }
                }
            }
        }
    }
}
