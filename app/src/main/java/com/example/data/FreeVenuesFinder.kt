package com.example.data

import android.content.Context
import com.example.data.model.ProgramEntity
import com.example.data.model.TimetableItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

enum class VenueCategory {
    ALL,
    ROOM,
    HALL,
    THEATRE,
    LAB
}

data class FreeVenueInfo(
    val roomName: String,
    val category: VenueCategory,
    val freeUntil: String?,
    val freeForMinutes: Int?,
    val nextSessionSummary: String?
) {
    val isTightWindow: Boolean
        get() = freeForMinutes != null && freeForMinutes < 30
}

data class OccupiedVenueInfo(
    val roomName: String,
    val category: VenueCategory,
    val busyUntil: String,
    val courseLabel: String,
    val stream: String
)

data class FreeVenuesResult(
    val university: String,
    val dayOfWeek: Int,
    val slotStartHHmm: String,
    val slotEndHHmm: String,
    val isLiveNow: Boolean,
    val nowHHmm: String,
    val isCloudBacked: Boolean,
    val totalKnownRooms: Int,
    val freeVenues: List<FreeVenueInfo>,
    val occupiedVenues: List<OccupiedVenueInfo>,
    val hasTestScheduleApplied: Boolean = false
)

/**
 * IFM-focused schedule-based empty-venue finder.
 * Combines live cached Supabase IFM timetables across all IFM streams (with bundled catalog
 * fallback) + the student's active local schedule, normalizes IFM room quirks (`F/H`, trailing
 * `*`, `TH A`/`TH_A`, `IFM MK2`/`IFM_MK2`, `"Not stated"`), and supports exact-minute "Now" checks.
 */
object FreeVenuesFinder {

    private const val CACHE_FILE_NAME = "ifm_campus_venues_cache.json"
    private const val DEFAULT_CACHE_MAX_AGE_MS = 15 * 60_000L

    private val IGNORED_ROOM_TOKENS = setOf(
        "", "TBA", "TO BE ANNOUNCED", "ONLINE", "VIRTUAL", "REMOTE",
        "NONE", "N/A", "-", "--", "OFF-CAMPUS", "NOT STATED", "UNASSIGNED"
    )

    private val REGEX_TRAILING_CAPACITY = Regex("\\s*\\([^)]*\\)\\s*$")
    private val REGEX_MULTI_SPACE = Regex("\\s+")
    private val REGEX_THEATRE = Regex("^TH[\\s_-]+([A-Z])$")
    private val REGEX_MK = Regex("^(?:IFM[\\s_-]+)?MK[\\s_-]*(\\d+)$")
    private val REGEX_LAB = Regex("^LAB[\\s_-]*(\\d+)$")
    private val REGEX_ROOM_NUM = Regex("^ROOM\\s+(\\d{2,4}[A-Z]?)$")

    fun isSupportedForUniversity(university: String?): Boolean {
        val raw = university?.trim().orEmpty()
        if (raw.isEmpty()) return false
        return UniversityTimetablesCatalog.getUniversityAbbreviation(raw)
            .equals("IFM", ignoreCase = true)
    }

    fun parseMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatMinutes(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }

    fun formatDuration(minutes: Int, isSw: Boolean): String {
        val m = minutes.coerceAtLeast(0)
        val hrs = m / 60
        val rem = m % 60
        return if (isSw) {
            when {
                hrs > 0 && rem > 0 -> "saa $hrs dk $rem"
                hrs > 0 -> "saa $hrs"
                else -> "dk $rem"
            }
        } else {
            when {
                hrs > 0 && rem > 0 -> "${hrs}h ${rem}m"
                hrs > 0 -> "${hrs}h"
                else -> "${rem}m"
            }
        }
    }

    fun classifyVenue(canonicalName: String): VenueCategory {
        val upper = canonicalName.trim().uppercase(Locale.US)
        return when {
            upper == "F/H" || upper.startsWith("TH_") -> VenueCategory.THEATRE
            upper.startsWith("IFM_MK") -> VenueCategory.HALL
            upper.startsWith("LAB_") -> VenueCategory.LAB
            else -> VenueCategory.ROOM
        }
    }

    private fun canonicalizeSingleRoom(rawToken: String): String {
        var cleaned = rawToken
            .replace("*", "")
            .replace(REGEX_TRAILING_CAPACITY, "")
            .replace(REGEX_MULTI_SPACE, " ")
            .trim()
        if (cleaned.isBlank()) return ""

        val upper = cleaned.uppercase(Locale.US)
        if (upper in IGNORED_ROOM_TOKENS) return ""
        if (upper == "F/H" || upper == "FH" || upper == "F / H" || upper == "FUNCTION HALL") {
            return "F/H"
        }
        REGEX_THEATRE.matchEntire(upper)?.let { m ->
            return "TH_${m.groupValues[1]}"
        }
        REGEX_MK.matchEntire(upper)?.let { m ->
            return "IFM_MK${m.groupValues[1]}"
        }
        REGEX_LAB.matchEntire(upper)?.let { m ->
            return "LAB_${m.groupValues[1]}"
        }
        REGEX_ROOM_NUM.matchEntire(upper)?.let { m ->
            return m.groupValues[1]
        }
        return cleaned
    }

    fun normalizeRooms(rawRoom: String): List<String> {
        val cleaned = rawRoom.trim()
        if (cleaned.isBlank()) return emptyList()

        // Protect IFM Function Hall ("F/H" or "F / H") before splitting multi-room lists on '/'
        val shielded = cleaned.replace(Regex("(?i)\\bF\\s*/\\s*H\\b"), "__IFM_FH__")
        return shielded
            .split("/", ",", ";", "&")
            .map { part ->
                val restored = part.replace("__IFM_FH__", "F/H")
                canonicalizeSingleRoom(restored)
            }
            .filter { it.isNotBlank() && it.uppercase(Locale.US) !in IGNORED_ROOM_TOKENS }
            .distinctBy { it.uppercase(Locale.US) }
    }

    fun currentMinutesOfDay(calendar: Calendar = Calendar.getInstance()): Int {
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }

    fun currentHHmm(calendar: Calendar = Calendar.getInstance()): String {
        return formatMinutes(currentMinutesOfDay(calendar))
    }

    fun defaultTimeWindow(calendar: Calendar = Calendar.getInstance()): Pair<String, String> {
        val hour = calendar.get(Calendar.HOUR_OF_DAY).coerceIn(7, 20)
        val start = String.format(Locale.US, "%02d:00", hour)
        val end = String.format(Locale.US, "%02d:00", (hour + 2).coerceAtMost(22))
        return start to end
    }

    fun loadCachedIfmTimetables(context: Context): Pair<Long, List<TimetableItem>> {
        val file = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
        if (!file.exists()) return 0L to emptyList()
        return runCatching {
            val root = JSONObject(file.readText())
            val syncedAt = root.optLong("syncedAtMillis", 0L)
            val arr = root.optJSONArray("items") ?: JSONArray()
            val list = ArrayList<TimetableItem>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    TimetableItem(
                        stream = o.optString("s", ""),
                        groupName = o.optString("g", "ALL"),
                        dayOfWeek = o.optInt("d", 1),
                        startTime = o.optString("st", ""),
                        endTime = o.optString("et", ""),
                        type = o.optString("tp", "Lecture"),
                        courseCode = o.optString("cc", ""),
                        courseName = o.optString("cn", ""),
                        room = o.optString("rm", ""),
                        lecturer = o.optString("lk", ""),
                        colorHex = "#6C5CE7",
                        isEnabled = true,
                        isOfficialSynced = true
                    )
                )
            }
            syncedAt to list
        }.getOrDefault(0L to emptyList())
    }

    fun saveCachedIfmTimetables(context: Context, items: List<TimetableItem>, syncedAtMillis: Long = System.currentTimeMillis()) {
        runCatching {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(JSONObject().apply {
                    put("s", item.stream)
                    put("g", item.groupName)
                    put("d", item.dayOfWeek)
                    put("st", item.startTime)
                    put("et", item.endTime)
                    put("tp", item.type)
                    put("cc", item.courseCode)
                    put("cn", item.courseName)
                    put("rm", item.room)
                    put("lk", item.lecturer)
                })
            }
            val root = JSONObject().apply {
                put("syncedAtMillis", syncedAtMillis)
                put("items", arr)
            }
            File(context.applicationContext.filesDir, CACHE_FILE_NAME).writeText(root.toString())
        }
    }

    fun clearCachedIfmTimetables(context: Context) {
        runCatching {
            val file = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    fun isCacheStale(syncedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return syncedAtMillis <= 0L || (nowMillis - syncedAtMillis) > DEFAULT_CACHE_MAX_AGE_MS
    }

    fun findFreeVenues(
        context: Context,
        programs: List<ProgramEntity>,
        localTimetables: List<TimetableItem>,
        cloudIfmTimetables: List<TimetableItem> = emptyList(),
        university: String,
        dayOfWeek: Int,
        slotStartHHmm: String,
        slotEndHHmm: String,
        isLiveNow: Boolean = false,
        nowMinutesOverride: Int? = null,
        targetDateKeyOverride: String? = null
    ): FreeVenuesResult {
        if (!isSupportedForUniversity(university)) {
            return FreeVenuesResult(
                university = UniversityTimetablesCatalog.getUniversityAbbreviation(university),
                dayOfWeek = dayOfWeek,
                slotStartHHmm = slotStartHHmm,
                slotEndHHmm = slotEndHHmm,
                isLiveNow = isLiveNow,
                nowHHmm = formatMinutes(nowMinutesOverride ?: currentMinutesOfDay()),
                isCloudBacked = false,
                totalKnownRooms = 0,
                freeVenues = emptyList(),
                occupiedVenues = emptyList(),
                hasTestScheduleApplied = false
            )
        }
        val catalogPrograms = runCatching { UniversityTimetablesCatalog.getPrograms(context) }.getOrDefault(emptyList())
        val catalogEntries = runCatching { UniversityTimetablesCatalog.getAllEntries(context) }.getOrDefault(emptyList())
        val effectiveCloud = cloudIfmTimetables.ifEmpty { loadCachedIfmTimetables(context).second }
        val targetDateKey = targetDateKeyOverride
            ?: IfmTestTimetableCatalog.isoDateForUpcomingDayOfWeek(dayOfWeek)
        val testOccupancies = runCatching {
            IfmTestTimetableCatalog.getCampusTestSessionsForDate(context, targetDateKey)
        }.getOrDefault(emptyList())
        return computeFreeVenues(
            programs = (catalogPrograms + programs).distinctBy { it.stream },
            catalogEntries = catalogEntries,
            cloudIfmTimetables = effectiveCloud,
            localTimetables = localTimetables,
            university = university,
            dayOfWeek = dayOfWeek,
            slotStartHHmm = slotStartHHmm,
            slotEndHHmm = slotEndHHmm,
            isLiveNow = isLiveNow,
            nowMinutesOverride = nowMinutesOverride,
            testOccupancies = testOccupancies
        )
    }

    internal fun computeFreeVenues(
        programs: List<ProgramEntity>,
        catalogEntries: List<CatalogTimetableEntry>,
        localTimetables: List<TimetableItem>,
        university: String,
        dayOfWeek: Int,
        slotStartHHmm: String,
        slotEndHHmm: String,
        cloudIfmTimetables: List<TimetableItem> = emptyList(),
        isLiveNow: Boolean = false,
        nowMinutesOverride: Int? = null,
        testOccupancies: List<IfmTestTimetableCatalog.TestRoomOccupancy> = emptyList()
    ): FreeVenuesResult {
        val uniNormalized = UniversityTimetablesCatalog.getUniversityAbbreviation(university)
        val nowMins = (nowMinutesOverride ?: currentMinutesOfDay()).coerceIn(0, 23 * 60 + 59)

        if (!isSupportedForUniversity(uniNormalized)) {
            return FreeVenuesResult(
                university = uniNormalized,
                dayOfWeek = dayOfWeek,
                slotStartHHmm = slotStartHHmm,
                slotEndHHmm = slotEndHHmm,
                isLiveNow = isLiveNow,
                nowHHmm = formatMinutes(nowMins),
                isCloudBacked = false,
                totalKnownRooms = 0,
                freeVenues = emptyList(),
                occupiedVenues = emptyList(),
                hasTestScheduleApplied = false
            )
        }

        val slotStart = parseMinutes(slotStartHHmm) ?: (8 * 60)
        val slotEnd = (parseMinutes(slotEndHHmm) ?: (slotStart + 120)).coerceAtLeast(slotStart + 30)

        val ifmStreams = programs
            .filter {
                UniversityTimetablesCatalog.getUniversityAbbreviation(it.university)
                    .equals("IFM", ignoreCase = true)
            }
            .map { it.stream.trim() }
            .toSet()

        val localStreams = localTimetables
            .filter { it.isEnabled && (ifmStreams.isEmpty() || it.stream in ifmStreams) }
            .map { it.stream.trim() }
            .toSet()

        val cloudStreams = cloudIfmTimetables
            .filter { it.isEnabled && (ifmStreams.isEmpty() || it.stream in ifmStreams) }
            .map { it.stream.trim() }
            .toSet()

        val combinedSessions = buildList {
            catalogEntries.forEach { entry ->
                val belongsToIfm = entry.stream in ifmStreams ||
                    (ifmStreams.isEmpty() && localStreams.isEmpty() && cloudStreams.isEmpty())
                if (belongsToIfm && entry.stream !in localStreams && entry.stream !in cloudStreams) {
                    add(entry.toTimetableItem())
                }
            }
            cloudIfmTimetables.forEach { item ->
                if (item.isEnabled && (ifmStreams.isEmpty() || item.stream in ifmStreams) && item.stream !in localStreams) {
                    add(item)
                }
            }
            localTimetables.forEach { item ->
                if (item.isEnabled && (ifmStreams.isEmpty() || item.stream in ifmStreams)) {
                    add(item)
                }
            }
        }

        val roomDisplayNames = LinkedHashMap<String, String>()
        val sessionsByRoom = LinkedHashMap<String, MutableList<TimetableItem>>()

        for (session in combinedSessions) {
            val rooms = normalizeRooms(session.room)
            for (room in rooms) {
                val key = room.uppercase(Locale.US)
                roomDisplayNames.putIfAbsent(key, room)
                if (session.dayOfWeek == dayOfWeek) {
                    sessionsByRoom.getOrPut(key) { mutableListOf() }.add(session)
                }
            }
        }

        for (occ in testOccupancies) {
            val key = occ.roomName.uppercase(Locale.US)
            roomDisplayNames.putIfAbsent(key, occ.roomName)
            sessionsByRoom.getOrPut(key) { mutableListOf() }.add(
                TimetableItem(
                    stream = occ.stream,
                    groupName = "ALL",
                    dayOfWeek = dayOfWeek,
                    startTime = occ.startTime,
                    endTime = occ.endTime,
                    type = "Test",
                    courseCode = occ.courseLabel,
                    courseName = occ.courseLabel,
                    room = occ.roomName,
                    lecturer = "",
                    colorHex = "#E17055",
                    isEnabled = true,
                    isOfficialSynced = true
                )
            )
        }

        val freeList = mutableListOf<FreeVenueInfo>()
        val occupiedList = mutableListOf<OccupiedVenueInfo>()

        for ((key, displayName) in roomDisplayNames) {
            val category = classifyVenue(displayName)
            val daySessions = sessionsByRoom[key].orEmpty()
                .sortedBy { parseMinutes(it.startTime) ?: 0 }

            val overlapping = if (isLiveNow) {
                daySessions.firstOrNull { session ->
                    val s = parseMinutes(session.startTime) ?: return@firstOrNull false
                    val e = parseMinutes(session.endTime) ?: return@firstOrNull false
                    s <= nowMins && e > nowMins
                }
            } else {
                daySessions.firstOrNull { session ->
                    val s = parseMinutes(session.startTime) ?: return@firstOrNull false
                    val e = parseMinutes(session.endTime) ?: return@firstOrNull false
                    s < slotEnd && e > slotStart
                }
            }

            if (overlapping != null) {
                val label = overlapping.courseCode.ifBlank { overlapping.courseName }
                occupiedList.add(
                    OccupiedVenueInfo(
                        roomName = displayName,
                        category = category,
                        busyUntil = overlapping.endTime,
                        courseLabel = label,
                        stream = overlapping.stream
                    )
                )
            } else {
                val referenceMin = if (isLiveNow) nowMins else slotEnd
                val nextLater = daySessions.firstOrNull { session ->
                    val s = parseMinutes(session.startTime) ?: return@firstOrNull false
                    if (isLiveNow) s > nowMins else s >= slotEnd
                }
                val nextStartMin = nextLater?.let { parseMinutes(it.startTime) }
                val freeMinutes = nextStartMin?.let { (it - referenceMin).coerceAtLeast(0) }
                freeList.add(
                    FreeVenueInfo(
                        roomName = displayName,
                        category = category,
                        freeUntil = nextLater?.startTime,
                        freeForMinutes = freeMinutes,
                        nextSessionSummary = nextLater?.let {
                            "${it.courseCode.ifBlank { it.courseName }} (${it.stream})"
                        }
                    )
                )
            }
        }

        return FreeVenuesResult(
            university = uniNormalized,
            dayOfWeek = dayOfWeek,
            slotStartHHmm = formatMinutes(slotStart),
            slotEndHHmm = formatMinutes(slotEnd),
            isLiveNow = isLiveNow,
            nowHHmm = formatMinutes(nowMins),
            isCloudBacked = cloudStreams.isNotEmpty(),
            totalKnownRooms = roomDisplayNames.size,
            freeVenues = freeList.sortedWith(
                compareBy<FreeVenueInfo> { it.isTightWindow }
                    .thenByDescending { it.freeUntil == null }
                    .thenByDescending { it.freeForMinutes ?: Int.MAX_VALUE }
                    .thenBy { it.roomName }
            ),
            occupiedVenues = occupiedList.sortedBy { it.roomName },
            hasTestScheduleApplied = testOccupancies.isNotEmpty()
        )
    }
}
