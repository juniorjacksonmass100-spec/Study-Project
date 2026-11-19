package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.data.AppDatabase
import com.example.data.model.AcademicNotificationSettings
import com.example.data.model.ReminderItem
import com.example.data.model.RoutineItem
import com.example.data.model.TimetableItem
import com.example.receiver.RoutineAlarmReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class NotificationReliabilityStatus(
    val notificationsEnabled: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryUnrestricted: Boolean
) {
    val allOptimal: Boolean
        get() = notificationsEnabled && exactAlarmsAllowed && batteryUnrestricted
}

object AlarmScheduler {
    private const val TAG = "AlarmScheduler"

    private const val OFFSET_PREV_EVENING = 100000
    private const val OFFSET_DAY_MORNING = 200000
    private const val OFFSET_ONE_HOUR = 300000
    private const val OFFSET_THIRTY_MIN = 400000
    private const val OFFSET_START_TIME = 500000
    private const val OFFSET_ROUTINE = 600000
    private const val OFFSET_REMINDER = 700000
    private const val OFFSET_POST_LECTURE = 800000

    fun getReliabilityStatus(context: Context): NotificationReliabilityStatus {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val exactAlarmsAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        } else {
            true
        }
        return NotificationReliabilityStatus(
            notificationsEnabled = notificationsEnabled,
            exactAlarmsAllowed = exactAlarmsAllowed,
            batteryUnrestricted = batteryUnrestricted
        )
    }

    suspend fun rescheduleAll(context: Context) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val dao = db.appDao()

        val settings = dao.getAcademicSettingsSync() ?: AcademicNotificationSettings()
        val timetableItems = dao.getAllTimetableItemsSync()
        val reminders = dao.getAllRemindersSync()
        val routines = dao.getAllRoutineItemsSync()

        cancelAllAcademicAlarms(context, timetableItems)
        cancelAllReminderAlarms(context, reminders)
        cancelAllRoutineAlarms(context, routines)

        if (settings.autoAcademicNotificationsEnabled) {
            timetableItems.filter { it.isEnabled }.forEach { item ->
                scheduleTimetableItemAlarms(context, item, settings)
            }
        }

        reminders.forEach { reminder ->
            scheduleReminderAlarm(context, reminder)
        }

        routines.forEach { routine ->
            scheduleRoutineAlarm(context, routine)
        }
    }

    fun scheduleTimetableItemAlarms(
        context: Context,
        item: TimetableItem,
        settings: AcademicNotificationSettings
    ) {
        val soundKey = if (item.type.equals("Tutorial", ignoreCase = true)) {
            settings.tutorialSoundKey
        } else {
            settings.lectureSoundKey
        }

        val (startHour, startMinute) = parseTime(item.startTime)
        val (endHour, endMinute) = parseTime(item.endTime)

        // 1. Previous Evening at 19:00
        if (settings.notifyPreviousEvening) {
            val (prevHour, prevMin) = parseTime(settings.previousEveningTime)
            val cal = getNextOccurrence(item.dayOfWeek, startHour, startMinute)
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cal.set(Calendar.HOUR_OF_DAY, prevHour)
            cal.set(Calendar.MINUTE, prevMin)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            scheduleExact(
                context = context,
                triggerMillis = cal.timeInMillis,
                requestCode = item.id.toInt() + OFFSET_PREV_EVENING,
                title = "Tomorrow: ${item.courseName} ${item.type} 📚",
                message = "Starts tomorrow at ${item.startTime} in ${item.room}. Review your preparation checklist!",
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                soundKey = soundKey,
                useAlarmClockPriority = false
            )
        }

        // 2. Day of Class Morning at 07:00
        if (settings.notifyDayMorning) {
            val (mornHour, mornMin) = parseTime(settings.dayMorningTime)
            val cal = getNextOccurrence(item.dayOfWeek, mornHour, mornMin)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            scheduleExact(
                context = context,
                triggerMillis = cal.timeInMillis,
                requestCode = item.id.toInt() + OFFSET_DAY_MORNING,
                title = "Good Morning! ${item.courseName} Today 🌅",
                message = "Your ${item.type.lowercase()} starts at ${item.startTime} in ${item.room} with ${item.lecturer}.",
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                soundKey = soundKey,
                useAlarmClockPriority = false
            )
        }

        // 3. 1 Hour Before
        if (settings.notifyOneHourBefore) {
            val cal = getNextOccurrence(item.dayOfWeek, startHour, startMinute)
            cal.add(Calendar.HOUR_OF_DAY, -1)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            scheduleExact(
                context = context,
                triggerMillis = cal.timeInMillis,
                requestCode = item.id.toInt() + OFFSET_ONE_HOUR,
                title = "${item.courseName} in 1 Hour ⏳",
                message = "${item.type} starts at ${item.startTime} in Room ${item.room}.",
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                soundKey = soundKey,
                useAlarmClockPriority = true
            )
        }

        // 4. 30 Minutes Before
        if (settings.notifyThirtyMinBefore) {
            val cal = getNextOccurrence(item.dayOfWeek, startHour, startMinute)
            cal.add(Calendar.MINUTE, -30)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            scheduleExact(
                context = context,
                triggerMillis = cal.timeInMillis,
                requestCode = item.id.toInt() + OFFSET_THIRTY_MIN,
                title = "${item.courseName} in 30 Minutes 🏃",
                message = "Head over to ${item.room}. Have your notes and materials ready!",
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                soundKey = soundKey,
                useAlarmClockPriority = true
            )
        }

        // 5. At Start Time (AlarmClock priority so Doze never delays start alert)
        if (settings.notifyAtStartTime) {
            val cal = getNextOccurrence(item.dayOfWeek, startHour, startMinute)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            scheduleExact(
                context = context,
                triggerMillis = cal.timeInMillis,
                requestCode = item.id.toInt() + OFFSET_START_TIME,
                title = "${item.courseName} is Starting Now! 🔔",
                message = "${item.type} with ${item.lecturer} in Room ${item.room}.",
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                soundKey = soundKey,
                useAlarmClockPriority = true
            )
        }

        // 6. Smart Post-Lecture Check-In ("How was the lecture?") right when the class ends
        if (settings.notifyAfterLectureEnd) {
            val cal = getNextOccurrence(item.dayOfWeek, endHour, endMinute)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            scheduleExact(
                context = context,
                triggerMillis = cal.timeInMillis,
                requestCode = item.id.toInt() + OFFSET_POST_LECTURE,
                title = "How was ${item.courseName}? ✨",
                message = "Your ${item.type.lowercase()} just finished (${item.endTime}). Tap to check in & jot a quick takeaway!",
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                soundKey = soundKey,
                checkInCourseCode = item.courseCode,
                checkInCourseName = item.courseName,
                checkInSessionType = item.type,
                useAlarmClockPriority = false
            )
        }
    }

    fun scheduleRoutineAlarm(context: Context, routine: RoutineItem) {
        val (hour, minute) = parseTime(routine.startTime)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        scheduleExact(
            context = context,
            triggerMillis = cal.timeInMillis,
            requestCode = routine.id.toInt() + OFFSET_ROUTINE,
            title = "${routine.title} ⏰",
            message = "${routine.category} window (${routine.startTime} – ${routine.endTime}). Stay consistent!",
            channelId = NotificationHelper.CHANNEL_ROUTINE,
            soundKey = routine.soundKey,
            useAlarmClockPriority = true
        )
    }

    fun cancelTimetableItemAlarms(context: Context, item: TimetableItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(
            OFFSET_PREV_EVENING,
            OFFSET_DAY_MORNING,
            OFFSET_ONE_HOUR,
            OFFSET_THIRTY_MIN,
            OFFSET_START_TIME,
            OFFSET_POST_LECTURE
        ).forEach { offset ->
            cancelRequestCode(context, alarmManager, item.id.toInt() + offset)
        }
    }

    fun cancelAllAcademicAlarms(context: Context, items: List<TimetableItem>) {
        items.forEach { cancelTimetableItemAlarms(context, it) }
    }

    private fun cancelAllReminderAlarms(context: Context, items: List<ReminderItem>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        items.forEach { cancelRequestCode(context, alarmManager, it.id.toInt() + OFFSET_REMINDER) }
    }

    private fun cancelAllRoutineAlarms(context: Context, items: List<RoutineItem>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        items.forEach { cancelRequestCode(context, alarmManager, it.id.toInt() + OFFSET_ROUTINE) }
    }

    private fun cancelRequestCode(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, RoutineAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleReminderAlarm(context: Context, reminder: ReminderItem) {
        if (reminder.dueDateTimeMillis <= System.currentTimeMillis() || reminder.isCompleted) return

        val requestCode = reminder.id.toInt() + OFFSET_REMINDER
        scheduleExact(
            context = context,
            triggerMillis = reminder.dueDateTimeMillis,
            requestCode = requestCode,
            title = "Reminder: ${reminder.title} ⏰",
            message = reminder.description.ifEmpty { "Due now (${reminder.category})" },
            channelId = NotificationHelper.CHANNEL_REMINDERS,
            soundKey = reminder.soundKey,
            useAlarmClockPriority = true
        )
    }

    private fun scheduleExact(
        context: Context,
        triggerMillis: Long,
        requestCode: Int,
        title: String,
        message: String,
        channelId: String,
        soundKey: String,
        checkInCourseCode: String? = null,
        checkInCourseName: String? = null,
        checkInSessionType: String? = null,
        useAlarmClockPriority: Boolean = true
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            action = RoutineAlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(RoutineAlarmReceiver.EXTRA_TITLE, title)
            putExtra(RoutineAlarmReceiver.EXTRA_MESSAGE, message)
            putExtra(RoutineAlarmReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(RoutineAlarmReceiver.EXTRA_SOUND_KEY, soundKey)
            putExtra(RoutineAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            if (!checkInCourseName.isNullOrBlank()) {
                putExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_CODE, checkInCourseCode.orEmpty())
                putExtra(NotificationHelper.EXTRA_CHECKIN_COURSE_NAME, checkInCourseName)
                putExtra(NotificationHelper.EXTRA_CHECKIN_SESSION_TYPE, checkInSessionType ?: "Lecture")
            }
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canExact) {
                if (useAlarmClockPriority) {
                    // AlarmClock alarms bypass Android Doze throttling completely across OEMs
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                        pendingIntent
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Exact alarm permission missing, fallback to setAndAllowWhileIdle", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun parseTime(timeStr: String): Pair<Int, Int> {
        val parts = timeStr.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return Pair(hour, min)
    }

    private fun getNextOccurrence(dayOfWeek: Int, hour: Int, minute: Int): Calendar {
        val targetDay = when (dayOfWeek) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> Calendar.MONDAY
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        while (cal.get(Calendar.DAY_OF_WEEK) != targetDay) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        return cal
    }
}
