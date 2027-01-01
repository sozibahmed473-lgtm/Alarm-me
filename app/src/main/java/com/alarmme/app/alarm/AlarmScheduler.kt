package com.alarmme.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.alarmme.app.MainActivity
import com.alarmme.app.data.AlarmPrefs

object AlarmScheduler {
    private const val REQUEST_CODE_ALARM = 1001
    private const val REQUEST_CODE_SHOW = 1002

    fun startNewLoop(context: Context, intervalMillis: Long) {
        if (intervalMillis <= 0L) return
        val triggerAt = System.currentTimeMillis() + intervalMillis
        AlarmPrefs.update(context) {
            it.copy(
                intervalMillis = intervalMillis,
                isRunning = true,
                isPaused = false,
                isRinging = false,
                nextTriggerAtMillis = triggerAt,
                remainingMillisWhenPaused = 0L
            )
        }
        scheduleExact(context, triggerAt)
        AlarmService.startCountdown(context)
    }

    fun pauseLoop(context: Context) {
        val current = AlarmPrefs.load(context)
        if (!current.isRunning || current.isPaused) return
        val remaining = (current.nextTriggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1000L)
        cancelAlarm(context)
        AlarmPrefs.update(context) {
            it.copy(
                isPaused = true,
                isRinging = false,
                remainingMillisWhenPaused = remaining
            )
        }
        AlarmService.startCountdown(context)
    }

    fun resumeLoop(context: Context) {
        val current = AlarmPrefs.load(context)
        if (!current.isRunning || !current.isPaused) return
        val remaining = current.remainingMillisWhenPaused.coerceAtLeast(1000L)
        val triggerAt = System.currentTimeMillis() + remaining
        AlarmPrefs.update(context) {
            it.copy(
                isPaused = false,
                isRinging = false,
                nextTriggerAtMillis = triggerAt,
                remainingMillisWhenPaused = 0L
            )
        }
        scheduleExact(context, triggerAt)
        AlarmService.startCountdown(context)
    }

    fun dismissAndStartNext(context: Context) {
        val current = AlarmPrefs.load(context)
        val triggerAt = System.currentTimeMillis() + current.intervalMillis
        AlarmPrefs.update(context) {
            it.copy(
                isRunning = true,
                isPaused = false,
                isRinging = false,
                nextTriggerAtMillis = triggerAt,
                remainingMillisWhenPaused = 0L
            )
        }
        scheduleExact(context, triggerAt)
        AlarmService.startCountdown(context)
    }

    fun stopLoop(context: Context) {
        cancelAlarm(context)
        AlarmPrefs.update(context) {
            it.copy(
                isRunning = false,
                isPaused = false,
                isRinging = false,
                nextTriggerAtMillis = 0L,
                remainingMillisWhenPaused = 0L
            )
        }
        AlarmService.stopAll(context)
    }

    fun scheduleExact(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager.setAlarmClock(info, pendingIntent)
        } catch (_: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
