import Foundation

enum ScheduleStateHelper {
    /// Converts Apple Calendar weekday (1=Sun, 2=Mon, ..., 7=Sat) to ISO dayOfWeek (1=Mon, ..., 7=Sun).
    static func isoDayOfWeek(from date: Date = Date(), calendar: Calendar = .current) -> Int {
        let appleWeekday = calendar.component(.weekday, from: date)
        switch appleWeekday {
        case 2: return 1 // Monday
        case 3: return 2 // Tuesday
        case 4: return 3 // Wednesday
        case 5: return 4 // Thursday
        case 6: return 5 // Friday
        case 7: return 6 // Saturday
        case 1: return 7 // Sunday
        default: return 1
        }
    }

    /// Converts ISO dayOfWeek (1=Mon..7=Sun) to Apple Calendar weekday (2=Mon..7=Sat, 1=Sun).
    static func appleWeekday(fromIsoDay isoDay: Int) -> Int {
        switch isoDay {
        case 1: return 2
        case 2: return 3
        case 3: return 4
        case 4: return 5
        case 5: return 6
        case 6: return 7
        case 7: return 1
        default: return 2
        }
    }

    static func dayName(for isoDay: Int) -> String {
        switch isoDay {
        case 1: return "Monday"
        case 2: return "Tuesday"
        case 3: return "Wednesday"
        case 4: return "Thursday"
        case 5: return "Friday"
        case 6: return "Saturday"
        case 7: return "Sunday"
        default: return "Monday"
        }
    }

    static func shortDayName(for isoDay: Int) -> String {
        switch isoDay {
        case 1: return "Mon"
        case 2: return "Tue"
        case 3: return "Wed"
        case 4: return "Thu"
        case 5: return "Fri"
        case 6: return "Sat"
        case 7: return "Sun"
        default: return "Mon"
        }
    }

    static func hhmmString(from date: Date = Date(), calendar: Calendar = .current) -> String {
        let comps = calendar.dateComponents([.hour, .minute], from: date)
        return String(format: "%02d:%02d", comps.hour ?? 0, comps.minute ?? 0)
    }

    static func parseTimeComponents(_ timeStr: String) -> (hour: Int, minute: Int) {
        let parts = timeStr.trimmingCharacters(in: .whitespacesAndNewlines).split(separator: ":")
        let h = parts.first.flatMap { Int($0) } ?? 9
        let m = parts.dropFirst().first.flatMap { Int($0) } ?? 0
        return (min(max(h, 0), 23), min(max(m, 0), 59))
    }

    /// Shifts `(isoDay, hour, minute)` by `offsetMinutes` (positive or negative) wrapping cleanly across ISO days 1..7.
    static func shiftedDayAndTime(isoDay: Int, hour: Int, minute: Int, offsetMinutes: Int) -> (isoDay: Int, hour: Int, minute: Int) {
        var totalMinutes = hour * 60 + minute + offsetMinutes
        var day = isoDay
        while totalMinutes < 0 {
            totalMinutes += 1440
            day = ((day - 2 + 7) % 7) + 1
        }
        while totalMinutes >= 1440 {
            totalMinutes -= 1440
            day = (day % 7) + 1
        }
        return (day, totalMinutes / 60, totalMinutes % 60)
    }

    /// Computes Home hero state for a given ISO day and HH:mm clock string.
    /// Once every class for `currentDayOfWeek` has ended (`endTime <= currentTimeStr`),
    /// returns `.allDoneForToday` and never loops back to earlier classes from today.
    static func computeHeroState(
        allTimetables: [TimetableSession],
        currentDayOfWeek: Int,
        currentTimeStr: String
    ) -> HeroScheduleState {
        let enabled = allTimetables.filter { $0.isEnabled }
        let todayClasses = enabled
            .filter { $0.dayOfWeek == currentDayOfWeek }
            .sorted { $0.startTime < $1.startTime }

        if let activeOrUpcoming = todayClasses.first(where: { $0.endTime > currentTimeStr }) {
            let isLive = activeOrUpcoming.startTime <= currentTimeStr && currentTimeStr < activeOrUpcoming.endTime
            return .upcomingOrActive(item: activeOrUpcoming, isLiveNow: isLive)
        }

        var nextDayName: String?
        var nextClass: TimetableSession?
        for offset in 1...6 {
            let candidateDay = ((currentDayOfWeek - 1 + offset) % 7) + 1
            let dayClasses = enabled
                .filter { $0.dayOfWeek == candidateDay }
                .sorted { $0.startTime < $1.startTime }
            if let first = dayClasses.first {
                nextDayName = (offset == 1) ? "Tomorrow" : dayName(for: candidateDay)
                nextClass = first
                break
            }
        }

        if !todayClasses.isEmpty {
            return .allDoneForToday(
                completedTodayCount: todayClasses.count,
                nextScheduledDayName: nextDayName,
                nextDayFirstClass: nextClass
            )
        } else {
            return .noClassesToday(
                nextScheduledDayName: nextDayName,
                nextDayFirstClass: nextClass
            )
        }
    }
}
