import Foundation
import UserNotifications

struct ScheduledNotificationSpec: Equatable, Sendable {
    enum TriggerKind: Equatable, Sendable {
        case weekly(weekday: Int, hour: Int, minute: Int)
        case daily(hour: Int, minute: Int)
        case oneShot(date: Date)
    }

    let identifier: String
    let title: String
    let body: String
    let soundKey: String
    let trigger: TriggerKind
    let priorityRank: Int
    let userInfo: [String: String]
}

enum NotificationScheduler {
    /// iOS enforces a hard cap of 64 scheduled local notifications per app.
    /// Keeping budget <= 62 reserves 2 slots for instant sync/news alerts.
    static let maxPendingNotificationBudget = 62

    static let checkInCategoryIdentifier = "STUDYSYNC_LECTURE_CHECKIN"
    static let rateActionIdentifier = "STUDYSYNC_RATE_ACTION"

    static func registerCategories() {
        let rateAction = UNNotificationAction(
            identifier: rateActionIdentifier,
            title: "Rate Class",
            options: [.foreground]
        )
        let checkInCategory = UNNotificationCategory(
            identifier: checkInCategoryIdentifier,
            actions: [rateAction],
            intentIdentifiers: [],
            options: []
        )
        UNUserNotificationCenter.current().setNotificationCategories([checkInCategory])
    }

    static func requestPermission() async -> Bool {
        do {
            return try await UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge])
        } catch {
            return false
        }
    }

    static func authorizationStatus() async -> UNAuthorizationStatus {
        await UNUserNotificationCenter.current().notificationSettings().authorizationStatus
    }

    static func pendingNotificationCount() async -> Int {
        await UNUserNotificationCenter.current().pendingNotificationRequests().count
    }

    /// Pure deterministic planner allocating highest-value alarms within iOS's 64-notification ceiling.
    /// Priority 1: Class start alarms, active routines, due reminders.
    /// Priority 2: 30-min / 1-hour lead alerts.
    /// Priority 3: Post-lecture check-ins, coalesced day-morning & previous-evening briefings.
    static func buildNotificationPlan(
        timetables: [TimetableSession],
        routines: [RoutineItem],
        reminders: [ReminderTask],
        settings: AcademicNotificationSettings,
        now: Date = Date()
    ) -> [ScheduledNotificationSpec] {
        var candidates: [ScheduledNotificationSpec] = []
        let enabledClasses = timetables.filter { $0.isEnabled }

        if settings.autoAcademicNotificationsEnabled {
            for (index, item) in enabledClasses.enumerated() {
                let start = ScheduleStateHelper.parseTimeComponents(item.startTime)
                let end = ScheduleStateHelper.parseTimeComponents(item.endTime)
                let soundKey = item.type.caseInsensitiveCompare("Tutorial") == .orderedSame
                    ? settings.tutorialSoundKey
                    : settings.lectureSoundKey
                let keyPrefix = "tt_\(index)_\(item.dayOfWeek)_\(item.courseCode)"

                if settings.notifyAtStartTime {
                    candidates.append(ScheduledNotificationSpec(
                        identifier: "\(keyPrefix)_start",
                        title: "\(item.courseName) is Starting Now! 🔔",
                        body: "\(item.type) in \(item.room)\(item.lecturer.isEmpty ? "" : " with \(item.lecturer)").",
                        soundKey: soundKey,
                        trigger: .weekly(
                            weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: item.dayOfWeek),
                            hour: start.hour,
                            minute: start.minute
                        ),
                        priorityRank: 1,
                        userInfo: [:]
                    ))
                }

                if settings.notifyThirtyMinBefore {
                    let shifted = ScheduleStateHelper.shiftedDayAndTime(
                        isoDay: item.dayOfWeek,
                        hour: start.hour,
                        minute: start.minute,
                        offsetMinutes: -30
                    )
                    candidates.append(ScheduledNotificationSpec(
                        identifier: "\(keyPrefix)_30m",
                        title: "\(item.courseName) in 30 Minutes 🏃",
                        body: "Head over to \(item.room). Have your notes and materials ready!",
                        soundKey: soundKey,
                        trigger: .weekly(
                            weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: shifted.isoDay),
                            hour: shifted.hour,
                            minute: shifted.minute
                        ),
                        priorityRank: 2,
                        userInfo: [:]
                    ))
                }

                if settings.notifyOneHourBefore {
                    let shifted = ScheduleStateHelper.shiftedDayAndTime(
                        isoDay: item.dayOfWeek,
                        hour: start.hour,
                        minute: start.minute,
                        offsetMinutes: -60
                    )
                    candidates.append(ScheduledNotificationSpec(
                        identifier: "\(keyPrefix)_1h",
                        title: "\(item.courseName) in 1 Hour ⏳",
                        body: "\(item.type) starts at \(item.startTime) in Room \(item.room).",
                        soundKey: soundKey,
                        trigger: .weekly(
                            weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: shifted.isoDay),
                            hour: shifted.hour,
                            minute: shifted.minute
                        ),
                        priorityRank: 3,
                        userInfo: [:]
                    ))
                }

                if settings.notifyAfterLectureEnd {
                    candidates.append(ScheduledNotificationSpec(
                        identifier: "\(keyPrefix)_checkin",
                        title: "How was \(item.courseName)? ✨",
                        body: "Your \(item.type.lowercased()) just finished (\(item.endTime)). Tap to check in & jot a quick takeaway!",
                        soundKey: soundKey,
                        trigger: .weekly(
                            weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: item.dayOfWeek),
                            hour: end.hour,
                            minute: end.minute
                        ),
                        priorityRank: 4,
                        userInfo: [
                            "checkin_course_code": item.courseCode,
                            "checkin_course_name": item.courseName,
                            "checkin_session_type": item.type
                        ]
                    ))
                }
            }

            // Coalesce Day Morning and Previous Evening into 1 smart summary per academic day (max 6+6=12 slots instead of 60+)
            let groupedByDay = Dictionary(grouping: enabledClasses) { $0.dayOfWeek }
            for isoDay in groupedByDay.keys.sorted() {
                guard let dayClasses = groupedByDay[isoDay]?.sorted(by: { $0.startTime < $1.startTime }),
                      let first = dayClasses.first else { continue }

                if settings.notifyDayMorning {
                    let morn = ScheduleStateHelper.parseTimeComponents(settings.dayMorningTime)
                    let extra = dayClasses.count > 1 ? " (+ \(dayClasses.count - 1) more today)" : ""
                    candidates.append(ScheduledNotificationSpec(
                        identifier: "day_morn_\(isoDay)",
                        title: "Good Morning! \(dayClasses.count) class\(dayClasses.count == 1 ? "" : "es") today 🌅",
                        body: "First up: \(first.courseName) at \(first.startTime) in \(first.room)\(extra).",
                        soundKey: settings.lectureSoundKey,
                        trigger: .weekly(
                            weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: isoDay),
                            hour: morn.hour,
                            minute: morn.minute
                        ),
                        priorityRank: 3,
                        userInfo: [:]
                    ))
                }

                if settings.notifyPreviousEvening {
                    let eve = ScheduleStateHelper.parseTimeComponents(settings.previousEveningTime)
                    let prevIsoDay = ((isoDay - 2 + 7) % 7) + 1
                    candidates.append(ScheduledNotificationSpec(
                        identifier: "prev_eve_\(isoDay)",
                        title: "Tomorrow (\(ScheduleStateHelper.shortDayName(for: isoDay))): \(first.courseName) 📚",
                        body: "\(dayClasses.count) session\(dayClasses.count == 1 ? "" : "s") starting at \(first.startTime) in \(first.room). Review your checklist!",
                        soundKey: settings.lectureSoundKey,
                        trigger: .weekly(
                            weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: prevIsoDay),
                            hour: eve.hour,
                            minute: eve.minute
                        ),
                        priorityRank: 4,
                        userInfo: [:]
                    ))
                }
            }
        }

        // Daily / Weekly Routines
        for routine in routines where !routine.isDeleted {
            let start = ScheduleStateHelper.parseTimeComponents(routine.startTime)
            let trigger: ScheduledNotificationSpec.TriggerKind = routine.dayOfWeek == 0
                ? .daily(hour: start.hour, minute: start.minute)
                : .weekly(
                    weekday: ScheduleStateHelper.appleWeekday(fromIsoDay: routine.dayOfWeek),
                    hour: start.hour,
                    minute: start.minute
                )
            candidates.append(ScheduledNotificationSpec(
                identifier: "routine_\(routine.syncId)",
                title: "\(routine.title) ⏰",
                body: "\(routine.category) window (\(routine.startTime) – \(routine.endTime)). Stay consistent!",
                soundKey: routine.soundKey,
                trigger: trigger,
                priorityRank: 1,
                userInfo: [:]
            ))
        }

        // One-shot upcoming Reminders
        for reminder in reminders where !reminder.isCompleted && reminder.dueDate > now {
            candidates.append(ScheduledNotificationSpec(
                identifier: "reminder_\(reminder.id.uuidString)",
                title: "Reminder: \(reminder.title) ⏰",
                body: reminder.details.isEmpty ? "Due now (\(reminder.category))" : reminder.details,
                soundKey: reminder.soundKey,
                trigger: .oneShot(date: reminder.dueDate),
                priorityRank: 1,
                userInfo: [:]
            ))
        }

        let sorted = candidates.sorted { lhs, rhs in
            if lhs.priorityRank != rhs.priorityRank {
                return lhs.priorityRank < rhs.priorityRank
            }
            return lhs.identifier < rhs.identifier
        }
        return Array(sorted.prefix(maxPendingNotificationBudget))
    }

    static func rescheduleAll(
        timetables: [TimetableSession],
        routines: [RoutineItem],
        reminders: [ReminderTask],
        settings: AcademicNotificationSettings,
        bundle: Bundle = .main
    ) async {
        registerCategories()
        let center = UNUserNotificationCenter.current()
        center.removeAllPendingNotificationRequests()

        let specs = buildNotificationPlan(
            timetables: timetables,
            routines: routines,
            reminders: reminders,
            settings: settings
        )

        for spec in specs {
            let content = UNMutableNotificationContent()
            content.title = spec.title
            content.body = spec.body
            content.sound = resolveSound(key: spec.soundKey, bundle: bundle)
            content.userInfo = spec.userInfo
            if spec.userInfo["checkin_course_name"] != nil {
                content.categoryIdentifier = checkInCategoryIdentifier
            }

            let trigger: UNNotificationTrigger
            switch spec.trigger {
            case .weekly(let weekday, let hour, let minute):
                var comps = DateComponents()
                comps.weekday = weekday
                comps.hour = hour
                comps.minute = minute
                trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: true)
            case .daily(let hour, let minute):
                var comps = DateComponents()
                comps.hour = hour
                comps.minute = minute
                trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: true)
            case .oneShot(let date):
                let comps = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: date)
                trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: false)
            }

            let request = UNNotificationRequest(identifier: spec.identifier, content: content, trigger: trigger)
            try? await center.add(request)
        }
    }

    static func showImmediateNotification(
        id: String,
        title: String,
        body: String,
        soundKey: String = "sound_cute_notification",
        bundle: Bundle = .main
    ) async {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = resolveSound(key: soundKey, bundle: bundle)
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 1, repeats: false)
        let request = UNNotificationRequest(identifier: id, content: content, trigger: trigger)
        try? await UNUserNotificationCenter.current().add(request)
    }

    private static func resolveSound(key: String, bundle: Bundle) -> UNNotificationSound {
        if !key.isEmpty, bundle.url(forResource: key, withExtension: "wav") != nil {
            return UNNotificationSound(named: UNNotificationSoundName("\(key).wav"))
        }
        return .default
    }
}
