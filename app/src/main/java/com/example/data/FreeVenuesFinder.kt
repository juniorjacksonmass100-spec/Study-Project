package com.example.data

import android.content.Context
import com.example.data.model.ProgramEntity
import com.example.data.model.TimetableItem
import java.util.Calendar
import java.util.Locale

data class FreeVenueInfo(
    val roomName: String,
    val freeUntil: String?,
    val nextSessionSummary: String?
)

data class OccupiedVenueInfo(
    val roomName: String,
    val busyUntil: String,
    val courseLabel: String,
    val stream: String
)

data class FreeVenuesResult(
    val university: String,
    val dayOfWeek: Int,
    val slotStartHHmm: String,
    val slotEndHHmm: String,
    val totalKnownRooms: Int,
    val freeVenues: List<FreeVenueInfo>,
    val occupiedVenues: List<OccupiedVenueInfo>
)

/**
 * Pure schedule-based campus empty-room finder.
 * Inspects real campus sessions across all streams at the student's university
 * (combining bundled catalog data with live synced Room rows for the active stream).
 * Never injects fabricated/placeholder rooms.
 */
object FreeVenuesFinder {

    private val IGNORED_ROOM_TOKENS = setOf(
        "", "TBA", "TO BE ANNOUNCED", "ONLINE", "VIRTUAL", "REMOTE", "NONE", "N/A", "-", "--", "OFF-CAMPUS"
    )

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

    fun normalizeRooms(rawRoom: String): List<String> {
        val cleaned = rawRoom.trim()
        if (cleaned.isBlank()) return emptyList()
        return cleaned
            .split("/", ",", ";", "&")
            .map { it.trim() }
            .filter { token ->
                token.isNotBlank() && token.uppercase(Locale.US) !in IGNORED_ROOM_TOKENS
            }
            .distinctBy { it.uppercase(Locale.US) }
    }

    fun defaultTimeWindow(calendar: Calendar = Calendar.getInstance()): Pair<String, String> {
        val hour = calendar.get(Calendar.HOUR_OF_DAY).coerceIn(7, 20)
        val start = String.format(Locale.US, "%02d:00", hour)
        val end = String.format(Locale.US, "%02d:00", (hour + 2).coerceAtMost(22))
        return start to end
    }

    fun findFreeVenues(
        context: Context,
        programs: List<ProgramEntity>,
        localTimetables: List<TimetableItem>,
        university: String,
        dayOfWeek: Int,
        slotStartHHmm: String,
        slotEndHHmm: String
    ): FreeVenuesResult {
        val catalogPrograms = runCatching { UniversityTimetablesCatalog.getPrograms(context) }.getOrDefault(emptyList())
        val catalogEntries = runCatching { UniversityTimetablesCatalog.getAllEntries(context) }.getOrDefault(emptyList())
        return computeFreeVenues(
            programs = (catalogPrograms + programs).distinctBy { it.stream },
            catalogEntries = catalogEntries,
            localTimetables = localTimetables,
            university = university,
            dayOfWeek = dayOfWeek,
            slotStartHHmm = slotStartHHmm,
            slotEndHHmm = slotEndHHmm
        )
    }

    internal fun computeFreeVenues(
        programs: List<ProgramEntity>,
        catalogEntries: List<CatalogTimetableEntry>,
        localTimetables: List<TimetableItem>,
        university: String,
        dayOfWeek: Int,
        slotStartHHmm: String,
        slotEndHHmm: String
    ): FreeVenuesResult {
        val slotStart = parseMinutes(slotStartHHmm) ?: (8 * 60)
        val slotEnd = (parseMinutes(slotEndHHmm) ?: (slotStart + 120)).coerceAtLeast(slotStart + 30)

        val uniNormalized = UniversityTimetablesCatalog.getUniversityAbbreviation(university)
        val uniStreams = programs
            .filter {
                UniversityTimetablesCatalog.getUniversityAbbreviation(it.university)
                    .equals(uniNormalized, ignoreCase = true)
            }
            .map { it.stream.trim() }
            .toSet()

        val localStreams = localTimetables
            .filter { it.isEnabled && (uniStreams.isEmpty() || it.stream in uniStreams) }
            .map { it.stream.trim() }
            .toSet()

        val combinedSessions = buildList {
            catalogEntries.forEach { entry ->
                val belongsToUni = entry.stream in uniStreams ||
                    (uniStreams.isEmpty() && localStreams.isEmpty())
                if (belongsToUni && entry.stream !in localStreams) {
                    add(entry.toTimetableItem())
                }
            }
            localTimetables.forEach { item ->
                if (item.isEnabled && (uniStreams.isEmpty() || item.stream in uniStreams)) {
                    add(item)
                }
            }
        }

        // Canonical display name by uppercase key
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

        val freeList = mutableListOf<FreeVenueInfo>()
        val occupiedList = mutableListOf<OccupiedVenueInfo>()

        for ((key, displayName) in roomDisplayNames) {
            val daySessions = sessionsByRoom[key].orEmpty()
                .sortedBy { parseMinutes(it.startTime) ?: 0 }

            val overlapping = daySessions.firstOrNull { session ->
                val s = parseMinutes(session.startTime) ?: return@firstOrNull false
                val e = parseMinutes(session.endTime) ?: return@firstOrNull false
                s < slotEnd && e > slotStart
            }

            if (overlapping != null) {
                val label = overlapping.courseCode.ifBlank { overlapping.courseName }
                occupiedList.add(
                    OccupiedVenueInfo(
                        roomName = displayName,
                        busyUntil = overlapping.endTime,
                        courseLabel = label,
                        stream = overlapping.stream
                    )
                )
            } else {
                val nextLater = daySessions.firstOrNull { session ->
                    val s = parseMinutes(session.startTime) ?: return@firstOrNull false
                    s >= slotEnd
                }
                freeList.add(
                    FreeVenueInfo(
                        roomName = displayName,
                        freeUntil = nextLater?.startTime,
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
            totalKnownRooms = roomDisplayNames.size,
            freeVenues = freeList.sortedWith(
                compareByDescending<FreeVenueInfo> { it.freeUntil == null }
                    .thenBy { it.roomName }
            ),
            occupiedVenues = occupiedList.sortedBy { it.roomName }
        )
    }
}
