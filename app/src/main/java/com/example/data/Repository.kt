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
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    companion object {
        private val officialSyncMutex = Mutex()
    }

    // --- Profile, Catalog & Announcements ---
    val userProfile: Flow<UserProfile?> = dao.getUserProfile()
    val allPrograms: Flow<List<ProgramEntity>> = dao.getAllActivePrograms()
    val allLectureCheckIns: Flow<List<LectureCheckInEntity>> = dao.getAllLectureCheckIns()
    val activeAnnouncements: Flow<List<AnnouncementEntity>> =
        dao.getActiveAnnouncements(System.currentTimeMillis())

    suspend fun getUserProfileSync(): UserProfile? = dao.getUserProfileSync()

    suspend fun saveUserProfile(profile: UserProfile) {
        dao.saveUserProfile(profile)
    }

    suspend fun ensureAndRefreshProgramsCatalog() = withContext(Dispatchers.IO) {
        val localBundled = UniversityTimetablesCatalog.getPrograms(context)
        val currentDb = dao.getAllActiveProgramsSync()
        if (currentDb.size < localBundled.size || currentDb.any { it.stream.equals("CE 2", ignoreCase = true) }) {
            dao.replacePrograms(localBundled)
        }
        val token = dao.getUserProfileSync()?.accessToken?.takeIf { it.isNotBlank() }
        val cloudPrograms = CloudSyncClient.fetchProgramsCatalog(token)
        if (!cloudPrograms.isNullOrEmpty()) {
            // Merge bundled multi-university catalog with active cloud rows so newly bundled
            // streams/universities remain selectable and retired legacy IDs (e.g. "CE 2") stay hidden.
            val activeCloudPrograms = cloudPrograms.filterNot { it.stream.equals("CE 2", ignoreCase = true) }
            val merged = (localBundled.associateBy { it.stream } + activeCloudPrograms.associateBy { it.stream })
                .values
                .toList()
            dao.replacePrograms(merged)
        }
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
    suspend fun signUpWithPhone(
        phoneNumber: String,
        password: String,
        fullName: String,
        termsAcceptedAtMillis: Long,
        university: String,
        campus: String,
        course: String,
        yearLevel: Int,
        stream: String,
        groupName: String
    ): AuthActionResult = withContext(Dispatchers.IO) {
        when (
            val res = CloudSyncClient.signUpWithPhone(
                phoneNumber = phoneNumber,
                password = password,
                fullName = fullName,
                termsAcceptedAtMillis = termsAcceptedAtMillis,
                university = university,
                campus = campus,
                course = course,
                yearLevel = yearLevel,
                stream = stream,
                groupName = groupName
            )
        ) {
            is CloudAuthResult.Success -> {
                val cloudProfile = res.profile
                val currentLocal = dao.getUserProfileSync() ?: UserProfile()
                if (currentLocal.authUserId.isNotBlank() && currentLocal.authUserId != cloudProfile.userId) {
                    dao.clearSyncedRoutines()
                }
                dao.saveUserProfile(
                    currentLocal.copy(
                        name = cloudProfile.fullName,
                        email = cloudProfile.email,
                        phoneNumber = cloudProfile.phoneNumber,
                        termsAcceptedAtMillis = cloudProfile.termsAcceptedAtMillis,
                        university = cloudProfile.university,
                        campus = cloudProfile.campus,
                        course = cloudProfile.course,
                        yearLevel = cloudProfile.yearLevel,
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
                syncAnnouncements()
                syncRoutines(tokenOverride = cloudProfile.accessToken)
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

    suspend fun signIn(identifier: String, password: String): AuthActionResult = withContext(Dispatchers.IO) {
        when (val res = CloudSyncClient.signIn(identifier, password)) {
            is CloudAuthResult.Success -> {
                val cloudProfile = res.profile
                val normalizedStream = UniversityTimetablesCatalog.normalizeLegacyStream(cloudProfile.stream)
                val normalizedGroup = UniversityTimetablesCatalog.normalizeLegacyGroup(normalizedStream, cloudProfile.groupName)
                val currentLocal = dao.getUserProfileSync() ?: UserProfile()
                if (currentLocal.authUserId.isNotBlank() && currentLocal.authUserId != cloudProfile.userId) {
                    dao.clearSyncedRoutines()
                }
                dao.saveUserProfile(
                    currentLocal.copy(
                        name = cloudProfile.fullName,
                        email = cloudProfile.email.ifBlank { currentLocal.email.takeIf { it.isNotBlank() && currentLocal.authUserId == cloudProfile.userId }.orEmpty() },
                        phoneNumber = cloudProfile.phoneNumber.ifBlank { currentLocal.phoneNumber },
                        termsAcceptedAtMillis = maxOf(cloudProfile.termsAcceptedAtMillis, currentLocal.termsAcceptedAtMillis),
                        university = cloudProfile.university,
                        campus = cloudProfile.campus,
                        course = cloudProfile.course,
                        yearLevel = cloudProfile.yearLevel,
                        stream = normalizedStream,
                        groupName = normalizedGroup,
                        authUserId = cloudProfile.userId,
                        accessToken = cloudProfile.accessToken,
                        refreshToken = cloudProfile.refreshToken,
                        role = cloudProfile.role,
                        isLoggedIn = true,
                        isOnboarded = true
                    )
                )
                ensureAndRefreshProgramsCatalog()
                provisionTimetableForUser(
                    stream = normalizedStream,
                    groupName = normalizedGroup,
                    accessToken = cloudProfile.accessToken,
                    notifyOnUpdate = false
                )
                syncAnnouncements()
                syncRoutines(tokenOverride = cloudProfile.accessToken)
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

    suspend fun switchProgramSelection(
        university: String,
        campus: String,
        course: String,
        yearLevel: Int,
        newStream: String,
        newGroup: String
    ): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getUserProfileSync() ?: return@withContext false
        if (current.accessToken.isNotBlank() && current.authUserId.isNotBlank()) {
            CloudSyncClient.upsertProfile(
                accessToken = current.accessToken,
                userId = current.authUserId,
                fullName = current.name,
                university = university,
                campus = campus,
                course = course,
                yearLevel = yearLevel,
                stream = newStream,
                groupName = newGroup
            )
        }
        dao.saveUserProfile(
            current.copy(
                university = university,
                campus = campus,
                course = course,
                yearLevel = yearLevel,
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
        syncAnnouncements()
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
     * (falling back cleanly to the bundled 84-programme catalog if offline or unseeded),
     * preserves preparation checklist state, and reschedules native Android alarms.
     */
    suspend fun provisionTimetableForUser(
        stream: String,
        groupName: String,
        accessToken: String?,
        notifyOnUpdate: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val resolvedStream = UniversityTimetablesCatalog.normalizeLegacyStream(stream)
        val resolvedGroup = UniversityTimetablesCatalog.normalizeLegacyGroup(resolvedStream, groupName)
        val cloudRows = CloudSyncClient.fetchTimetableForStreamAndGroup(resolvedStream, resolvedGroup, accessToken)
        val versionInfo = CloudSyncClient.fetchVersionInfo(resolvedStream, accessToken)

        val resolvedItems: List<TimetableItem> = if (!cloudRows.isNullOrEmpty()) {
            cloudRows.map { it.toTimetableItem() }
        } else {
            UniversityTimetablesCatalog.getTimetableFor(context, resolvedStream, resolvedGroup)
        }

        if (resolvedItems.isEmpty()) return@withContext false

        applyOfficialTimetableSync(resolvedItems)

        val currentProfile = dao.getUserProfileSync()
        if (currentProfile != null && versionInfo != null) {
            dao.saveUserProfile(
                currentProfile.copy(
                    stream = resolvedStream,
                    groupName = resolvedGroup,
                    lastSyncedVersion = versionInfo.version
                )
            )
        } else if (currentProfile != null && (currentProfile.stream != resolvedStream || currentProfile.groupName != resolvedGroup)) {
            dao.saveUserProfile(currentProfile.copy(stream = resolvedStream, groupName = resolvedGroup))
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

    suspend fun handleRemoteTimetableVersionBump(
        stream: String,
        newVersion: Int
    ): Boolean = withContext(Dispatchers.IO) {
        ensureAndRefreshProgramsCatalog()
        val profile = dao.getUserProfileSync() ?: return@withContext false
        if (!profile.stream.equals(stream, ignoreCase = true)) return@withContext false
        if (newVersion <= profile.lastSyncedVersion) return@withContext false
        provisionTimetableForUser(
            stream = profile.stream,
            groupName = profile.groupName,
            accessToken = profile.accessToken.takeIf { it.isNotBlank() },
            notifyOnUpdate = true
        )
    }

    /**
     * Refreshes the dynamic programmes catalog & checks remote timetable/app version metadata.
     */
    suspend fun checkForRemoteUpdates(notifyOnUpdate: Boolean = true): CloudVersionInfo? = withContext(Dispatchers.IO) {
        ensureAndRefreshProgramsCatalog()
        val profile = dao.getUserProfileSync() ?: return@withContext null
        if (!profile.isLoggedIn) {
            syncAnnouncements(notifyOnNewUnread = notifyOnUpdate)
            return@withContext null
        }

        val effectiveStream = UniversityTimetablesCatalog.normalizeLegacyStream(profile.stream)
        val effectiveGroup = UniversityTimetablesCatalog.normalizeLegacyGroup(effectiveStream, profile.groupName)
        val streamMigrated = effectiveStream != profile.stream || effectiveGroup != profile.groupName
        if (streamMigrated) {
            dao.saveUserProfile(profile.copy(stream = effectiveStream, groupName = effectiveGroup))
        }

        var token = profile.accessToken
        val versionInfo = CloudSyncClient.fetchVersionInfo(effectiveStream, token)
            ?: run {
                if (profile.refreshToken.isNotBlank()) {
                    val refreshed = CloudSyncClient.refreshSession(profile.refreshToken)
                    if (refreshed != null) {
                        token = refreshed.first
                        dao.saveUserProfile(
                            profile.copy(stream = effectiveStream, groupName = effectiveGroup, accessToken = refreshed.first, refreshToken = refreshed.second)
                        )
                        CloudSyncClient.fetchVersionInfo(effectiveStream, token)
                    } else null
                } else null
            } ?: run {
                if (streamMigrated) {
                    provisionTimetableForUser(
                        stream = effectiveStream,
                        groupName = effectiveGroup,
                        accessToken = token.takeIf { it.isNotBlank() },
                        notifyOnUpdate = false
                    )
                }
                syncAnnouncements(tokenOverride = token.takeIf { it.isNotBlank() }, notifyOnNewUnread = notifyOnUpdate)
                syncRoutines(tokenOverride = token.takeIf { it.isNotBlank() })
                return@withContext null
            }

        if (streamMigrated || versionInfo.version > profile.lastSyncedVersion) {
            provisionTimetableForUser(
                stream = effectiveStream,
                groupName = effectiveGroup,
                accessToken = token,
                notifyOnUpdate = notifyOnUpdate
            )
        }

        syncAnnouncements(tokenOverride = token, notifyOnNewUnread = notifyOnUpdate)
        syncRoutines(tokenOverride = token)
        versionInfo
    }

    suspend fun syncAnnouncements(
        tokenOverride: String? = null,
        notifyOnNewUnread: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.pruneExpiredAnnouncements(now)
        val profile = dao.getUserProfileSync() ?: return@withContext
        val token = tokenOverride ?: profile.accessToken.takeIf { it.isNotBlank() }
        val remote = CloudSyncClient.fetchActiveAnnouncements(
            university = profile.university,
            stream = profile.stream,
            accessToken = token
        ) ?: return@withContext

        val existingMap = dao.getActiveAnnouncementsSync(now).associateBy { it.id }
        val newlyArrived = mutableListOf<AnnouncementEntity>()
        val mapped = remote.map { row ->
            val wasSeen = existingMap.containsKey(row.id)
            val entity = row.toEntity(isRead = existingMap[row.id]?.isRead == true)
            if (!wasSeen) {
                newlyArrived.add(entity)
            }
            entity
        }
        val activeIds = remote.map { it.id }
        if (mapped.isNotEmpty()) {
            dao.upsertAnnouncements(mapped)
        }
        if (activeIds.isEmpty()) {
            dao.clearAllAnnouncements()
        } else {
            dao.deleteAnnouncementsNotIn(activeIds)
        }
        if (notifyOnNewUnread && newlyArrived.isNotEmpty()) {
            newlyArrived.take(3).forEach { ann ->
                val prefix = if (ann.priority.equals("URGENT", true)) "URGENT: " else ""
                NotificationHelper.showNotification(
                    context = context,
                    notificationId = 9000 + abs(ann.id.hashCode() % 900),
                    title = "$prefix${ann.title}",
                    message = ann.message.ifBlank { ann.title },
                    channelId = NotificationHelper.CHANNEL_ANNOUNCEMENTS,
                    subText = if (ann.targetStream == "ALL") "Campus News" else ann.targetStream
                )
            }
        }
    }

    suspend fun removeCachedAnnouncement(id: String) = withContext(Dispatchers.IO) {
        if (id.isNotBlank()) {
            dao.deleteAnnouncementById(id)
        }
    }

    suspend fun handleIncomingAnnouncement(
        announcement: AnnouncementEntity,
        notifySystemShade: Boolean
    ) = withContext(Dispatchers.IO) {
        val profile = dao.getUserProfileSync()
        val uniOk = announcement.targetUniversity.equals("ALL", true) ||
            profile == null ||
            announcement.targetUniversity.equals(profile.university, true)
        val streamOk = announcement.targetStream.equals("ALL", true) ||
            profile == null ||
            announcement.targetStream.equals(profile.stream, true)
        if (!uniOk || !streamOk) return@withContext

        val alreadyCached = dao.getActiveAnnouncementsSync(System.currentTimeMillis())
            .any { it.id == announcement.id }
        dao.upsertAnnouncement(announcement)

        if (notifySystemShade && !alreadyCached) {
            val prefix = if (announcement.priority.equals("URGENT", true)) "URGENT: " else ""
            NotificationHelper.showNotification(
                context = context,
                notificationId = 9000 + abs(announcement.id.hashCode() % 900),
                title = "$prefix${announcement.title}",
                message = announcement.message.ifBlank { announcement.title },
                channelId = NotificationHelper.CHANNEL_ANNOUNCEMENTS,
                subText = if (announcement.targetStream == "ALL") "Campus News" else announcement.targetStream
            )
        }
    }

    suspend fun markAnnouncementRead(id: String) = withContext(Dispatchers.IO) {
        if (id.isNotBlank()) {
            dao.markAnnouncementRead(id)
        }
    }

    suspend fun markAllAnnouncementsRead() = withContext(Dispatchers.IO) {
        dao.markAllAnnouncementsRead()
    }

    suspend fun submitLectureCheckIn(
        courseCode: String,
        courseName: String,
        sessionType: String,
        rating: String,
        note: String
    ) = withContext(Dispatchers.IO) {
        val profile = dao.getUserProfileSync()
        val stream = profile?.stream ?: "BEF 2A"
        dao.insertLectureCheckIn(
            LectureCheckInEntity(
                stream = stream,
                courseCode = courseCode,
                courseName = courseName,
                sessionType = sessionType,
                rating = rating,
                note = note.trim()
            )
        )
        if (profile != null && profile.accessToken.isNotBlank() && profile.authUserId.isNotBlank()) {
            CloudSyncClient.submitLectureCheckIn(
                accessToken = profile.accessToken,
                userId = profile.authUserId,
                stream = stream,
                courseCode = courseCode,
                courseName = courseName,
                sessionType = sessionType,
                rating = rating,
                note = note.trim()
            )
        }
    }

    private suspend fun applyOfficialTimetableSync(newOfficialItems: List<TimetableItem>) = officialSyncMutex.withLock {
        val dedupedItems = newOfficialItems.distinctBy {
            "${it.stream}|${it.groupName}|${it.dayOfWeek}|${it.startTime}|${it.endTime}|${it.courseCode}"
        }
        val existingAll = dao.getAllTimetableItemsSync()
        val existingPreps = dao.getAllPreparationItemsSync()
        val completedByCourseAndTitle = existingPreps
            .filter { it.isCompleted }
            .map { "${it.courseCode}::${it.title}" }
            .toSet()

        AlarmScheduler.cancelAllAcademicAlarms(context, existingAll)
        val insertedIds = dao.replaceOfficialSyncedTimetableItems(dedupedItems)

        val existingCoursesWithPreps = existingPreps.map { it.courseCode }.toMutableSet()
        val toInsertPreps = mutableListOf<PreparationItem>()

        insertedIds.forEachIndexed { index, id ->
            val item = dedupedItems.getOrNull(index) ?: return@forEachIndexed
            val prepCourseKey = item.courseCode.ifBlank { item.courseName }
            if (prepCourseKey !in existingCoursesWithPreps) {
                existingCoursesWithPreps.add(prepCourseKey)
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
        val keyCode = item.courseCode.ifBlank { item.courseName }
        val venueNote = if (item.room.equals("TBA", ignoreCase = true) || item.room.isBlank()) {
            "Check department notice / app sync for assigned room"
        } else {
            "Confirm venue: ${item.room}"
        }
        return when {
            item.courseName.contains("Econometrics", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Review regression formulas & statistical tests", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Bring scientific calculator & statistical tables", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Complete problem set practice exercises", category = "Exercise"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.courseName.contains("Corporate Finance", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Review capital budgeting & cash flow models", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Bring financial calculator & formula sheet", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Read assigned case study", category = "Reading")
            )
            item.courseName.contains("Calculus", ignoreCase = true) ||
                item.courseName.contains("Linear Algebra", ignoreCase = true) ||
                item.courseName.contains("Mathematics", ignoreCase = true) ||
                item.courseName.contains("Statistics", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Bring scientific calculator & formula notes", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Solve practice exercises from previous class", category = "Exercise"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.type.contains("Workshop", ignoreCase = true) ||
                item.type.contains("Practical", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Wear required safety gear & bring lab manual", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Review practical worksheet & procedure notes", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.courseName.contains("Computer", ignoreCase = true) ||
                item.courseName.contains("Programming", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Charge laptop & verify required software", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Review lab manual & previous code exercises", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.courseName.contains("Survey", ignoreCase = true) ||
                item.courseName.contains("Construction", ignoreCase = true) ||
                item.courseName.contains("Strength", ignoreCase = true) ||
                item.courseName.contains("Material", ignoreCase = true) ||
                item.courseName.contains("Measurement", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Review engineering drawings & calculation sheets", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Pack scientific calculator, scale ruler & notebook", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.courseName.contains("Microbiology", ignoreCase = true) ||
                item.courseName.contains("Parasitology", ignoreCase = true) ||
                item.courseName.contains("Epidemiology", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = if (item.type.contains("Practical", true)) "Bring lab coat, practical manual & gloves" else "Review lecture slides, flashcards & clinical notes", category = if (item.type.contains("Practical", true)) "Equipment" else "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Revise pathogen/vector classification & key terms", category = "Reading"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.type.contains("Symposium", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Prepare notebook for faculty presentations & Q&A", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
            )
            item.type.contains("Self Study", ignoreCase = true) -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Pick 1-2 priority topics from today's lectures to revise", category = "Reading"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Pack textbooks, past papers & summary notes", category = "Equipment")
            )
            else -> listOf(
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Review previous session notes", category = "Notes"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = "Pack notebook, pens & course syllabus", category = "Equipment"),
                PreparationItem(timetableId = 0, courseCode = keyCode, title = venueNote, category = "Equipment")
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

    // --- Daily Routine (User-Owned & Cloud-Synced) ---
    val allRoutineItems: Flow<List<RoutineItem>> = dao.getAllRoutineItems()

    suspend fun insertRoutineItem(item: RoutineItem): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prepared = item.copy(
            syncId = item.syncId.ifBlank { java.util.UUID.randomUUID().toString() },
            isDeleted = false,
            pendingSync = true,
            updatedAtMillis = now
        )
        val id = dao.insertRoutineItem(prepared)
        AlarmScheduler.rescheduleAll(context)
        pushRoutineIfLoggedIn(prepared.copy(id = id))
        id
    }

    suspend fun updateRoutineItem(item: RoutineItem) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = item.copy(
            syncId = item.syncId.ifBlank { java.util.UUID.randomUUID().toString() },
            pendingSync = true,
            updatedAtMillis = now
        )
        dao.updateRoutineItem(updated)
        AlarmScheduler.rescheduleAll(context)
        pushRoutineIfLoggedIn(updated)
    }

    suspend fun toggleRoutine(item: RoutineItem) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val nextCompleted = !item.isCompleted
        dao.setRoutineCompleted(item.id, nextCompleted, now)
        pushRoutineIfLoggedIn(
            item.copy(
                isCompleted = nextCompleted,
                pendingSync = true,
                updatedAtMillis = now
            )
        )
    }

    suspend fun resetAllRoutines() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.resetAllRoutineCompletion(now)
        syncRoutines()
    }

    suspend fun deleteRoutineItem(item: RoutineItem) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val profile = dao.getUserProfileSync()
        if (profile != null && profile.isLoggedIn && profile.authUserId.isNotBlank()) {
            dao.softDeleteRoutineById(item.id, now)
            AlarmScheduler.rescheduleAll(context)
            pushRoutineIfLoggedIn(
                item.copy(
                    isDeleted = true,
                    pendingSync = true,
                    updatedAtMillis = now
                )
            )
        } else {
            dao.hardDeleteRoutineById(item.id)
            AlarmScheduler.rescheduleAll(context)
        }
    }

    private suspend fun pushRoutineIfLoggedIn(item: RoutineItem) {
        val profile = dao.getUserProfileSync() ?: return
        if (!profile.isLoggedIn || profile.authUserId.isBlank() || profile.accessToken.isBlank()) return
        var token = profile.accessToken
        var ok = CloudSyncClient.upsertUserRoutine(token, profile.authUserId, item)
        if (!ok && profile.refreshToken.isNotBlank()) {
            val refreshed = CloudSyncClient.refreshSession(profile.refreshToken)
            if (refreshed != null) {
                token = refreshed.first
                dao.saveUserProfile(
                    profile.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
                )
                ok = CloudSyncClient.upsertUserRoutine(token, profile.authUserId, item)
            }
        }
        if (ok) {
            if (item.isDeleted) {
                dao.hardDeleteRoutineById(item.id)
            } else {
                dao.updateRoutineItem(item.copy(pendingSync = false))
            }
        }
    }

    suspend fun syncRoutines(tokenOverride: String? = null) = withContext(Dispatchers.IO) {
        val profile = dao.getUserProfileSync() ?: return@withContext
        if (!profile.isLoggedIn || profile.authUserId.isBlank()) return@withContext
        var token = tokenOverride ?: profile.accessToken
        if (token.isBlank()) return@withContext

        // 1. Push any local offline creations, toggles, or deletions
        val allLocal = dao.getAllRoutineItemsIncludingDeletedSync()
        for (local in allLocal.filter { it.pendingSync }) {
            var pushed = CloudSyncClient.upsertUserRoutine(token, profile.authUserId, local)
            if (!pushed && profile.refreshToken.isNotBlank()) {
                val refreshed = CloudSyncClient.refreshSession(profile.refreshToken)
                if (refreshed != null) {
                    token = refreshed.first
                    dao.saveUserProfile(
                        profile.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
                    )
                    pushed = CloudSyncClient.upsertUserRoutine(token, profile.authUserId, local)
                }
            }
            if (pushed) {
                if (local.isDeleted) {
                    dao.hardDeleteRoutineById(local.id)
                } else {
                    dao.updateRoutineItem(local.copy(pendingSync = false))
                }
            }
        }

        // 2. Pull remote routines and reconcile cleanly
        val remoteRows = CloudSyncClient.fetchUserRoutines(token, profile.authUserId) ?: return@withContext
        var changed = false
        for (row in remoteRows) {
            val local = dao.getRoutineBySyncId(row.id)
            if (row.isDeleted) {
                if (local != null && (!local.pendingSync || row.updatedAtMillis >= local.updatedAtMillis)) {
                    dao.hardDeleteRoutineById(local.id)
                    changed = true
                }
            } else if (local == null) {
                dao.insertRoutineItem(row.toRoutineItem())
                changed = true
            } else if (!local.pendingSync || row.updatedAtMillis > local.updatedAtMillis) {
                dao.updateRoutineItem(row.toRoutineItem(existingLocalId = local.id))
                changed = true
            }
        }

        if (changed) {
            AlarmScheduler.rescheduleAll(context)
        }
    }

    // --- Reminders & Tasks ---
    val allReminders: Flow<List<ReminderItem>> = dao.getAllReminders()

    suspend fun insertReminder(item: ReminderItem): Long {
        val id = dao.insertReminder(item)
        val created = item.copy(id = id)
        AlarmScheduler.scheduleReminderAlarm(context, created)
        return id
    }

    suspend fun updateReminder(item: ReminderItem) {
        dao.updateReminder(item)
        AlarmScheduler.rescheduleAll(context)
    }

    suspend fun toggleReminder(item: ReminderItem) {
        dao.setReminderCompleted(item.id, !item.isCompleted)
        AlarmScheduler.rescheduleAll(context)
    }

    suspend fun deleteReminder(item: ReminderItem) {
        dao.deleteReminder(item)
        AlarmScheduler.rescheduleAll(context)
    }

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
            put("version", 3)
            put("timestamp", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("name", profile.name)
                put("university", profile.university)
                put("campus", profile.campus)
                put("course", profile.course)
                put("yearLevel", profile.yearLevel)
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
                put("notifyAfterLectureEnd", settings.notifyAfterLectureEnd)
            })
        }
        root.toString(2)
    }
}
