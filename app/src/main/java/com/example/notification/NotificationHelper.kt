package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.receiver.NotificationActionReceiver

object NotificationHelper {

    const val CHANNEL_ACADEMIC = "studysync_academic_channel"
    const val CHANNEL_ROUTINE = "studysync_routine_channel"
    const val CHANNEL_REMINDERS = "studysync_reminders_channel"
    const val CHANNEL_ANNOUNCEMENTS = "studysync_announcements_channel"

    const val EXTRA_CHECKIN_COURSE_CODE = "extra_checkin_course_code"
    const val EXTRA_CHECKIN_COURSE_NAME = "extra_checkin_course_name"
    const val EXTRA_CHECKIN_SESSION_TYPE = "extra_checkin_session_type"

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
                "Tasks, Assignments & Deadlines",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Due date reminders for assignments, exams, and personal tasks."
                enableVibration(true)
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

            manager.createNotificationChannel(academicChannel)
            manager.createNotificationChannel(routineChannel)
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(announcementChannel)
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
        checkInSessionType: String? = null
    ) {
        createNotificationChannels(context)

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

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_studysync)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(
                if (channelId == CHANNEL_ANNOUNCEMENTS) NotificationCompat.CATEGORY_MESSAGE
                else NotificationCompat.CATEGORY_ALARM
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!checkInCourseName.isNullOrBlank()) {
            builder.addAction(R.drawable.ic_launcher_studysync, "Rate Class", pendingIntent)
        }
        builder.addAction(R.drawable.ic_launcher_studysync, "Dismiss", dismissPendingIntent)

        if (!subText.isNullOrEmpty()) {
            builder.setSubText(subText)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())
    }

    fun showTestNotification(context: Context) {
        showNotification(
            context = context,
            notificationId = 9999,
            title = "Timetable Reminder Notification Active 🔔",
            message = "All academic reminders, post-lecture check-ins, and daily alarms are synced!",
            channelId = CHANNEL_ACADEMIC,
            subText = "System Verification"
        )
    }
}
