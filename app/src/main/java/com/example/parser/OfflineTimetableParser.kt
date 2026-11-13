package com.example.parser

import com.example.data.model.TimetableItem
import java.util.regex.Pattern

data class ParsedTimetableEntry(
    val dayOfWeek: Int,
    val dayName: String,
    val startTime: String,
    val endTime: String,
    val type: String,
    val courseCode: String,
    val courseName: String,
    val room: String,
    val lecturer: String,
    val colorHex: String = "#6C5CE7",
    val hasWarnings: Boolean = false,
    val warningMessage: String = ""
)

object OfflineTimetableParser {

    /**
     * Parse raw text extracted locally from timetable documents, PDFs, or scanned images.
     */
    fun parseText(rawText: String): List<ParsedTimetableEntry> {
        val results = mutableListOf<ParsedTimetableEntry>()
        val lines = rawText.lines()

        var currentDay = 1
        var currentDayName = "Monday"

        val dayPattern = Pattern.compile("(?i)^(Mon(?:day)?|Tue(?:sday)?|Wed(?:nesday)?|Thu(?:rsday)?|Fri(?:day)?|Sat(?:urday)?|Sun(?:day)?)")
        val timePattern = Pattern.compile("(\\d{1,2}:\\d{2})\\s*[-–to]+\\s*(\\d{1,2}:\\d{2})")

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            // Check if line specifies a new day
            val dayMatcher = dayPattern.matcher(trimmed)
            var lineWithoutDay = trimmed
            if (dayMatcher.find()) {
                val matchedDay = dayMatcher.group(1).lowercase()
                currentDay = when {
                    matchedDay.startsWith("mon") -> 1
                    matchedDay.startsWith("tue") -> 2
                    matchedDay.startsWith("wed") -> 3
                    matchedDay.startsWith("thu") -> 4
                    matchedDay.startsWith("fri") -> 5
                    matchedDay.startsWith("sat") -> 6
                    matchedDay.startsWith("sun") -> 7
                    else -> currentDay
                }
                currentDayName = when (currentDay) {
                    1 -> "Monday"
                    2 -> "Tuesday"
                    3 -> "Wednesday"
                    4 -> "Thursday"
                    5 -> "Friday"
                    6 -> "Saturday"
                    else -> "Sunday"
                }
                lineWithoutDay = trimmed.substring(dayMatcher.end()).trim()
            }

            // Look for time range
            val timeMatcher = timePattern.matcher(lineWithoutDay)
            if (timeMatcher.find()) {
                val startTime = timeMatcher.group(1)
                val endTime = timeMatcher.group(2)
                val rest = lineWithoutDay.substring(timeMatcher.end()).trim()

                // Determine session type (Lecture vs Tutorial)
                val isTutorial = rest.contains("Tutorial", ignoreCase = true)
                val isLecture = rest.contains("Lecture", ignoreCase = true) || !isTutorial
                val type = if (isTutorial) "Tutorial" else "Lecture"

                // Extract Course code and Course Name
                // Course patterns like AFU 07303, ECU 07309, MSU 07301
                val codeMatcher = Pattern.compile("([A-Z]{3}\\s*\\d{5})").matcher(rest)
                val courseCode = if (codeMatcher.find()) codeMatcher.group(1) else ""

                // Clean rest of text by removing keywords
                var cleanRest = rest
                    .replace("Tutorial", "", ignoreCase = true)
                    .replace("Lecture", "", ignoreCase = true)
                    .replace(courseCode, "")
                    .replace(Regex("\\(.*?\\)"), "") // remove (G4), (no group stated)
                    .trim()

                // Check for Room tokens
                val roomMatcher = Pattern.compile("(?i)(TH_[A-Z0-9]+|IFM_[A-Z0-9]+|\\b\\d{3}\\b|Room\\s*\\w+)").matcher(cleanRest)
                val room = if (roomMatcher.find()) {
                    val r = roomMatcher.group(1)
                    cleanRest = cleanRest.replace(r, "").trim()
                    r
                } else {
                    "TBA"
                }

                // Remaining text usually contains course title and lecturer name
                val tokens = cleanRest.split(Regex("[,/|\\t]+")).map { it.trim() }.filter { it.isNotEmpty() }
                val lecturer = if (tokens.size > 1) {
                    tokens.last()
                } else if (cleanRest.contains("Mapendo") || cleanRest.contains("Shariff") || cleanRest.contains("Euseby") ||
                    cleanRest.contains("Kiangi") || cleanRest.contains("Shekiondo") || cleanRest.contains("Dismas") ||
                    cleanRest.contains("Chaula") || cleanRest.contains("Eliah") || cleanRest.contains("Fikh") ||
                    cleanRest.contains("Masolwa") || cleanRest.contains("Sinje")
                ) {
                    cleanRest
                } else {
                    "Instructor"
                }

                val courseName = when {
                    rest.contains("Corporate Finance", ignoreCase = true) -> "Corporate Finance"
                    rest.contains("Econometrics", ignoreCase = true) -> "Econometrics"
                    rest.contains("Managerial Economics", ignoreCase = true) -> "Managerial Economics"
                    rest.contains("Development Economics", ignoreCase = true) -> "Development Economics"
                    rest.contains("Intermediate Microeconomics", ignoreCase = true) -> "Intermediate Microeconomics"
                    rest.contains("Principles of Marketing", ignoreCase = true) -> "Principles of Marketing"
                    else -> tokens.firstOrNull() ?: "Academic Course"
                }

                val colorHex = when {
                    courseName.contains("Corporate Finance") -> "#6C5CE7"
                    courseName.contains("Econometrics") -> "#0984E3"
                    courseName.contains("Managerial Economics") -> "#00B894"
                    courseName.contains("Development Economics") -> "#E17055"
                    courseName.contains("Microeconomics") -> "#A29BFE"
                    courseName.contains("Marketing") -> "#FD79A8"
                    else -> "#74B9FF"
                }

                val hasWarning = room == "TBA" || courseCode.isEmpty()
                val warning = if (hasWarning) "Please verify room and course details." else ""

                results.add(
                    ParsedTimetableEntry(
                        dayOfWeek = currentDay,
                        dayName = currentDayName,
                        startTime = startTime,
                        endTime = endTime,
                        type = type,
                        courseCode = courseCode.ifEmpty { "CRS" },
                        courseName = courseName,
                        room = room,
                        lecturer = lecturer.ifEmpty { "Lecturer" },
                        colorHex = colorHex,
                        hasWarnings = hasWarning,
                        warningMessage = warning
                    )
                )
            }
        }

        return results
    }

    /**
     * Converts parsed entries to Room TimetableItem models.
     */
    fun toTimetableItems(parsed: List<ParsedTimetableEntry>): List<TimetableItem> {
        return parsed.map { entry ->
            TimetableItem(
                dayOfWeek = entry.dayOfWeek,
                startTime = entry.startTime,
                endTime = entry.endTime,
                type = entry.type,
                courseCode = entry.courseCode,
                courseName = entry.courseName,
                room = entry.room,
                lecturer = entry.lecturer,
                colorHex = entry.colorHex
            )
        }
    }

    /**
     * Returns the user's authentic verified university timetable draft as ready-to-import text.
     */
    fun getUniversityDraftText(): String {
        return """
            BEF 2A - Group 4 Timetable (Semester 1, 2026/27)
            Mon 10:00-11:00 Tutorial Corporate Finance AFU 07303 (G4) IFM_MK2 Mapendo, J / Ngole, S
            Mon 12:00-13:00 Tutorial Econometrics ECU 07309 (G4) 214 Shariff
            Mon 14:00-15:00 Tutorial Managerial Economics ECU 07306 (G4) IFM_MK2 Euseby, J
            Mon 16:00-17:00 Tutorial Development Economics ECU 07308 (G4) 336 Kiangi, R
            Tue 15:00-17:00 Lecture Intermediate Microeconomics ECU 07307 TH_A Shekiondo, S
            Tue 19:00-21:00 Lecture Econometrics ECU 07309 TH_A Dismas
            Wed 09:00-11:00 Lecture Corporate Finance AFU 07303 TH_L Chaula, F
            Wed 15:00-17:00 Lecture Development Economics ECU 07308 IFM_MK9 Eliah, M
            Thu 11:00-13:00 Lecture Managerial Economics ECU 07306 TH_F Fikh, A
            Thu 13:00-14:00 Tutorial Principles of Marketing MSU 07301 219 Masolwa, S
            Thu 17:00-18:00 Tutorial Intermediate Microeconomics ECU 07307 (G4) IFM_MK5 Euseby, J / Shariff
            Fri 07:00-09:00 Lecture Principles of Marketing MSU 07301 IFM_MK2 Sinje, C
        """.trimIndent()
    }
}
