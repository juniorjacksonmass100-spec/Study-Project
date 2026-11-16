package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.UniversityTimetablesCatalog
import com.example.parser.OfflineTimetableParser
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
    fun `all 4 streams and 4 groups resolve complete schedules`() {
        for (stream in UniversityTimetablesCatalog.STREAMS) {
            for (group in UniversityTimetablesCatalog.GROUPS) {
                val schedule = UniversityTimetablesCatalog.getTimetableFor(stream, group)
                assertTrue(
                    "Schedule for $stream $group should include lectures and tutorials",
                    schedule.size >= 12
                )
                assertTrue(
                    "Schedule should only contain ALL or $group",
                    schedule.all { it.groupName == "ALL" || it.groupName == group }
                )
            }
        }
    }
}
