import Foundation

struct PersistedAppState: Codable, Sendable {
    var profile: UserProfile = UserProfile()
    var programs: [ProgramInfo] = []
    var timetables: [TimetableSession] = []
    var preparations: [PreparationChecklistItem] = []
    var routines: [RoutineItem] = []
    var reminders: [ReminderTask] = []
    var settings: AcademicNotificationSettings = AcademicNotificationSettings()
    var announcements: [AnnouncementItem] = []
    var lectureCheckIns: [LectureCheckIn] = []
}

final class LocalDataStore: @unchecked Sendable {
    static let shared = LocalDataStore()

    private let fileURL: URL
    private let queue = DispatchQueue(label: "com.aistudio.studysync.localstore", attributes: .concurrent)

    init(directoryURL: URL? = nil) {
        let baseDir: URL
        if let custom = directoryURL {
            baseDir = custom
        } else {
            let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
                ?? FileManager.default.temporaryDirectory
            baseDir = appSupport.appendingPathComponent("StudySyncData", isDirectory: true)
        }
        try? FileManager.default.createDirectory(at: baseDir, withIntermediateDirectories: true)
        self.fileURL = baseDir.appendingPathComponent("studysync_state_v1.json")
    }

    func loadState() -> PersistedAppState {
        queue.sync {
            guard let data = try? Data(contentsOf: fileURL) else {
                return PersistedAppState()
            }
            let decoder = JSONDecoder()
            decoder.dateDecodingStrategy = .iso8601
            return (try? decoder.decode(PersistedAppState.self, from: data)) ?? PersistedAppState()
        }
    }

    func saveState(_ state: PersistedAppState) {
        queue.async(flags: .barrier) { [fileURL] in
            let encoder = JSONEncoder()
            encoder.dateEncodingStrategy = .iso8601
            encoder.outputFormatting = [.prettyPrinted]
            guard let data = try? encoder.encode(state) else { return }
            try? data.write(to: fileURL, options: [.atomic])
        }
    }

    func saveStateSynchronously(_ state: PersistedAppState) {
        queue.sync(flags: .barrier) {
            let encoder = JSONEncoder()
            encoder.dateEncodingStrategy = .iso8601
            encoder.outputFormatting = [.prettyPrinted]
            guard let data = try? encoder.encode(state) else { return }
            try? data.write(to: fileURL, options: [.atomic])
        }
    }
}
