package com.example.data

import com.example.data.model.TimetableItem
import java.util.Calendar

sealed class HeroScheduleState {
    data class UpcomingOrActive(
        val item: TimetableItem,
        val isLiveNow: Boolean
    ) : HeroScheduleState()

    data class AllDoneForToday(
        val completedTodayCount: Int,
        val nextScheduledDayName: String?,
        val nextDayFirstClass: TimetableItem?
    ) : HeroScheduleState()

    data class NoClassesToday(
        val nextScheduledDayName: String?,
        val nextDayFirstClass: TimetableItem?
    ) : HeroScheduleState()
}

object ScheduleStateHelper {

    fun calendarDayToIsoDay(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun dayOfWeekToName(dayOfWeek: Int): String {
        return when (dayOfWeek) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            7 -> "Sunday"
            else -> "Monday"
        }
    }

    /**
     * Computes the Home hero card state for the current day and HH:mm clock string.
     * Crucially: once every class scheduled for [currentDayOfWeek] has ended
     * (`endTime <= currentTimeStr`), this returns [HeroScheduleState.AllDoneForToday]
     * and NEVER loops back to an earlier class from today.
     */
    fun computeHeroState(
        allTimetables: List<TimetableItem>,
        currentDayOfWeek: Int,
        currentTimeStr: String
    ): HeroScheduleState {
        val enabled = allTimetables.filter { it.isEnabled }
        val todayClasses = enabled
            .filter { it.dayOfWeek == currentDayOfWeek }
            .sortedBy { it.startTime }

        val activeOrUpcoming = todayClasses.firstOrNull { it.endTime > currentTimeStr }
        if (activeOrUpcoming != null) {
            val isLive = activeOrUpcoming.startTime <= currentTimeStr && currentTimeStr < activeOrUpcoming.endTime
            return HeroScheduleState.UpcomingOrActive(
                item = activeOrUpcoming,
                isLiveNow = isLive
            )
        }

        // Look ahead to the next scheduled academic day (days 1..6 ahead, skipping today)
        var nextDayName: String? = null
        var nextClass: TimetableItem? = null
        for (offset in 1..6) {
            val candidateDay = ((currentDayOfWeek - 1 + offset) % 7) + 1
            val dayClasses = enabled
                .filter { it.dayOfWeek == candidateDay }
                .sortedBy { it.startTime }
            if (dayClasses.isNotEmpty()) {
                nextDayName = if (offset == 1) "Tomorrow" else dayOfWeekToName(candidateDay)
                nextClass = dayClasses.first()
                break
            }
        }

        return if (todayClasses.isNotEmpty()) {
            HeroScheduleState.AllDoneForToday(
                completedTodayCount = todayClasses.size,
                nextScheduledDayName = nextDayName,
                nextDayFirstClass = nextClass
            )
        } else {
            HeroScheduleState.NoClassesToday(
                nextScheduledDayName = nextDayName,
                nextDayFirstClass = nextClass
            )
        }
    }
}
