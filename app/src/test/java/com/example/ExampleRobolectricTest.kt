package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.HeroScheduleState
import com.example.data.ScheduleStateHelper
import com.example.data.UniversityTimetablesCatalog
import com.example.data.model.LectureCheckInEntity
import com.example.data.model.TimetableItem
import com.example.parser.OfflineTimetableParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Timetable Reminder", appName)
    }

    @Test
    fun `offline timetable parser extracts university classes correctly`() {
        val rawText = OfflineTimetableParser.getUniversityDraftText()
        val parsed = OfflineTimetableParser.parseText(rawText)
        assertTrue("Parsed timetable must contain classes", parsed.isNotEmpty())
        assertEquals(12, parsed.size)
    }

    @Test
    fun `all 84 bundled IFM programmes resolve valid timetables across all groups`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val programs = UniversityTimetablesCatalog.getPrograms(context)
        assertEquals("Expected all 84 IFM programmes in bundled catalog", 84, programs.size)

        val courses = programs.map { it.course }.distinct()
        assertEquals("Expected 12 IFM degree courses", 12, courses.size)

        for (prog in programs) {
            for (group in prog.availableGroups()) {
                val schedule = UniversityTimetablesCatalog.getTimetableFor(context, prog.stream, group)
                assertTrue(
                    "Schedule for ${prog.stream} ($group) should not be empty",
                    schedule.isNotEmpty()
                )
                assertTrue(
                    "Schedule for ${prog.stream} ($group) should only include ALL or $group",
                    schedule.all { it.groupName == "ALL" || group == "ALL" || it.groupName == group }
                )
            }
        }
    }

    @Test
    fun `schedule hero state stays AllDoneForToday after last lecture without looping`() {
        val mondayClass1 = TimetableItem(
            id = 1L,
            stream = "BEF 2A",
            groupName = "ALL",
            dayOfWeek = 1,
            startTime = "08:00",
            endTime = "10:00",
            type = "Lecture",
            courseCode = "EFU 07301",
            courseName = "Microeconomics II",
            room = "TH_C",
            lecturer = "Dr. Doe"
        )
        val mondayClass2 = mondayClass1.copy(
            id = 2L,
            startTime = "14:00",
            endTime = "16:00",
            courseCode = "EFU 07302",
            courseName = "Econometrics I"
        )
        val tuesdayClass = mondayClass1.copy(
            id = 3L,
            dayOfWeek = 2,
            startTime = "09:00",
            endTime = "11:00",
            courseName = "Corporate Finance"
        )
        val all = listOf(mondayClass1, mondayClass2, tuesdayClass)

        // Before first class -> NEXT UP Monday 08:00
        val before = ScheduleStateHelper.computeHeroState(all, currentDayOfWeek = 1, currentTimeStr = "07:30")
        assertTrue(before is HeroScheduleState.UpcomingOrActive)
        assertEquals("Microeconomics II", (before as HeroScheduleState.UpcomingOrActive).item.courseName)

        // After all Monday classes end -> AllDoneForToday (never loops back to Microeconomics II!)
        val after = ScheduleStateHelper.computeHeroState(all, currentDayOfWeek = 1, currentTimeStr = "16:05")
        assertTrue(after is HeroScheduleState.AllDoneForToday)
        val doneState = after as HeroScheduleState.AllDoneForToday
        assertEquals(2, doneState.completedTodayCount)
        assertEquals("Tomorrow", doneState.nextScheduledDayName)
        assertEquals("Corporate Finance", doneState.nextDayFirstClass?.courseName)

        // Entering Tuesday -> Tuesday's upcoming schedule appears cleanly
        val tuesday = ScheduleStateHelper.computeHeroState(all, currentDayOfWeek = 2, currentTimeStr = "08:00")
        assertTrue(tuesday is HeroScheduleState.UpcomingOrActive)
        assertEquals("Corporate Finance", (tuesday as HeroScheduleState.UpcomingOrActive).item.courseName)
    }

    @Test
    fun `room database persists lecture check-ins cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.appDao()
            dao.insertLectureCheckIn(
                LectureCheckInEntity(
                    stream = "BEF 2A",
                    courseCode = "EFU 07302",
                    courseName = "Econometrics I",
                    sessionType = "Lecture",
                    rating = "Great",
                    note = "Clear OLS derivation"
                )
            )
            val saved = dao.getAllLectureCheckIns().first()
            assertEquals(1, saved.size)
            assertEquals("Great", saved.first().rating)
            assertEquals("Clear OLS derivation", saved.first().note)
        } finally {
            db.close()
        }
    }
}
