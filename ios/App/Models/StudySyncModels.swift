import Foundation

struct ProgramInfo: Codable, Identifiable, Hashable, Sendable {
    var id: String { stream }
    let stream: String
    let university: String
    let campus: String
    let course: String
    let courseName: String
    let yearLevel: Int
    let streamLabel: String
    let groups: [String]
    var isActive: Bool = true

    var normalizedGroups: [String] {
        let cleaned = groups.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
        return cleaned.isEmpty ? ["ALL"] : cleaned
    }
}

struct TimetableSession: Codable, Identifiable, Hashable, Sendable {
    var id: UUID = UUID()
    var stream: String
    var groupName: String
    var dayOfWeek: Int // 1 = Monday ... 7 = Sunday
    var startTime: String // "HH:mm"
    var endTime: String   // "HH:mm"
    var type: String      // "Lecture", "Tutorial", "Practical Lab", "Self Study"
    var courseCode: String
    var courseName: String
    var room: String
    var lecturer: String
    var colorHex: String
    var isEnabled: Bool = true
    var isOfficialSynced: Bool = true
}

struct PreparationChecklistItem: Codable, Identifiable, Hashable, Sendable {
    var id: UUID = UUID()
    var courseCode: String
    var title: String
    var category: String // "Equipment", "Reading", "Notes", "Exercise"
    var isCompleted: Bool = false
}

struct RoutineItem: Codable, Identifiable, Hashable, Sendable {
    var id: UUID = UUID()
    var title: String
    var category: String
    var dayOfWeek: Int = 0 // 0 = Every day, 1..7 = Mon..Sun
    var startTime: String
    var endTime: String
    var isCompleted: Bool = false
    var priority: String = "MEDIUM"
    var soundKey: String = "sound_morning_chime"
    var syncId: String = UUID().uuidString
    var isDeleted: Bool = false
    var pendingSync: Bool = true
    var updatedAtMillis: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
}

struct ReminderTask: Codable, Identifiable, Hashable, Sendable {
    var id: UUID = UUID()
    var title: String
    var details: String = ""
    var category: String = "Assignment"
    var dueDate: Date
    var priority: String = "HIGH"
    var isCompleted: Bool = false
    var soundKey: String = "sound_cute_notification"
}

struct AcademicNotificationSettings: Codable, Hashable, Sendable {
    var autoAcademicNotificationsEnabled: Bool = true
    var notifyPreviousEvening: Bool = true
    var previousEveningTime: String = "19:00"
    var notifyDayMorning: Bool = true
    var dayMorningTime: String = "07:00"
    var notifyOneHourBefore: Bool = true
    var notifyThirtyMinBefore: Bool = true
    var notifyAtStartTime: Bool = true
    var notifyAfterLectureEnd: Bool = true
    var lectureSoundKey: String = "sound_gentle_bell"
    var tutorialSoundKey: String = "sound_soft_piano"
    var assignmentSoundKey: String = "sound_cute_notification"
    var personalSoundKey: String = "sound_calm_melody"
}

struct LectureCheckIn: Codable, Identifiable, Hashable, Sendable {
    var id: UUID = UUID()
    var stream: String
    var courseCode: String
    var courseName: String
    var sessionType: String
    var rating: String // "Great", "Okay", "Tough"
    var note: String
    var createdAt: Date = Date()
}

struct AnnouncementItem: Codable, Identifiable, Hashable, Sendable {
    let id: String
    let title: String
    let message: String
    let priority: String // "URGENT", "NORMAL"
    let targetUniversity: String
    let targetStream: String
    let createdAtMillis: Int64
    let expiresAtMillis: Int64
    var isActive: Bool = true
    var isRead: Bool = false

    func matches(university: String, stream: String) -> Bool {
        let uniOk = targetUniversity.caseInsensitiveCompare("ALL") == .orderedSame ||
            targetUniversity.caseInsensitiveCompare(university) == .orderedSame
        let streamOk = targetStream.caseInsensitiveCompare("ALL") == .orderedSame ||
            targetStream.caseInsensitiveCompare(stream) == .orderedSame
        return uniOk && streamOk
    }
}

struct UserProfile: Codable, Hashable, Sendable {
    var name: String = ""
    var email: String = ""
    var phoneNumber: String = ""
    var termsAcceptedAtMillis: Int64 = 0
    var university: String = "IFM"
    var campus: String = "Main Campus"
    var course: String = "BEF"
    var yearLevel: Int = 2
    var stream: String = "BEF 2A"
    var groupName: String = "G1"
    var authUserId: String = ""
    var role: String = "student"
    var lastSyncedVersion: Int = 0
    var isLoggedIn: Bool = false
    var isOnboarded: Bool = false
    var themeMode: String = "AUTO_TIME" // "AUTO_TIME", "PERMANENT_LIGHT", "PERMANENT_DARK"
    var defaultSoundKey: String = "sound_cute_notification"
    var lastSyncTimestamp: Date? = nil
}

struct CloudVersionInfo: Codable, Hashable, Sendable {
    let stream: String
    let version: Int
    let changeSummary: String
    let minAppVersion: Int
    let latestAppVersion: Int
    let updateUrl: String
}

struct ProgramSelection: Hashable, Sendable {
    var university: String
    var campus: String
    var course: String
    var yearLevel: Int
    var stream: String
    var groupName: String

    static let empty = ProgramSelection(
        university: "",
        campus: "",
        course: "",
        yearLevel: 1,
        stream: "",
        groupName: ""
    )
}

enum HeroScheduleState: Equatable, Sendable {
    case upcomingOrActive(item: TimetableSession, isLiveNow: Bool)
    case allDoneForToday(completedTodayCount: Int, nextScheduledDayName: String?, nextDayFirstClass: TimetableSession?)
    case noClassesToday(nextScheduledDayName: String?, nextDayFirstClass: TimetableSession?)
}

enum SoundCatalog {
    struct SoundInfo: Identifiable, Hashable, Sendable {
        var id: String { key }
        let key: String
        let displayName: String
        let description: String
        var fileNameWithExtension: String { "\(key).wav" }
    }

    static let builtInSounds: [SoundInfo] = [
        SoundInfo(key: "sound_soft_piano", displayName: "Soft Piano", description: "Gentle piano chord with warm resonance"),
        SoundInfo(key: "sound_gentle_bell", displayName: "Gentle Bell", description: "Clear harmonic bell chime"),
        SoundInfo(key: "sound_morning_chime", displayName: "Morning Chime", description: "Bright uplifting morning triad arpeggio"),
        SoundInfo(key: "sound_cute_notification", displayName: "Cute Notification", description: "Playful two-tone reminder pop"),
        SoundInfo(key: "sound_digital_reminder", displayName: "Digital Reminder", description: "Crisp modern electronic prompt"),
        SoundInfo(key: "sound_calm_melody", displayName: "Calm Melody", description: "Peaceful pentatonic soothing tone"),
        SoundInfo(key: "sound_classic_alarm", displayName: "Classic Alarm", description: "Rhythmic distinct reminder alert"),
        SoundInfo(key: "sound_wake_up_melody", displayName: "Wake-Up Melody", description: "Soothing multi-harmonic wake up arpeggio")
    ]
}

enum AppConstants {
    static let bundleIdentifier = "com.aistudio.studysync.kpmxra"
    static let backgroundTaskIdentifier = "com.aistudio.studysync.kpmxra.timetableSync"
    static let developerPhoneDisplay = "0695 119 136"
    static let developerWhatsAppE164 = "255695119136"
    static let appVersionName = (Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String) ?? "1.8"
    static let appBuildCode = (Bundle.main.infoDictionary?["CFBundleVersion"] as? String) ?? "9"
}
