package com.example.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audio.SoundPlayer
import com.example.data.AppDatabase
import com.example.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val snoozeMinutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 5)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            ACTION_DISMISS -> {
                if (notificationId != -1) {
                    manager.cancel(notificationId)
                }
            }
            ACTION_STOP_ALARM -> {
                SoundPlayer.stopAlarmLoop(context.applicationContext)
                if (notificationId != -1) {
                    manager.cancel(notificationId)
                }
            }
            ACTION_SNOOZE_ALARM -> {
                SoundPlayer.stopAlarmLoop(context.applicationContext)
                if (notificationId != -1) {
                    manager.cancel(notificationId)
                }
                if (reminderId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val appContext = context.applicationContext
                            val repo = Repository(AppDatabase.getInstance(appContext).appDao(), appContext)
                            repo.snoozeReminder(reminderId, snoozeMinutes)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            ACTION_COMPLETE_REMINDER -> {
                SoundPlayer.stopAlarmLoop(context.applicationContext)
                if (notificationId != -1) {
                    manager.cancel(notificationId)
                }
                if (reminderId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val appContext = context.applicationContext
                            val repo = Repository(AppDatabase.getInstance(appContext).appDao(), appContext)
                            repo.completeOrAdvanceReminder(reminderId)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            ACTION_FOCUS_PAUSE -> {
                val actIntent = Intent(context, com.example.MainActivity::class.java).apply {
                    action = ACTION_FOCUS_PAUSE
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.startActivity(actIntent)
            }
            ACTION_FOCUS_RESUME -> {
                val actIntent = Intent(context, com.example.MainActivity::class.java).apply {
                    action = ACTION_FOCUS_RESUME
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.startActivity(actIntent)
            }
            ACTION_FOCUS_STOP -> {
                val actIntent = Intent(context, com.example.MainActivity::class.java).apply {
                    action = ACTION_FOCUS_STOP
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.startActivity(actIntent)
            }
        }
    }

    companion object {
        const val ACTION_DISMISS = "com.example.studysync.ACTION_DISMISS"
        const val ACTION_STOP_ALARM = "com.example.studysync.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.studysync.ACTION_SNOOZE_ALARM"
        const val ACTION_COMPLETE_REMINDER = "com.example.studysync.ACTION_COMPLETE_REMINDER"
        const val ACTION_FOCUS_PAUSE = "com.example.studysync.ACTION_FOCUS_PAUSE"
        const val ACTION_FOCUS_RESUME = "com.example.studysync.ACTION_FOCUS_RESUME"
        const val ACTION_FOCUS_STOP = "com.example.studysync.ACTION_FOCUS_STOP"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"
    }
}
