package com.example.data

import android.content.Context
import android.net.Uri
import com.example.cloud.CloudAuthResult
import com.example.cloud.CloudSyncClient
import com.example.cloud.CloudVersionInfo
import com.example.data.dao.AppDao
import com.example.data.model.*
import com.example.notification.AlarmScheduler
import com.example.notification.NotificationHelper
import com.example.parser.OfflineTimetableParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

sealed class AuthActionResult {
    data object Success : AuthActionResult()
    data class InfoMessage(val message: String) : AuthActionResult()
    data class Error(val message: String) : AuthActionResult()
}

class Repository(private val dao: AppDao, private val context: Context) {

    // --- Profile ---
    val userProfile: Flow<UserProfile?> = dao.getUserProfile()

    suspend fun getUserProfileSync(): UserProfile? = dao.getUserProfileSync()

    suspend fun saveUserProfile(profile: UserProfile) {
        dao.saveUserProfile(profile)
    }

    suspend fun copyImageToAppStorage(uri: Uri, filename: String): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "user_images").apply { mkdirs() }
            val file = File(dir, filename)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // --- Cloud Authentication & Automatic Timetable Assignment ---
    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        stream: String,
        groupName: String
    ): AuthActionResult = withContext(Dispatchers.IO) {
        when (val res = CloudSyncClient.signUp(email, password, fullName, stream, groupName)) {
            is CloudAuthResult.Success -> {
                val cloudProfile = res.profile
                val currentLocal = dao.getUserProfileSync() ?: UserProfile()
                dao.saveUserProfile(
                    currentLocal.copy(
                        name = cloudProfile.fullName,
                        email = cloudProfile.email,
                        stream = cloudProfile.stream,
                        groupName = cloudProfile.groupName,
                        authUserId = cloudProfile.userId,
                        accessToken = cloudProfile.accessToken,
                        refreshToken = cloudProfile.refreshToken,
                        role = cloudProfile.role,
                        isLoggedIn = true,
                        isOnboarded = true
                    )
                )
                provisionTimetableForUser(
                    stream = cloudProfile.stream,
                    groupName = cloudProfile.groupName,
                    accessToken = cloudProfile.accessToken,
                    notifyOnUpdate = false
                )
                AuthActionResult.Success
            }
            is CloudAuthResult.EmailConfirmationRequired -> {
                AuthActionResult.InfoMessage(res.message)
            }
            is CloudAuthResult.Error -> {
                AuthActionResult.Error(res.message)
            }
        }
    }

    suspend fun signIn(email: String, password: String): AuthActionResult = withContext(Dispatchers.IO) {
        when (val res = CloudSyncClient.signIn(email, password)) {
            is CloudAuthResult.Success -> {
                val cloudProfile = res.profile
                val currentLocal = dao.getUserProfileSync() ?: UserProfile()
                dao.saveUserProfile(
                    currentLocal.copy(
                        name = cloudProfile.fullName,
                        email = cloudProfile.email,
                        stream = cloudProfile.stream,
                        groupName = cloudProfile.groupName,
                        authUserId = cloudProfile.userId,
                        accessToken = cloudProfile.accessToken,
                        refreshToken = cloudProfile.refreshToken,
                        role = cloudProfile.role,
                        isLoggedIn = true,
                        isOnboarded = true
                    )
                )
                provisionTimetableForUser(
                    stream = cloudProfile.stream,
                    groupName = cloudProfile.groupName,
                    accessToken = cloudProfile.accessToken,
                    notifyOnUpdate = false
                )
                AuthActionResult.Success
            }
            is CloudAuthResult.EmailConfirmationRequired -> {
                AuthActionResult.InfoMessage(res.message)
            }
            is CloudAuthResult.Error -> {
                AuthActionResult.Error(res.message)
            }
        }
    }

    suspend fun switchStreamAndGroup(newStream: String, newGroup: String): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getUserProfileSync() ?: return@withContext false
        if (current.accessToken.isNotBlank() && current.authUserId.isNotBlank()) {
            CloudSyncClient.upsertProfile(
                accessToken = current.accessToken,
                userId = current.authUserId,
                fullName = current.name,
                stream = newStream,
                groupName = newGroup
            )
        }
        dao.saveUserProfile(
            current.copy(
                stream = newStream,
                groupName = newGroup,
                lastSyncedVersion = 0
            )
        )
        provisionTimetableForUser(
            stream = newStream,
            groupName = newGroup,
            accessToken = current.accessToken,
            notifyOnUpdate = false
        )
        true
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val current = dao.getUserProfileSync() ?: UserProfile()
        dao.saveUserProfile(
            current.copy(
                isLoggedIn = false,
                accessToken = "",
                refreshToken = ""
            )
        )
    }

    /**
     * Fetches the official timetable for the student's stream and group from the cloud database
     * (falling back cleanly to the verified bundled BEF catalog if offline or unseeded),
     * preserves preparation checklist state, and reschedules native Android alarms.
     */
    suspend fun provisionTimetableForUser(
        stream: String,
        groupName: String,
        accessToken: String?,
        notifyOnUpdate: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val cloudRows = CloudSyncClient.fetchTimetableForStreamAndGroup(stream, groupName, accessToken)
        val versionInfo = CloudSyncClient.fetchVersionInfo(stream, accessToken)

        val resolvedItems: List<TimetableItem> = if (!cloudRows.isNullOrEmpty()) {
            cloudRows.map { it.toTimetableItem() }
        } else {
            // Fallback to verified local BEF catalog if cloud rows are not yet seeded or offline
            UniversityTimetablesCatalog.getTimetableFor(stream, groupName)
        }

        if (resolvedItems.isEmpty()) return@withContext false

        applyOfficialTimetableSync(resolvedItems)

        val currentProfile = dao.getUserProfileSync()
        if (currentProfile != null && versionInfo != null) {
            dao.saveUserProfile(currentProfile.copy(lastSyncedVersion = versionInfo.version))
        }

        if (notifyOnUpdate) {
            val summary = versionInfo?.changeSummary?.takeIf { it.isNotBlank() }
                ?: "Your $stream ($groupName) class schedule has been updated."
            NotificationHelper.showNotification(
                context = context,
                notificationId = 8801,
                title = "Schedule Updated ✨",
                message = summary,
                channelId = NotificationHelper.CHANNEL_ACADEMIC,
                subText = "$stream • $groupName"
            )
        }

        true
    }

    /**
     * Checks remote version metadata; if a newer timetable version exists, syncs automatically.
     * Also returns CloudVersionInfo so the UI can check for new APK releases.
     */
    suspend fun checkForRemoteUpdates(notifyOnUpdate: Boolean = true): CloudVersionInfo? = withContext(Dispatchers.IO) {
        val profile = dao.getUserProfileSync() ?: return@withContext null
        if (!profile.isLoggedIn) return@withContext null

        var token = profile.accessToken
        val versionInfo = CloudSyncClient.fetchVersionInfo(profile.stream, token)
            ?: run {
                // Attempt token refresh once if needed
                if (profile.refreshToken.isNotBlank()) {
                    val refreshed = CloudSyncClient.refreshSession(profile.refreshToken)
                    if (refreshed != null) {
                        token = refreshed.first
                        dao.saveUserProfile(
                            profile.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
                        )
                        CloudSyncClient.fetchVersionInfo(profile.stream, token)
                    } else null
                } else null
            } ?: return@withContext null

        if (versionInfo.version > profile.lastSyncedVersion) {
            provisionTimetableForUser(
                stream = profile.stream,
                groupName = profile.groupName,
                accessToken = token,
                notifyOnUpdate = notifyOnUpdate
            )
        }

        versionInfo
    }

    private suspend fun applyOfficialTimetableSync(newOfficialItems: List<TimetableItem>) {
        val existingAll = dao.getAllTimetableItemsSync()
        val existingPreps = dao.getAllPreparationItemsSync()
        val completedByCourseAndTitle = existingPreps
            .filter { it.isCompleted }
            .map { "${it.courseCode}::${it.title}" }
            .toSet()

        AlarmScheduler.cancelAllAcademicAlarms(context, existingAll)
        dao.clearOfficialSyncedTimetableItems()

        val insertedIds = dao.insertTimetableItems(newOfficialItems)

        // Generate default preparation items if course doesn't already have preparation entries
        val existingCoursesWithPreps = existingPreps.map { it.courseCode }.toMutableSet()
        val toInsertPreps = mutableListOf<PreparationItem>()

        insertedIds.forEachIndexed { index, id ->
            val item = newOfficialItems.getOrNull(index) ?: return@forEachIndexed
            if (item.courseCode !in existingCoursesWithPreps) {
                existingCoursesWithPreps.add(item.courseCode)
                val templates = defaultPreparationsFor(item)
                templates.forEach { prep ->
                    val key = "${prep.courseCode}::${prep.title}"
                    toInsertPreps.add(
                        prep.copy(
                            timetableId = id,
                            isCompleted = key in completedByCourseAndTitle
                        )
                    )
                }
            }
        }

        if (toInsertPreps.isNotEmpty()) {
            dao.insertPreparationItems(toInsertPreps)
        }

        AlarmScheduler.rescheduleAll(context)
    }

    private fun defaultPreparationsFor(item: TimetableItem): List<PreparationItem> {
        return when {
            item.courseName.contains("Econometrics", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Review regression formulas & statistical tests", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Bring scientific calculator & statistical tables", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Complete problem set practice exercises", category = "Exercise"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Confirm venue: ${item.room}", category = "Equipment")
            )
            item.courseName.contains("Corporate Finance", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Review capital budgeting & cash flow models", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Bring financial calculator & formula sheet", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Read assigned case study", category = "Reading")
            )
            item.courseName.contains("Managerial", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Review market structure & pricing strategies", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Read chapter on game theory and oligopoly", category = "Reading")
            )
            item.courseName.contains("Marketing", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Read assigned chapter on Consumer Behavior", category = "Reading"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Pack presentation notes & notebook", category = "Equipment")
            )
            else -> listOf(
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Review previous session notes", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Pack notebook, pens & course syllabus", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = item.courseCode, title = "Confirm venue: ${item.room}", category = "Equipment")
            )
        }
    }

    // --- Timetable ---
    val allTimetableItems: Flow<List<TimetableItem>> = dao.getAllTimetableItems()

    suspend fun insertTimetableItem(item: TimetableItem): Long {
        val localItem = item.copy(isOfficialSynced = false)
        val id = dao.insertTimetableItem(localItem)
        val defaultPreps = defaultPreparationsFor(localItem).map { it.copy(timetableId = id) }
        dao.insertPreparationItems(defaultPreps)
        AlarmScheduler.rescheduleAll(context)
        return id
    }

    suspend fun updateTimetableItem(item: TimetableItem) {
        dao.updateTimetableItem(item)
        AlarmScheduler.rescheduleAll(context)
    }

    suspend fun deleteTimetableItem(item: TimetableItem) {
        AlarmScheduler.cancelTimetableItemAlarms(context, item)
        dao.deletePreparationsForTimetable(item.id)
        dao.deleteTimetableItem(item)
    }

    suspend fun replaceTimetable(items: List<TimetableItem>) {
        val existing = dao.getAllTimetableItemsSync()
        AlarmScheduler.cancelAllAcademicAlarms(context, existing)
        dao.clearAllTimetableItems()
        val ids = dao.insertTimetableItems(items)
        ids.forEachIndexed { index, id ->
            val itm = items.getOrNull(index) ?: return@forEachIndexed
            dao.insertPreparationItems(defaultPreparationsFor(itm).map { it.copy(timetableId = id) })
        }
        AlarmScheduler.rescheduleAll(context)
    }

    // --- Preparation ---
    val allPreparationItems: Flow<List<PreparationItem>> = dao.getAllPreparationItems()

    suspend fun insertPreparationItem(item: PreparationItem): Long =
        dao.insertPreparationItem(item)

    suspend fun togglePreparation(item: PreparationItem) {
        dao.updatePreparationItem(item.copy(isCompleted = !item.isCompleted))
    }

    suspend fun deletePreparation(item: PreparationItem) {
        dao.deletePreparationItem(item)
    }

    // --- Daily Routine ---
    val allRoutineItems: Flow<List<RoutineItem>> = dao.getAllRoutineItems()

    suspend fun insertRoutineItem(item: RoutineItem): Long =
        dao.insertRoutineItem(item)

    suspend fun toggleRoutine(item: RoutineItem) {
        dao.setRoutineCompleted(item.id, !item.isCompleted)
    }

    suspend fun resetAllRoutines() {
        dao.resetAllRoutineCompletion()
    }

    suspend fun deleteRoutineItem(item: RoutineItem) =
        dao.deleteRoutineItem(item)

    // --- Reminders & Tasks ---
    val allReminders: Flow<List<ReminderItem>> = dao.getAllReminders()

    suspend fun insertReminder(item: ReminderItem): Long {
        val id = dao.insertReminder(item)
        val created = item.copy(id = id)
        AlarmScheduler.scheduleReminderAlarm(context, created)
        return id
    }

    suspend fun toggleReminder(item: ReminderItem) {
        dao.setReminderCompleted(item.id, !item.isCompleted)
    }

    suspend fun deleteReminder(item: ReminderItem) =
        dao.deleteReminder(item)

    // --- Academic Settings ---
    val academicSettings: Flow<AcademicNotificationSettings?> = dao.getAcademicSettings()

    suspend fun saveAcademicSettings(settings: AcademicNotificationSettings) {
        dao.saveAcademicSettings(settings)
        AlarmScheduler.rescheduleAll(context)
    }

    // --- Local Backup & Export (JSON) ---
    suspend fun exportDataToJson(): String = withContext(Dispatchers.IO) {
        val profile = dao.getUserProfileSync() ?: UserProfile()
        val timetables = dao.getAllTimetableItemsSync()
        val settings = dao.getAcademicSettingsSync() ?: AcademicNotificationSettings()

        val root = JSONObject().apply {
            put("version", 2)
            put("timestamp", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("name", profile.name)
                put("stream", profile.stream)
                put("groupName", profile.groupName)
                put("themeMode", profile.themeMode)
                put("reducedMotion", profile.reducedMotion)
                put("defaultSoundKey", profile.defaultSoundKey)
            })
            val tArray = JSONArray()
            timetables.forEach { item ->
                tArray.put(JSONObject().apply {
                    put("stream", item.stream)
                    put("groupName", item.groupName)
                    put("dayOfWeek", item.dayOfWeek)
                    put("startTime", item.startTime)
                    put("endTime", item.endTime)
                    put("type", item.type)
                    put("courseCode", item.courseCode)
                    put("courseName", item.courseName)
                    put("room", item.room)
                    put("lecturer", item.lecturer)
                    put("colorHex", item.colorHex)
                })
            }
            put("timetables", tArray)
            put("settings", JSONObject().apply {
                put("autoEnabled", settings.autoAcademicNotificationsEnabled)
                put("notifyPrevEvening", settings.notifyPreviousEvening)
                put("notifyDayMorning", settings.notifyDayMorning)
                put("notify1Hour", settings.notifyOneHourBefore)
                put("notify30Min", settings.notifyThirtyMinBefore)
                put("notifyAtStart", settings.notifyAtStartTime)
            })
        }
        root.toString(2)
    }
}
