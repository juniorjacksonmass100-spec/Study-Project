package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User profile information, auth session, academic stream/group, and visual customisation.
 */
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val email: String = "",
    val stream: String = "BEF 2A",
    val groupName: String = "G1",
    val authUserId: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    val role: String = "student",
    val lastSyncedVersion: Int = 0,
    val isLoggedIn: Boolean = false,
    val avatarUri: String? = null,
    val customBackgroundUri: String? = null,
    val backgroundBlur: Float = 0f,          // 0f to 20f (default 0f for crisp fast rendering)
    val backgroundBrightness: Float = 0.85f, // 0.3f to 1.5f
    val themeMode: String = "AUTO_TIME",     // AUTO_TIME, PERMANENT_LIGHT, PERMANENT_DARK
    val reducedMotion: Boolean = false,
    val defaultSoundKey: String = "sound_cute_notification",
    val vibrationEnabled: Boolean = true,
    val isOnboarded: Boolean = false
)

/**
 * University lecture and tutorial timetable item.
 */
@Entity(tableName = "timetable_items")
data class TimetableItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stream: String = "BEF 2A",
    val groupName: String = "ALL",
    val dayOfWeek: Int, // 1 = Monday, 2 = Tuesday, ..., 7 = Sunday
    val startTime: String, // e.g. "10:00"
    val endTime: String,   // e.g. "12:00"
    val type: String,      // "Lecture" or "Tutorial"
    val courseCode: String, // e.g. "AFU 07303"
    val courseName: String, // e.g. "Corporate Finance"
    val room: String,       // e.g. "IFM_MK2"
    val lecturer: String,   // e.g. "Mapendo, J / Ngole, S"
    val colorHex: String = "#6C5CE7",
    val isEnabled: Boolean = true,
    val isOfficialSynced: Boolean = true
)

/**
 * Intelligent preparation checklist item linked to a timetable course or session.
 */
@Entity(tableName = "preparation_items")
data class PreparationItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timetableId: Long,
    val courseCode: String,
    val title: String,
    val isCompleted: Boolean = false,
    val category: String = "Equipment" // "Equipment", "Reading", "Notes", "Exercise"
)

/**
 * Daily routine activity (wake up, devotion, study, exercise, sleep, etc.)
 */
@Entity(tableName = "routine_items")
data class RoutineItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // "Morning Routine", "Devotion", "Exercise", "Study Session", "Personal", "Sleep"
    val dayOfWeek: Int = 0, // 0 = every day, 1 = Mon ... 7 = Sun
    val startTime: String,  // e.g. "06:00"
    val endTime: String,    // e.g. "06:30"
    val isCompleted: Boolean = false,
    val priority: String = "MEDIUM", // "HIGH", "MEDIUM", "LOW"
    val soundKey: String = "sound_morning_chime"
)

/**
 * Personal academic reminder and task item (assignments, exams, deadlines).
 */
@Entity(tableName = "reminders")
data class ReminderItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Assignment", // "Assignment", "Exam", "Personal", "Task"
    val dueDateTimeMillis: Long,
    val priority: String = "HIGH", // "HIGH", "MEDIUM", "LOW"
    val isCompleted: Boolean = false,
    val soundKey: String = "sound_cute_notification"
)

/**
 * Academic notification settings for automatic lecture & tutorial scheduling.
 */
@Entity(tableName = "academic_notification_settings")
data class AcademicNotificationSettings(
    @PrimaryKey val id: Int = 1,
    val autoAcademicNotificationsEnabled: Boolean = true,
    val notifyPreviousEvening: Boolean = true,
    val previousEveningTime: String = "19:00",
    val notifyDayMorning: Boolean = true,
    val dayMorningTime: String = "07:00",
    val notifyOneHourBefore: Boolean = true,
    val notifyThirtyMinBefore: Boolean = true,
    val notifyAtStartTime: Boolean = true,
    val lectureSoundKey: String = "sound_gentle_bell",
    val tutorialSoundKey: String = "sound_soft_piano",
    val assignmentSoundKey: String = "sound_cute_notification",
    val personalSoundKey: String = "sound_calm_melody"
)
