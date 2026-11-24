import XCTest
@testable import StudySync

final class StudySyncTests: XCTestCase {

    func testPhoneNormalizationAndAuthEmail() {
        XCTAssertEqual(PhoneAuthHelper.normalizePhoneNumber("0712 345 678"), "+255712345678")
        XCTAssertEqual(PhoneAuthHelper.normalizePhoneNumber("+255712345678"), "+255712345678")
        XCTAssertEqual(PhoneAuthHelper.normalizePhoneNumber("712345678"), "+255712345678")
        XCTAssertEqual(PhoneAuthHelper.toAuthEmail("+255712345678"), "p_255712345678@phone.studysync.app")

        if case .email(let resolved) = PhoneAuthHelper.resolveSignInIdentifier("User@Example.com") {
            XCTAssertEqual(resolved, "user@example.com")
        } else {
            XCTFail("Expected valid email resolution")
        }

        if case .invalid = PhoneAuthHelper.resolveSignInIdentifier("123") {
            // Expected invalid
        } else {
            XCTFail("Expected short phone number to be invalid")
        }
    }

    func testBundledCatalogMatches281ProgrammesAndCleanFixes() {
        let programs = BundledCatalogLoader.programs()
        XCTAssertEqual(programs.count, 281)
        XCTAssertTrue(programs.contains { $0.university == "IFM" && $0.stream == "BSc SP 1B" })
        XCTAssertTrue(programs.contains { $0.university == "UDOM" && $0.stream == "ME2" })
        XCTAssertTrue(programs.contains { $0.university == "UDOM" && $0.stream == "MPE2" })
        XCTAssertTrue(programs.contains { $0.university == "Ardhi University" && $0.stream == "LMV 2" })
        XCTAssertEqual(BundledCatalogLoader.universityFullName(for: "ARU"), "Ardhi University")

        // Verify v8 DraftTHREE fixes match Android catalog
        let sp1b = BundledCatalogLoader.timetable(for: "BSc SP 1B", groupName: "G2")
        XCTAssertTrue(sp1b.contains { $0.dayOfWeek == 5 && $0.startTime == "08:00" && $0.courseCode == "SPU 07102" })
        XCTAssertFalse(sp1b.contains { $0.dayOfWeek == 5 && $0.startTime == "08:00" && $0.courseCode == "EFU 07102" })

        let bit1c = BundledCatalogLoader.timetable(for: "BIT 1C", groupName: "G3")
        XCTAssertTrue(bit1c.contains { $0.dayOfWeek == 5 && $0.startTime == "15:00" && $0.courseCode == "ITU 07104" && $0.lecturer.isEmpty })

        let as2G1 = BundledCatalogLoader.timetable(for: "BSc AS 2", groupName: "G1")
        XCTAssertTrue(as2G1.contains { $0.courseCode == "ASU 07313" })
        XCTAssertFalse(as2G1.contains { $0.courseCode == "ASU 07315" })

        let as2G2 = BundledCatalogLoader.timetable(for: "BSc AS 2", groupName: "G2")
        XCTAssertTrue(as2G2.contains { $0.courseCode == "ASU 07315" })
        XCTAssertFalse(as2G2.contains { $0.courseCode == "ASU 07313" })

        // Verify Ardhi LMV 2, IFM BAIT 2 module names, and NIT HDBA Monday 14:00-15:00 fix
        let lmv2 = BundledCatalogLoader.timetable(for: "LMV 2", groupName: "ALL")
        XCTAssertEqual(lmv2.count, 16)
        XCTAssertTrue(lmv2.contains { $0.dayOfWeek == 1 && $0.startTime == "07:00" && $0.courseCode == "LM 262" })

        let bait2a = BundledCatalogLoader.timetable(for: "BAIT 2A", groupName: "G1")
        XCTAssertTrue(bait2a.contains { $0.courseCode == "AFU 07304" && $0.courseName == "Intermediate Financial Accounting" })
        XCTAssertTrue(bait2a.contains { $0.courseCode == "ITU 07305" && $0.courseName == "Database Principles" })

        let hdba2a = BundledCatalogLoader.timetable(for: "HDBA II STREAM A (227)", groupName: "ALL")
        XCTAssertTrue(hdba2a.contains { $0.dayOfWeek == 1 && $0.courseCode == "BAU 07318" && $0.startTime == "14:00" && $0.endTime == "15:00" })
    }

    func testHeroScheduleStateNeverLoopsAfterLastClass() {
        let sessions = [
            TimetableSession(stream: "BEF 2A", groupName: "G1", dayOfWeek: 1, startTime: "08:00", endTime: "10:00", type: "Lecture", courseCode: "C1", courseName: "Class 1", room: "R1", lecturer: "Dr A", colorHex: "#6C5CE7"),
            TimetableSession(stream: "BEF 2A", groupName: "G1", dayOfWeek: 1, startTime: "14:00", endTime: "16:00", type: "Tutorial", courseCode: "C2", courseName: "Class 2", room: "R2", lecturer: "Dr B", colorHex: "#00B894"),
            TimetableSession(stream: "BEF 2A", groupName: "G1", dayOfWeek: 2, startTime: "09:00", endTime: "11:00", type: "Lecture", courseCode: "C3", courseName: "Tomorrow Class", room: "R3", lecturer: "Dr C", colorHex: "#0984E3")
        ]

        // Live during Class 1
        if case .upcomingOrActive(let item, let isLive) = ScheduleStateHelper.computeHeroState(allTimetables: sessions, currentDayOfWeek: 1, currentTimeStr: "09:15") {
            XCTAssertEqual(item.courseCode, "C1")
            XCTAssertTrue(isLive)
        } else {
            XCTFail("Expected live class")
        }

        // After all Monday classes finished at 18:30 -> AllDoneForToday pointing to Tomorrow
        if case .allDoneForToday(let count, let nextDay, let nextClass) = ScheduleStateHelper.computeHeroState(allTimetables: sessions, currentDayOfWeek: 1, currentTimeStr: "18:30") {
            XCTAssertEqual(count, 2)
            XCTAssertEqual(nextDay, "Tomorrow")
            XCTAssertEqual(nextClass?.courseCode, "C3")
        } else {
            XCTFail("Expected allDoneForToday without looping")
        }
    }

    func testNotificationSchedulerRespectsIOS64SlotCeilingAndDayWrap() {
        let wrapped = ScheduleStateHelper.shiftedDayAndTime(isoDay: 1, hour: 0, minute: 15, offsetMinutes: -30)
        XCTAssertEqual(wrapped.isoDay, 7)
        XCTAssertEqual(wrapped.hour, 23)
        XCTAssertEqual(wrapped.minute, 45)

        // Generate 25 heavy weekly sessions + 10 routines + 10 upcoming reminders
        let sessions = (0..<25).map { idx in
            TimetableSession(
                stream: "ME2",
                groupName: "ALL",
                dayOfWeek: (idx % 6) + 1,
                startTime: String(format: "%02d:00", 8 + (idx % 8)),
                endTime: String(format: "%02d:00", 10 + (idx % 8)),
                type: "Lecture",
                courseCode: "MOD \(idx)",
                courseName: "Module \(idx)",
                room: "Hall \(idx)",
                lecturer: "Prof \(idx)",
                colorHex: "#6C5CE7"
            )
        }
        let routines = (0..<10).map { idx in
            RoutineItem(title: "Routine \(idx)", category: "Study", dayOfWeek: 0, startTime: "06:00", endTime: "06:30")
        }
        let reminders = (0..<10).map { idx in
            ReminderTask(title: "Task \(idx)", dueDate: Date().addingTimeInterval(Double(idx + 1) * 3600))
        }

        let plan = NotificationScheduler.buildNotificationPlan(
            timetables: sessions,
            routines: routines,
            reminders: reminders,
            settings: AcademicNotificationSettings()
        )
        XCTAssertLessThanOrEqual(plan.count, NotificationScheduler.maxPendingNotificationBudget)
        XCTAssertGreaterThan(plan.count, 30)
    }

    func testAllBuiltInWavSoundsExistInBundle() {
        for sound in SoundCatalog.builtInSounds {
            XCTAssertNotNil(Bundle.main.url(forResource: sound.key, withExtension: "wav"), "Missing sound \(sound.key).wav")
        }
    }
}
