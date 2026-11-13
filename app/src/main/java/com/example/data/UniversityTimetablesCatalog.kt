package com.example.data

import com.example.data.model.TimetableItem

data class CatalogTimetableEntry(
    val stream: String,
    val groupName: String, // "ALL", "G1", "G2", "G3", "G4"
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val type: String,
    val courseCode: String,
    val courseName: String,
    val room: String,
    val lecturer: String,
    val colorHex: String
) {
    fun toTimetableItem(): TimetableItem = TimetableItem(
        stream = stream,
        groupName = groupName,
        dayOfWeek = dayOfWeek,
        startTime = startTime,
        endTime = endTime,
        type = type,
        courseCode = courseCode,
        courseName = courseName,
        room = room,
        lecturer = lecturer,
        colorHex = colorHex,
        isEnabled = true,
        isOfficialSynced = true
    )
}

/**
 * Verified IFM Draft Two (Semester 1, 2026/27) timetables for BEF 2A, 2B, 2C, and 2D (Groups 1-4).
 */
object UniversityTimetablesCatalog {

    val STREAMS = listOf("BEF 2A", "BEF 2B", "BEF 2C", "BEF 2D")
    val GROUPS = listOf("G1", "G2", "G3", "G4")

    fun getTimetableFor(stream: String, groupName: String): List<TimetableItem> {
        return ALL_ENTRIES
            .filter { it.stream == stream && (it.groupName == "ALL" || it.groupName == groupName) }
            .sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))
            .map { it.toTimetableItem() }
    }

    private fun colorFor(code: String): String = when {
        code.contains("07303") -> "#6C5CE7"
        code.contains("07309") -> "#0984E3"
        code.contains("07306") -> "#00B894"
        code.contains("07308") -> "#E17055"
        code.contains("07307") -> "#A29BFE"
        code.contains("07301") -> "#FD79A8"
        else -> "#00CEC9"
    }

    private fun entry(
        stream: String,
        group: String,
        day: Int,
        start: String,
        end: String,
        type: String,
        code: String,
        name: String,
        room: String,
        lecturer: String
    ) = CatalogTimetableEntry(
        stream = stream,
        groupName = group,
        dayOfWeek = day,
        startTime = start,
        endTime = end,
        type = type,
        courseCode = code,
        courseName = name,
        room = room,
        lecturer = lecturer,
        colorHex = colorFor(code)
    )

    val ALL_ENTRIES: List<CatalogTimetableEntry> = listOf(
        // ==========================================
        // BEF 2A - STREAM A
        // ==========================================
        // Common Lectures & Sessions (ALL)
        entry("BEF 2A", "ALL", 2, "15:00", "17:00", "Lecture", "ECU 07307", "Intermediate Microeconomics", "TH_A", "Shekiondo, S (Dr)"),
        entry("BEF 2A", "ALL", 2, "19:00", "21:00", "Lecture", "ECU 07309", "Econometrics", "TH_A", "Dismas"),
        entry("BEF 2A", "ALL", 3, "09:00", "11:00", "Lecture", "AFU 07303", "Corporate Finance", "TH_L", "Chaula, F (Dr)"),
        entry("BEF 2A", "ALL", 3, "15:00", "17:00", "Lecture", "ECU 07308", "Development Economics", "IFM_MK9", "Eliah, M"),
        entry("BEF 2A", "ALL", 4, "11:00", "13:00", "Lecture", "ECU 07306", "Managerial Economics", "TH_F", "Fikh, A (Mr)"),
        entry("BEF 2A", "ALL", 4, "13:00", "14:00", "Tutorial", "MSU 07301", "Principles of Marketing", "219", "Masolwa, S"),
        entry("BEF 2A", "ALL", 5, "07:00", "09:00", "Lecture", "MSU 07301", "Principles of Marketing", "IFM_MK2", "Sinje, C (Dr)"),
        entry("BEF 2A", "ALL", 5, "07:00", "09:00", "Lecture", "ECU 07310", "ECU 07310", "TH_B", "Kiangi, R (Dr)"),

        // BEF 2A - Group 1
        entry("BEF 2A", "G1", 1, "07:00", "08:00", "Tutorial", "AFU 07303", "Corporate Finance", "212, 214", "Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2A", "G1", 1, "11:00", "12:00", "Tutorial", "ECU 07308", "Development Economics", "214, 217", "Gift, Shariff (Dr)"),
        entry("BEF 2A", "G1", 1, "16:00", "17:00", "Tutorial", "ECU 07310", "ECU 07310", "IFM_MK8", "Witness, M (Miss)"),
        entry("BEF 2A", "G1", 1, "20:00", "21:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "IFM_MK4, IFM_MK7", "Abraham, A (Mr), Shariff (Dr)"),
        entry("BEF 2A", "G1", 3, "11:00", "12:00", "Tutorial", "ECU 07306", "Managerial Economics", "111, 214", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2A", "G1", 4, "15:00", "16:00", "Tutorial", "ECU 07309", "Econometrics", "343, 345", "Gift, Shariff (Dr)"),

        // BEF 2A - Group 2
        entry("BEF 2A", "G2", 1, "10:00", "11:00", "Tutorial", "ECU 07306", "Managerial Economics", "IFM_MK4", "Euseby, J (Dr)"),
        entry("BEF 2A", "G2", 1, "11:00", "12:00", "Tutorial", "ECU 07309", "Econometrics", "214, 217", "Gift, Shariff (Dr)"),
        entry("BEF 2A", "G2", 1, "13:00", "14:00", "Tutorial", "ECU 07310", "ECU 07310", "IFM_MK3", "Witness, M (Miss)"),
        entry("BEF 2A", "G2", 3, "11:00", "12:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "111, 214", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2A", "G2", 4, "14:00", "15:00", "Tutorial", "AFU 07303", "Corporate Finance", "TH_J", "Mnenegwa (Mr)"),
        entry("BEF 2A", "G2", 4, "15:00", "16:00", "Tutorial", "ECU 07308", "Development Economics", "343, 345", "Gift, Shariff (Dr)"),

        // BEF 2A - Group 3
        entry("BEF 2A", "G3", 1, "07:00", "08:00", "Tutorial", "ECU 07308", "Development Economics", "336", "Gift"),
        entry("BEF 2A", "G3", 1, "07:00", "08:00", "Tutorial", "AFU 07303", "Corporate Finance", "212, 214", "Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2A", "G3", 1, "08:00", "09:00", "Tutorial", "ECU 07310", "ECU 07310", "337", "Witness, M (Miss)"),
        entry("BEF 2A", "G3", 1, "20:00", "21:00", "Tutorial", "ECU 07309", "Econometrics", "IFM_MK4, IFM_MK7", "Abraham, A (Mr), Shariff (Dr)"),
        entry("BEF 2A", "G3", 3, "20:00", "21:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "345", "Mayunga"),
        entry("BEF 2A", "G3", 4, "17:00", "18:00", "Tutorial", "ECU 07306", "Managerial Economics", "112, IFM_MK5", "Euseby, J (Dr), Shariff (Dr)"),

        // BEF 2A - Group 4
        entry("BEF 2A", "G4", 1, "10:00", "11:00", "Tutorial", "AFU 07303", "Corporate Finance", "IFM_MK2", "Mapendo, J (Mr), Ngole, S (Dr)"),
        entry("BEF 2A", "G4", 1, "12:00", "13:00", "Tutorial", "ECU 07309", "Econometrics", "214", "Shariff (Dr)"),
        entry("BEF 2A", "G4", 1, "14:00", "15:00", "Tutorial", "ECU 07306", "Managerial Economics", "IFM_MK2", "Euseby, J (Dr)"),
        entry("BEF 2A", "G4", 1, "16:00", "17:00", "Tutorial", "ECU 07308", "Development Economics", "336", "Kiangi, R (Dr)"),
        entry("BEF 2A", "G4", 4, "17:00", "18:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "112, IFM_MK5", "Euseby, J (Dr), Shariff (Dr)"),

        // ==========================================
        // BEF 2B - STREAM B
        // ==========================================
        // Common Lectures & Sessions (ALL)
        entry("BEF 2B", "ALL", 3, "11:00", "13:00", "Lecture", "ECU 07307", "Intermediate Microeconomics", "TH_L", "Shekiondo, S (Dr)"),
        entry("BEF 2B", "ALL", 3, "13:00", "15:00", "Lecture", "AFU 07303", "Corporate Finance", "TH_A", "Chaula, F (Dr)"),
        entry("BEF 2B", "ALL", 3, "17:00", "19:00", "Lecture", "ECU 07309", "Econometrics", "TH_L", "Dismas"),
        entry("BEF 2B", "ALL", 3, "19:00", "21:00", "Lecture", "ECU 07308", "Development Economics", "TH_L", "Eliah, M"),
        entry("BEF 2B", "ALL", 4, "08:00", "09:00", "Tutorial", "MSU 07301", "Principles of Marketing", "343", "Masolwa, S"),
        entry("BEF 2B", "ALL", 5, "07:00", "09:00", "Lecture", "MSU 07301", "Principles of Marketing", "IFM_MK2", "Sinje, C (Dr)"),
        entry("BEF 2B", "ALL", 5, "09:00", "11:00", "Lecture", "ECU 07310", "ECU 07310", "TH_B", "Kiangi, R (Dr)"),
        entry("BEF 2B", "ALL", 5, "17:00", "19:00", "Lecture", "ECU 07306", "Managerial Economics", "TH_L", "Fikh, A (Mr)"),

        // BEF 2B - Group 1
        entry("BEF 2B", "G1", 3, "07:00", "08:00", "Tutorial", "ECU 07306", "Managerial Economics", "215", "Euseby, J (Dr)"),
        entry("BEF 2B", "G1", 3, "16:00", "17:00", "Tutorial", "ECU 07309", "Econometrics", "110, 111", "Gift, Shariff (Dr)"),
        entry("BEF 2B", "G1", 4, "07:00", "08:00", "Tutorial", "AFU 07303", "Corporate Finance", "211, 216", "Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2B", "G1", 5, "11:00", "12:00", "Tutorial", "ECU 07310", "ECU 07310", "345", "Witness, M (Miss)"),
        entry("BEF 2B", "G1", 5, "14:00", "15:00", "Tutorial", "ECU 07308", "Development Economics", "212, 213", "Gift, Shariff (Dr)"),
        entry("BEF 2B", "G1", 5, "20:00", "21:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "116", "Mayunga"),

        // BEF 2B - Group 2
        entry("BEF 2B", "G2", 3, "16:00", "17:00", "Tutorial", "ECU 07308", "Development Economics", "110, 111", "Gift, Shariff (Dr)"),
        entry("BEF 2B", "G2", 4, "07:00", "08:00", "Tutorial", "AFU 07303", "Corporate Finance", "211, 216", "Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2B", "G2", 4, "08:00", "09:00", "Tutorial", "ECU 07310", "ECU 07310", "342", "Witness, M (Miss)"),
        entry("BEF 2B", "G2", 4, "11:00", "12:00", "Tutorial", "ECU 07306", "Managerial Economics", "217", "Euseby, J (Dr)"),
        entry("BEF 2B", "G2", 5, "14:00", "15:00", "Tutorial", "ECU 07309", "Econometrics", "212, 213", "Gift, Shariff (Dr)"),
        entry("BEF 2B", "G2", 5, "19:00", "20:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "116", "Mayunga"),

        // BEF 2B - Group 3
        entry("BEF 2B", "G3", 3, "07:00", "08:00", "Tutorial", "ECU 07309", "Econometrics", "112, 212", "Gift, Shariff (Dr)"),
        entry("BEF 2B", "G3", 4, "09:00", "10:00", "Tutorial", "ECU 07306", "Managerial Economics", "211", "Euseby, J (Dr)"),
        entry("BEF 2B", "G3", 4, "19:00", "20:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "115", "Mayunga"),
        entry("BEF 2B", "G3", 5, "14:00", "15:00", "Tutorial", "AFU 07303", "Corporate Finance", "113", "Mayenga (Mr)"),
        entry("BEF 2B", "G3", 5, "19:00", "20:00", "Tutorial", "ECU 07310", "ECU 07310", "219", "Witness, M (Miss)"),
        entry("BEF 2B", "G3", 5, "20:00", "21:00", "Tutorial", "ECU 07308", "Development Economics", "211, 212", "Gift, Shariff (Dr)"),

        // BEF 2B - Group 4
        entry("BEF 2B", "G4", 3, "07:00", "08:00", "Tutorial", "ECU 07308", "Development Economics", "112, 212", "Gift, Shariff (Dr)"),
        entry("BEF 2B", "G4", 4, "10:00", "11:00", "Tutorial", "ECU 07306", "Managerial Economics", "TH_K", "Euseby, J (Dr)"),
        entry("BEF 2B", "G4", 4, "11:00", "12:00", "Tutorial", "AFU 07303", "Corporate Finance", "346", "Chaula, F (Dr)"),
        entry("BEF 2B", "G4", 4, "20:00", "21:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "220", "Mayunga"),
        entry("BEF 2B", "G4", 5, "20:00", "21:00", "Tutorial", "ECU 07309", "Econometrics", "211, 212", "Gift, Shariff (Dr)"),

        // ==========================================
        // BEF 2C - STREAM C
        // ==========================================
        // Common Lectures & Sessions (ALL)
        entry("BEF 2C", "ALL", 1, "07:00", "09:00", "Lecture", "ECU 07310", "ECU 07310", "345", "Kiangi, R (Dr)"),
        entry("BEF 2C", "ALL", 1, "07:00", "09:00", "Lecture", "MSU 07301", "Principles of Marketing", "346", "Sinje, C (Dr)"),
        entry("BEF 2C", "ALL", 3, "15:00", "17:00", "Lecture", "ECU 07307", "Intermediate Microeconomics", "TH_A", "Shekiondo, S (Dr)"),
        entry("BEF 2C", "ALL", 3, "17:00", "18:00", "Tutorial", "MSU 07301", "Principles of Marketing", "338", "Masolwa, S"),
        entry("BEF 2C", "ALL", 4, "11:00", "13:00", "Lecture", "ECU 07308", "Development Economics", "TH_L", "Eliah, M"),
        entry("BEF 2C", "ALL", 4, "13:00", "15:00", "Lecture", "ECU 07306", "Managerial Economics", "TH_L", "Fikh, A (Mr)"),
        entry("BEF 2C", "ALL", 4, "17:00", "19:00", "Lecture", "ECU 07309", "Econometrics", "TH_L", "Dismas"),
        entry("BEF 2C", "ALL", 4, "19:00", "21:00", "Lecture", "AFU 07303", "Corporate Finance", "TH_L", "Chaula, F (Dr)"),
        entry("BEF 2C", "ALL", 5, "07:00", "09:00", "Lecture", "MSU 07301", "Principles of Marketing", "IFM_MK2", "Sinje, C (Dr)"),

        // BEF 2C - Group 1
        entry("BEF 2C", "G1", 1, "14:00", "15:00", "Tutorial", "AFU 07303", "Corporate Finance", "IFM_MK5", "Mnenegwa (Mr)"),
        entry("BEF 2C", "G1", 1, "17:00", "18:00", "Tutorial", "ECU 07309", "Econometrics", "IFM_MK3, IFM_MK4", "Abraham, A (Mr), Shariff (Dr)"),
        entry("BEF 2C", "G1", 1, "18:00", "19:00", "Tutorial", "ECU 07308", "Development Economics", "IFM_MK3, IFM_MK4", "Abraham, A (Mr), Kiangi, R (Dr)"),
        entry("BEF 2C", "G1", 3, "18:00", "19:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "211", "Mayunga"),
        entry("BEF 2C", "G1", 3, "19:00", "20:00", "Tutorial", "ECU 07306", "Managerial Economics", "211, 214", "Euseby, J (Dr), Mayunga"),
        entry("BEF 2C", "G1", 4, "15:00", "16:00", "Tutorial", "ECU 07310", "ECU 07310", "117", "Witness, M (Miss)"),

        // BEF 2C - Group 2
        entry("BEF 2C", "G2", 1, "12:00", "13:00", "Tutorial", "AFU 07303", "Corporate Finance", "336", "Mayenga (Mr)"),
        entry("BEF 2C", "G2", 1, "15:00", "16:00", "Tutorial", "ECU 07310", "ECU 07310", "IFM_MK4", "Witness, M (Miss)"),
        entry("BEF 2C", "G2", 1, "17:00", "18:00", "Tutorial", "ECU 07308", "Development Economics", "IFM_MK3, IFM_MK4", "Abraham, A (Mr), Shariff (Dr)"),
        entry("BEF 2C", "G2", 1, "18:00", "19:00", "Tutorial", "ECU 07309", "Econometrics", "IFM_MK3, IFM_MK4", "Abraham, A (Mr), Kiangi, R (Dr)"),
        entry("BEF 2C", "G2", 1, "20:00", "21:00", "Tutorial", "ECU 07306", "Managerial Economics", "IFM_MK3", "Euseby, J (Dr)"),
        entry("BEF 2C", "G2", 3, "19:00", "20:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "211, 214", "Euseby, J (Dr), Mayunga"),

        // BEF 2C - Group 3
        entry("BEF 2C", "G3", 1, "11:00", "12:00", "Tutorial", "ECU 07310", "ECU 07310", "346", "Witness, M (Miss)"),
        entry("BEF 2C", "G3", 1, "13:00", "14:00", "Tutorial", "ECU 07306", "Managerial Economics", "IFM_MK5", "Euseby, J (Dr)"),
        entry("BEF 2C", "G3", 1, "17:00", "18:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "IFM_MK2, IFM_MK5", "Euseby, J (Dr), Mayunga"),
        entry("BEF 2C", "G3", 1, "19:00", "20:00", "Tutorial", "ECU 07308", "Development Economics", "IFM_MK3, IFM_MK4", "Abraham, A (Mr), Shariff (Dr)"),
        entry("BEF 2C", "G3", 3, "19:00", "20:00", "Tutorial", "ECU 07309", "Econometrics", "343, 345", "Gift, Kiangi, R (Dr)"),
        entry("BEF 2C", "G3", 5, "11:00", "12:00", "Tutorial", "AFU 07303", "Corporate Finance", "346", "Chaula, F (Dr)"),

        // BEF 2C - Group 4
        entry("BEF 2C", "G4", 1, "10:00", "11:00", "Tutorial", "AFU 07303", "Corporate Finance", "IFM_MK5", "Mayenga (Mr)"),
        entry("BEF 2C", "G4", 1, "17:00", "18:00", "Tutorial", "ECU 07306", "Managerial Economics", "IFM_MK2, IFM_MK5", "Euseby, J (Dr), Mayunga"),
        entry("BEF 2C", "G4", 1, "18:00", "19:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "IFM_MK5", "Mayunga"),
        entry("BEF 2C", "G4", 1, "19:00", "20:00", "Tutorial", "ECU 07309", "Econometrics", "IFM_MK3, IFM_MK4", "Abraham, A (Mr), Shariff (Dr)"),
        entry("BEF 2C", "G4", 3, "19:00", "20:00", "Tutorial", "ECU 07308", "Development Economics", "343, 345", "Gift, Kiangi, R (Dr)"),

        // ==========================================
        // BEF 2D - STREAM D
        // ==========================================
        // Common Lectures & Sessions (ALL)
        entry("BEF 2D", "ALL", 1, "07:00", "09:00", "Lecture", "MSU 07301", "Principles of Marketing", "346", "Sinje, C (Dr)"),
        entry("BEF 2D", "ALL", 1, "09:00", "11:00", "Lecture", "AFU 07303", "Corporate Finance", "338", "Chaula, F (Dr)"),
        entry("BEF 2D", "ALL", 1, "13:00", "15:00", "Lecture", "ECU 07307", "Intermediate Microeconomics", "TH_G", "Shekiondo, S (Dr)"),
        entry("BEF 2D", "ALL", 1, "17:00", "19:00", "Lecture", "ECU 07310", "ECU 07310", "338", "Kiangi, R (Dr)"),
        entry("BEF 2D", "ALL", 2, "13:00", "15:00", "Lecture", "ECU 07306", "Managerial Economics", "338", "Fikh, A (Mr)"),
        entry("BEF 2D", "ALL", 4, "13:00", "15:00", "Lecture", "ECU 07308", "Development Economics", "338", "Eliah, M"),
        entry("BEF 2D", "ALL", 4, "15:00", "17:00", "Lecture", "ECU 07309", "Econometrics", "TH_L", "Dismas"),
        entry("BEF 2D", "ALL", 4, "18:00", "19:00", "Tutorial", "MSU 07301", "Principles of Marketing", "343 or 345", "Mwakalila, S (Ms)"),

        // BEF 2D - Group 1
        entry("BEF 2D", "G1", 2, "07:00", "08:00", "Tutorial", "ECU 07306", "Managerial Economics", "112, 217", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G1", 2, "08:00", "09:00", "Tutorial", "ECU 07308", "Development Economics", "210, 212", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G1", 2, "12:00", "13:00", "Tutorial", "ECU 07309", "Econometrics", "211", "Gift"),
        entry("BEF 2D", "G1", 2, "17:00", "18:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "219", "Mayunga"),
        entry("BEF 2D", "G1", 2, "20:00", "21:00", "Tutorial", "AFU 07303", "Corporate Finance", "211, 212, 215", "Chaula, F (Dr), Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2D", "G1", 4, "18:00", "19:00", "Tutorial", "ECU 07310", "ECU 07310", "343, 345", "Witness, M (Miss)"),

        // BEF 2D - Group 2
        entry("BEF 2D", "G2", 2, "07:00", "08:00", "Tutorial", "ECU 07308", "Development Economics", "112, 217", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G2", 2, "08:00", "09:00", "Tutorial", "ECU 07306", "Managerial Economics", "210, 212", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G2", 2, "11:00", "12:00", "Tutorial", "ECU 07309", "Econometrics", "341", "Gift"),
        entry("BEF 2D", "G2", 2, "19:00", "20:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "217", "Mayunga"),
        entry("BEF 2D", "G2", 2, "20:00", "21:00", "Tutorial", "AFU 07303", "Corporate Finance", "211, 212, 215", "Chaula, F (Dr), Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2D", "G2", 4, "19:00", "20:00", "Tutorial", "ECU 07310", "ECU 07310", "216", "Witness, M (Miss)"),

        // BEF 2D - Group 3
        entry("BEF 2D", "G3", 2, "11:00", "12:00", "Tutorial", "ECU 07308", "Development Economics", "336, 337", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G3", 2, "16:00", "17:00", "Tutorial", "ECU 07306", "Managerial Economics", "IFM_MK2, IFM_MK4", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G3", 2, "18:00", "19:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "342", "Mayunga"),
        entry("BEF 2D", "G3", 2, "20:00", "21:00", "Tutorial", "AFU 07303", "Corporate Finance", "211, 212, 215", "Chaula, F (Dr), Mayenga (Mr), Mnenegwa (Mr)"),
        entry("BEF 2D", "G3", 4, "18:00", "19:00", "Tutorial", "ECU 07309", "Econometrics", "212, 215", "Gift, Mayunga"),

        // BEF 2D - Group 4
        entry("BEF 2D", "G4", 2, "07:00", "08:00", "Tutorial", "ECU 07309", "Econometrics", "215", "Gift"),
        entry("BEF 2D", "G4", 2, "11:00", "12:00", "Tutorial", "ECU 07306", "Managerial Economics", "336, 337", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G4", 2, "16:00", "17:00", "Tutorial", "ECU 07308", "Development Economics", "IFM_MK2, IFM_MK4", "Euseby, J (Dr), Shariff (Dr)"),
        entry("BEF 2D", "G4", 2, "18:00", "19:00", "Tutorial", "AFU 07303", "Corporate Finance", "214", "Mnenegwa (Mr)"),
        entry("BEF 2D", "G4", 4, "18:00", "19:00", "Tutorial", "ECU 07307", "Intermediate Microeconomics", "212, 215", "Gift, Mayunga")
    )
}
