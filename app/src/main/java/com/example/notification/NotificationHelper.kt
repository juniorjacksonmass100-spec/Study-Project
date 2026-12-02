package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ReminderAlarmActivity
import com.example.i18n.LanguagePrefs
import com.example.i18n.stringsFor
import com.example.receiver.NotificationActionReceiver

object NotificationHelper {

    const val CHANNEL_ACADEMIC = "studysync_academic_channel"
    const val CHANNEL_ACADEMIC_SILENT = "studysync_academic_silent_channel"
    const val CHANNEL_ROUTINE = "studysync_routine_channel"
    const val CHANNEL_REMINDERS = "studysync_reminders_channel"
    const val CHANNEL_ANNOUNCEMENTS = "studysync_announcements_channel"
    const val CHANNEL_FOCUS = "studysync_focus_channel"

    const val EXTRA_CHECKIN_COURSE_CODE = "extra_checkin_course_code"
    const val EXTRA_CHECKIN_COURSE_NAME = "extra_checkin_course_name"
    const val EXTRA_CHECKIN_SESSION_TYPE = "extra_checkin_session_type"

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            return manager.canUseFullScreenIntent()
        }
        return true
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
    }

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val academicChannel = NotificationChannel(
                CHANNEL_ACADEMIC,
                "Academic Lectures & Tutorials",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Automatic reminders for university lectures, tutorials, class prep, and post-lecture check-ins."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
            }

            val academicSilentChannel = NotificationChannel(
                CHANNEL_ACADEMIC_SILENT,
                "Muted Class Alerts (During Ongoing Lecture)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent reminders for upcoming classes delivered without sound or vibration when another lecture is already in progress."
                setSound(null, null)
                enableVibration(false)
            }

            val routineChannel = NotificationChannel(
                CHANNEL_ROUTINE,
                "Daily Routine & Habits",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily wake up, devotion, exercise, and study session prompts."
                enableVibration(true)
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Tasks, Assignments & Custom Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Due date alarms for custom reminders, assignments, exams, and personal tasks."
                enableVibration(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val announcementChannel = NotificationChannel(
                CHANNEL_ANNOUNCEMENTS,
                "Campus News & Urgent Notices",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live announcements, room updates, and campus alerts from administrators."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 120, 300)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                "Study Focus Mode",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Completion alerts for timed study focus sessions."
                enableVibration(true)
            }

            manager.createNotificationChannel(academicChannel)
            manager.createNotificationChannel(academicSilentChannel)
            manager.createNotificationChannel(routineChannel)
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(announcementChannel)
            manager.createNotificationChannel(focusChannel)
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        channelId: String = CHANNEL_ACADEMIC,
        subText: String? = null,
        soundKey: String? = null,
        checkInCourseCode: String? = null,
        checkInCourseName: String? = null,
        checkInSessionType: String? = null,
        silent: Boolean = false
    ) {
        createNotificationChannels(context)
        val strings = stringsFor(LanguagePrefs.getLanguage(context))

        val effectiveChannelId = if (silent && channelId == CHANNEL_ACADEMIC) {
            CHANNEL_ACADEMIC_SILENT
        } else {
            channelId
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!checkInCourseName.isNullOrBlank()) {
                putExtra(EXTRA_CHECKIN_COURSE_CODE, checkInCourseCode.orEmpty())
                putExtra(EXTRA_CHECKIN_COURSE_NAME, checkInCourseName)
                putExtra(EXTRA_CHECKIN_SESSION_TYPE, checkInSessionType ?: "Lecture")
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DISMISS
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, effectiveChannelId)
            .setSmallIcon(R.drawable.ic_launcher_studysync)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(if (silent) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_MAX)
            .setCategory(
                when {
                    channelId == CHANNEL_ANNOUNCEMENTS -> NotificationCompat.CATEGORY_MESSAGE
                    silent -> NotificationCompat.CATEGORY_REMINDER
                    else -> NotificationCompat.CATEGORY_ALARM
                }
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(silent)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!checkInCourseName.isNullOrBlank()) {
            builder.addAction(R.drawable.ic_launcher_studysync, strings.notifActionRateClass, pendingIntent)
        }
        builder.addAction(R.drawable.ic_launcher_studysync, strings.notifActionDismiss, dismissPendingIntent)

        val resolvedSubText = subText ?: if (silent) strings.notifMutedSubText else null
        if (!resolvedSubText.isNullOrEmpty()) {
            builder.setSubText(resolvedSubText)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())
    }

    /**
     * Full-screen ringing alarm notification used ONLY for Custom Reminders.
     */
    fun showFullScreenReminderAlarmNotification(
        context: Context,
        notificationId: Int,
        reminderId: Long,
        title: String,
        message: String,
        category: String,
        priority: String,
        soundKey: String
    ): Intent {
        createNotificationChannels(context)
        val strings = stringsFor(LanguagePrefs.getLanguage(context))

        val alarmActivityIntent = Intent(context, ReminderAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ReminderAlarmActivity.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderAlarmActivity.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(ReminderAlarmActivity.EXTRA_TITLE, title)
            putExtra(ReminderAlarmActivity.EXTRA_MESSAGE, message)
            putExtra(ReminderAlarmActivity.EXTRA_CATEGORY, category)
            putExtra(ReminderAlarmActivity.EXTRA_PRIORITY, priority)
            putExtra(ReminderAlarmActivity.EXTRA_SOUND_KEY, soundKey)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            alarmActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_STOP_ALARM
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(NotificationActionReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE_ALARM
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(NotificationActionReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(NotificationActionReceiver.EXTRA_SNOOZE_MINUTES, 5)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 3,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_studysync)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setDeleteIntent(stopPendingIntent)
            .addAction(R.drawable.ic_launcher_studysync, strings.notifActionStopAlarm, stopPendingIntent)
            .addAction(R.drawable.ic_launcher_studysync, strings.notifActionSnooze5m, snoozePendingIntent)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())

        return alarmActivityIntent
    }

    fun showTestNotification(context: Context) {
        val strings = stringsFor(LanguagePrefs.getLanguage(context))
        showNotification(
            context = context,
            notificationId = 9999,
            title = strings.notifTestTitle,
            message = strings.notifTestBody,
            channelId = CHANNEL_ACADEMIC,
            subText = strings.appName
        )
    }
}
