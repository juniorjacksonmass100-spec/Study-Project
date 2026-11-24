package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audio.SoundPlayer
import com.example.notification.AlarmScheduler
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RoutineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Timetable Reminder"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "You have an upcoming academic activity."
        val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID) ?: NotificationHelper.CHANNEL_ACADEMIC
        val soundKey = intent.getStringExtra(EXTRA_SOUND_KEY)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, (System.currentTimeMillis() % 100000).toInt())

        if (isDuplicateTrigger(context, notificationId)) {
            return
        }

        val checkInCode = intent.getStringExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_CODE)
        val checkInName = intent.getStringExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_NAME)
        val checkInType = intent.getStringExtra(NotificationHelper.EXTRA_CHECKIN_SESSION_TYPE)

        NotificationHelper.showNotification(
            context = context,
            notificationId = notificationId,
            title = title,
            message = message,
            channelId = channelId,
            soundKey = soundKey,
            checkInCourseCode = checkInCode,
            checkInCourseName = checkInName,
            checkInSessionType = checkInType
        )

        if (!soundKey.isNullOrEmpty()) {
            SoundPlayer.playSound(context, soundKey)
        }

        // Self-healing persistence: re-arm next week's recurring lecture / tomorrow's routine alarms immediately
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmScheduler.rescheduleAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isDuplicateTrigger(context: Context, notificationId: Int): Boolean {
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences(PREFS_DEDUP, Context.MODE_PRIVATE)
        val key = "last_$notificationId"
        val lastFired = prefs.getLong(key, 0L)
        if (lastFired > 0L && (now - lastFired) in 0L..DEDUP_WINDOW_MS) {
            return true
        }
        val editor = prefs.edit().putLong(key, now)
        // Prune stale timestamps older than 1 hour so prefs stay tiny
        prefs.all.forEach { (k, v) ->
            if (k != key && v is Long && (now - v) > 3_600_000L) {
                editor.remove(k)
            }
        }
        editor.apply()
        return false
    }

    companion object {
        private const val PREFS_DEDUP = "studysync_alarm_dedup"
        private const val DEDUP_WINDOW_MS = 90_000L

        const val ACTION_ALARM_TRIGGER = "com.example.studysync.ALARM_TRIGGER"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"
        const val EXTRA_SOUND_KEY = "extra_sound_key"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
