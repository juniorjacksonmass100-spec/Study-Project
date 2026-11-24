import Foundation

enum BundledCatalogLoader {
    struct CatalogJSON: Codable {
        let version: Int
        let university: String
        let semester: String
        let programs: [RawProgram]
        let entries: [RawEntry]
    }

    struct RawProgram: Codable {
        let university: String?
        let campus: String?
        let course: String
        let courseName: String
        let yearLevel: Int
        let stream: String
        let streamLabel: String?
        let groups: [String]
    }

    struct RawEntry: Codable {
        let stream: String
        let groupName: String
        let dayOfWeek: Int
        let startTime: String
        let endTime: String
        let type: String
        let courseCode: String
        let courseName: String
        let room: String
        let lecturer: String
        let colorHex: String?
    }

    private static let lock = NSLock()
    private static var cachedPrograms: [ProgramInfo]?
    private static var cachedEntries: [RawEntry]?
    private static var cachedCatalogVersion: Int = 9

    static func universityFullName(for code: String) -> String {
        switch code.trimmingCharacters(in: .whitespacesAndNewlines).uppercased() {
        case "IFM": return "Institute of Finance Management"
        case "DIT": return "Dar es Salaam Institute of Technology"
        case "DMI": return "Dar es Salaam Maritime Institute"
        case "SFUCHAS": return "St. Francis University College of Health and Allied Sciences"
        case "NIT": return "National Institute of Transport"
        case "UDOM": return "The University of Dodoma"
        case "ARU", "ARDHI", "ARDHI UNIVERSITY": return "Ardhi University"
        default: return code.trimmingCharacters(in: .whitespacesAndNewlines)
        }
    }

    static func normalizeLegacyStream(_ stream: String) -> String {
        let trimmed = stream.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.caseInsensitiveCompare("CE 2") == .orderedSame ? "CE 2B" : trimmed
    }

    static func ensureLoaded(bundle: Bundle = .main) {
        lock.lock()
        defer { lock.unlock() }
        if cachedPrograms != nil && cachedEntries != nil { return }

        guard let url = bundle.url(forResource: "ifm_timetables_catalog", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let decoded = try? JSONDecoder().decode(CatalogJSON.self, from: data) else {
            cachedPrograms = []
            cachedEntries = []
            return
        }

        cachedCatalogVersion = decoded.version
        cachedPrograms = decoded.programs.map { raw in
            ProgramInfo(
                stream: raw.stream,
                university: raw.university ?? "IFM",
                campus: raw.campus ?? "Main Campus",
                course: raw.course,
                courseName: raw.courseName,
                yearLevel: raw.yearLevel,
                streamLabel: raw.streamLabel ?? "All Students",
                groups: raw.groups.isEmpty ? ["ALL"] : raw.groups,
                isActive: true
            )
        }
        cachedEntries = decoded.entries
    }

    static func catalogVersion(bundle: Bundle = .main) -> Int {
        ensureLoaded(bundle: bundle)
        return cachedCatalogVersion
    }

    static func programs(bundle: Bundle = .main) -> [ProgramInfo] {
        ensureLoaded(bundle: bundle)
        return cachedPrograms ?? []
    }

    static func timetable(for stream: String, groupName: String, bundle: Bundle = .main) -> [TimetableSession] {
        ensureLoaded(bundle: bundle)
        let resolvedStream = normalizeLegacyStream(stream)
        return (cachedEntries ?? [])
            .filter { entry in
                entry.stream == resolvedStream &&
                (entry.groupName == "ALL" || groupName == "ALL" || entry.groupName == groupName)
            }
            .sorted {
                if $0.dayOfWeek != $1.dayOfWeek { return $0.dayOfWeek < $1.dayOfWeek }
                return $0.startTime < $1.startTime
            }
            .map { entry in
                TimetableSession(
                    stream: entry.stream,
                    groupName: entry.groupName,
                    dayOfWeek: entry.dayOfWeek,
                    startTime: entry.startTime,
                    endTime: entry.endTime,
                    type: entry.type,
                    courseCode: entry.courseCode,
                    courseName: entry.courseName,
                    room: entry.room,
                    lecturer: entry.lecturer,
                    colorHex: entry.colorHex ?? "#6C5CE7",
                    isEnabled: true,
                    isOfficialSynced: true
                )
            }
    }

    static func sessionCount(for stream: String, groupName: String, bundle: Bundle = .main) -> Int {
        timetable(for: stream, groupName: groupName, bundle: bundle).count
    }

    static func resolveSelection(from programs: [ProgramInfo], profile: UserProfile) -> ProgramSelection {
        let normalizedStream = normalizeLegacyStream(profile.stream)
        if let exact = programs.first(where: { $0.stream == normalizedStream }) {
            let validGroups = exact.normalizedGroups
            let chosenGroup = validGroups.contains(profile.groupName) ? profile.groupName : (validGroups.first ?? "ALL")
            return ProgramSelection(
                university: exact.university,
                campus: exact.campus,
                course: exact.course,
                yearLevel: exact.yearLevel,
                stream: exact.stream,
                groupName: chosenGroup
            )
        }
        if let fallback = programs.first {
            return ProgramSelection(
                university: fallback.university,
                campus: fallback.campus,
                course: fallback.course,
                yearLevel: fallback.yearLevel,
                stream: fallback.stream,
                groupName: fallback.normalizedGroups.first ?? "ALL"
            )
        }
        return ProgramSelection(
            university: profile.university.isEmpty ? "IFM" : profile.university,
            campus: profile.campus.isEmpty ? "Main Campus" : profile.campus,
            course: profile.course.isEmpty ? "BEF" : profile.course,
            yearLevel: min(max(profile.yearLevel, 1), 4),
            stream: profile.stream.isEmpty ? "BEF 2A" : profile.stream,
            groupName: profile.groupName.isEmpty ? "G1" : profile.groupName
        )
    }
}
