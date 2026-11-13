package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AppDao
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserProfile::class,
        TimetableItem::class,
        PreparationItem::class,
        RoutineItem::class,
        ReminderItem::class,
        AcademicNotificationSettings::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "studysync_local.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).populateInitialDefaults()
                            }
                        }
                    })
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    suspend fun populateInitialDefaults() {
        val dao = appDao()

        if (dao.getUserProfileSync() == null) {
            dao.saveUserProfile(
                UserProfile(
                    id = 1,
                    name = "",
                    email = "",
                    stream = "BEF 2A",
                    groupName = "G1",
                    isLoggedIn = false,
                    isOnboarded = false
                )
            )
        }

        if (dao.getAcademicSettingsSync() == null) {
            dao.saveAcademicSettings(
                AcademicNotificationSettings(
                    id = 1,
                    autoAcademicNotificationsEnabled = true,
                    notifyPreviousEvening = true,
                    previousEveningTime = "19:00",
                    notifyDayMorning = true,
                    dayMorningTime = "07:00",
                    notifyOneHourBefore = true,
                    notifyThirtyMinBefore = true,
                    notifyAtStartTime = true,
                    lectureSoundKey = "sound_gentle_bell",
                    tutorialSoundKey = "sound_soft_piano",
                    assignmentSoundKey = "sound_cute_notification",
                    personalSoundKey = "sound_calm_melody"
                )
            )
        }

        // Seed default daily routines for the student
        val routines = listOf(
            RoutineItem(title = "Morning Devotion & Reflection", category = "Devotion", startTime = "06:00", endTime = "06:30", priority = "HIGH", soundKey = "sound_calm_melody"),
            RoutineItem(title = "Morning Routine & Healthy Breakfast", category = "Morning Routine", startTime = "06:30", endTime = "07:15", priority = "MEDIUM", soundKey = "sound_morning_chime"),
            RoutineItem(title = "Fitness & Refreshment", category = "Exercise", startTime = "07:30", endTime = "08:15", priority = "MEDIUM", soundKey = "sound_cute_notification"),
            RoutineItem(title = "Daily Review & Study Session", category = "Study Session", startTime = "18:00", endTime = "19:30", priority = "HIGH", soundKey = "sound_soft_piano"),
            RoutineItem(title = "Personal Reading & Skill Building", category = "Personal", startTime = "20:00", endTime = "21:00", priority = "LOW", soundKey = "sound_calm_melody"),
            RoutineItem(title = "Prepare Bags & Sleep Wind-down", category = "Sleep", startTime = "22:30", endTime = "23:00", priority = "HIGH", soundKey = "sound_wake_up_melody")
        )
        routines.forEach { dao.insertRoutineItem(it) }
    }
}
