import Foundation

enum SupabaseConfig {
    static var baseURL: String {
        let raw = (Bundle.main.infoDictionary?["SUPABASE_URL"] as? String) ?? ""
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.hasPrefix("$(") { return "" }
        return trimmed.hasSuffix("/") ? String(trimmed.dropLast()) : trimmed
    }

    static var anonKey: String {
        let raw = (Bundle.main.infoDictionary?["SUPABASE_ANON_KEY"] as? String) ?? ""
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.hasPrefix("$(") { return "" }
        return trimmed
    }

    static var isConfigured: Bool {
        baseURL.hasPrefix("https://") &&
        !baseURL.contains("YOUR_PROJECT_REF") &&
        !anonKey.isEmpty &&
        !anonKey.contains("YOUR_SUPABASE_ANON_KEY")
    }
}

struct CloudUserProfile: Sendable {
    let userId: String
    let email: String
    let phoneNumber: String
    let termsAcceptedAtMillis: Int64
    let fullName: String
    let university: String
    let campus: String
    let course: String
    let yearLevel: Int
    let stream: String
    let groupName: String
    let role: String
    let accessToken: String
    let refreshToken: String
}

struct CloudRoutineRow: Sendable {
    let id: String
    let title: String
    let category: String
    let dayOfWeek: Int
    let startTime: String
    let endTime: String
    let priority: String
    let soundKey: String
    let isCompleted: Bool
    let isDeleted: Bool
    let updatedAtMillis: Int64

    func toRoutineItem(existingId: UUID = UUID()) -> RoutineItem {
        RoutineItem(
            id: existingId,
            title: title,
            category: category,
            dayOfWeek: dayOfWeek,
            startTime: startTime,
            endTime: endTime,
            isCompleted: isCompleted,
            priority: priority,
            soundKey: soundKey,
            syncId: id,
            isDeleted: isDeleted,
            pendingSync: false,
            updatedAtMillis: updatedAtMillis
        )
    }
}

enum CloudAuthResult: Sendable {
    case success(CloudUserProfile)
    case confirmationRequired(String)
    case error(String)
}

final class SupabaseClient: @unchecked Sendable {
    static let shared = SupabaseClient()

    private let session: URLSession

    init(session: URLSession? = nil) {
        if let session {
            self.session = session
        } else {
            let config = URLSessionConfiguration.default
            config.timeoutIntervalForRequest = 15
            config.timeoutIntervalForResource = 25
            self.session = URLSession(configuration: config)
        }
    }

    func signUpWithPhone(
        phoneNumber: String,
        password: String,
        fullName: String,
        termsAcceptedAtMillis: Int64,
        university: String,
        campus: String,
        course: String,
        yearLevel: Int,
        stream: String,
        groupName: String
    ) async -> CloudAuthResult {
        guard SupabaseConfig.isConfigured else {
            return .error("Cloud sync service is not configured yet. Set SUPABASE_URL and SUPABASE_ANON_KEY in GitHub Secrets.")
        }
        guard let normalizedPhone = PhoneAuthHelper.normalizePhoneNumber(phoneNumber) else {
            return .error("Please enter a valid phone number (e.g. 0712 345 678 or +255712345678).")
        }
        let authEmail = PhoneAuthHelper.toAuthEmail(normalizedPhone)
        guard let url = URL(string: "\(SupabaseConfig.baseURL)/auth/v1/signup") else {
            return .error("Invalid backend URL configuration.")
        }

        let payload: [String: Any] = [
            "email": authEmail,
            "password": password,
            "data": [
                "full_name": fullName.trimmingCharacters(in: .whitespacesAndNewlines),
                "phone_number": normalizedPhone,
                "terms_accepted_at_millis": termsAcceptedAtMillis,
                "university": university,
                "campus": campus,
                "course": course,
                "year_level": yearLevel,
                "stream": stream,
                "group_name": groupName
            ]
        ]

        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: payload)

        do {
            let (data, response) = try await session.data(for: req)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 500
            guard (200...299).contains(status) else {
                let msg = parseFriendlyError(data: data, fallback: "Could not create account. Check your phone number and password.", isPhoneFlow: true)
                return .error(msg)
            }
            guard let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
                return .error("Unexpected response from server.")
            }

            let accessToken = (json["access_token"] as? String) ?? ""
            let refreshToken = (json["refresh_token"] as? String) ?? ""
            let userObj = (json["user"] as? [String: Any]) ?? json
            let userId = (userObj["id"] as? String) ?? ""

            if accessToken.isEmpty || userId.isEmpty {
                return .confirmationRequired("Account created for \(normalizedPhone)! If sign-in asks for verification, ensure the phone auto-confirm SQL trigger is applied.")
            }

            _ = await upsertProfile(
                accessToken: accessToken,
                userId: userId,
                fullName: fullName.trimmingCharacters(in: .whitespacesAndNewlines),
                university: university,
                campus: campus,
                course: course,
                yearLevel: yearLevel,
                stream: stream,
                groupName: groupName,
                phoneNumber: normalizedPhone,
                termsAcceptedAtMillis: termsAcceptedAtMillis
            )

            return .success(CloudUserProfile(
                userId: userId,
                email: "",
                phoneNumber: normalizedPhone,
                termsAcceptedAtMillis: termsAcceptedAtMillis,
                fullName: fullName.trimmingCharacters(in: .whitespacesAndNewlines),
                university: university,
                campus: campus,
                course: course,
                yearLevel: yearLevel,
                stream: stream,
                groupName: groupName,
                role: "student",
                accessToken: accessToken,
                refreshToken: refreshToken
            ))
        } catch {
            return .error("Connection failed. Please check your internet and try again.")
        }
    }

    func signIn(identifier: String, password: String) async -> CloudAuthResult {
        guard SupabaseConfig.isConfigured else {
            return .error("Cloud sync service is not configured yet. Set SUPABASE_URL and SUPABASE_ANON_KEY in GitHub Secrets.")
        }
        let resolved = PhoneAuthHelper.resolveSignInIdentifier(identifier)
        let authEmail: String
        let isPhoneLogin: Bool
        let displayEmail: String
        let fallbackPhone: String

        switch resolved {
        case .email(let email):
            authEmail = email
            isPhoneLogin = false
            displayEmail = email
            fallbackPhone = ""
        case .phone(let e164, let synthetic):
            authEmail = synthetic
            isPhoneLogin = true
            displayEmail = ""
            fallbackPhone = e164
        case .invalid(let reason):
            return .error(reason)
        }

        guard let url = URL(string: "\(SupabaseConfig.baseURL)/auth/v1/token?grant_type=password") else {
            return .error("Invalid backend URL configuration.")
        }

        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["email": authEmail, "password": password])

        do {
            let (data, response) = try await session.data(for: req)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 500
            guard (200...299).contains(status) else {
                let msg = parseFriendlyError(data: data, fallback: "Incorrect phone number/email or password.", isPhoneFlow: isPhoneLogin)
                return .error(msg)
            }
            guard let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
                return .error("Unexpected server response.")
            }

            let accessToken = (json["access_token"] as? String) ?? ""
            let refreshToken = (json["refresh_token"] as? String) ?? ""
            let userObj = json["user"] as? [String: Any]
            let userId = (userObj?["id"] as? String) ?? ""
            let metadata = userObj?["user_metadata"] as? [String: Any]

            let fallbackName = (metadata?["full_name"] as? String) ?? "Student"
            let metaPhoneRaw = (metadata?["phone_number"] as? String) ?? fallbackPhone
            let metaPhone = metaPhoneRaw.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? fallbackPhone : metaPhoneRaw
            let metaTerms = int64Value(metadata?["terms_accepted_at_millis"])
            let fallbackUni = (metadata?["university"] as? String) ?? "IFM"
            let fallbackCampus = (metadata?["campus"] as? String) ?? "Main Campus"
            let fallbackStream = (metadata?["stream"] as? String) ?? "BEF 2A"
            let fallbackCourse = (metadata?["course"] as? String) ?? inferCourseFromStream(fallbackStream)
            let fallbackYear = intValue(metadata?["year_level"]) ?? inferYearFromStream(fallbackStream)
            let fallbackGroup = (metadata?["group_name"] as? String) ?? "G1"

            if let existing = await fetchProfile(accessToken: accessToken, userId: userId) {
                return .success(CloudUserProfile(
                    userId: existing.userId,
                    email: displayEmail,
                    phoneNumber: existing.phoneNumber.isEmpty ? metaPhone : existing.phoneNumber,
                    termsAcceptedAtMillis: max(existing.termsAcceptedAtMillis, metaTerms),
                    fullName: existing.fullName,
                    university: existing.university,
                    campus: existing.campus,
                    course: existing.course,
                    yearLevel: existing.yearLevel,
                    stream: existing.stream,
                    groupName: existing.groupName,
                    role: existing.role,
                    accessToken: accessToken,
                    refreshToken: refreshToken
                ))
            } else {
                _ = await upsertProfile(
                    accessToken: accessToken,
                    userId: userId,
                    fullName: fallbackName,
                    university: fallbackUni,
                    campus: fallbackCampus,
                    course: fallbackCourse,
                    yearLevel: fallbackYear,
                    stream: fallbackStream,
                    groupName: fallbackGroup,
                    phoneNumber: metaPhone,
                    termsAcceptedAtMillis: metaTerms
                )
                return .success(CloudUserProfile(
                    userId: userId,
                    email: displayEmail,
                    phoneNumber: metaPhone,
                    termsAcceptedAtMillis: metaTerms,
                    fullName: fallbackName,
                    university: fallbackUni,
                    campus: fallbackCampus,
                    course: fallbackCourse,
                    yearLevel: fallbackYear,
                    stream: fallbackStream,
                    groupName: fallbackGroup,
                    role: "student",
                    accessToken: accessToken,
                    refreshToken: refreshToken
                ))
            }
        } catch {
            return .error("Connection failed. Please check your internet and try again.")
        }
    }

    func refreshSession(refreshToken: String) async -> (accessToken: String, refreshToken: String)? {
        guard SupabaseConfig.isConfigured, !refreshToken.isEmpty,
              let url = URL(string: "\(SupabaseConfig.baseURL)/auth/v1/token?grant_type=refresh_token") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: ["refresh_token": refreshToken])

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
            return nil
        }
        let access = (json["access_token"] as? String) ?? ""
        let refresh = (json["refresh_token"] as? String) ?? refreshToken
        return access.isEmpty ? nil : (access, refresh)
    }

    func fetchProfile(accessToken: String, userId: String) async -> CloudUserProfile? {
        guard SupabaseConfig.isConfigured, !accessToken.isEmpty, !userId.isEmpty,
              let encUser = userId.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/profiles?id=eq.\(encUser)&select=*") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let arr = (try? JSONSerialization.jsonObject(with: data)) as? [[String: Any]],
              let obj = arr.first else {
            return nil
        }
        let streamVal = (obj["stream"] as? String) ?? "BEF 2A"
        let uniRaw = ((obj["university"] as? String) ?? "IFM").trimmingCharacters(in: .whitespacesAndNewlines)
        let campusRaw = ((obj["campus"] as? String) ?? "Main Campus").trimmingCharacters(in: .whitespacesAndNewlines)
        let courseRaw = ((obj["course"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        return CloudUserProfile(
            userId: userId,
            email: "",
            phoneNumber: (obj["phone_number"] as? String) ?? "",
            termsAcceptedAtMillis: int64Value(obj["terms_accepted_at_millis"]),
            fullName: (obj["full_name"] as? String) ?? "Student",
            university: uniRaw.isEmpty ? "IFM" : uniRaw,
            campus: campusRaw.isEmpty ? "Main Campus" : campusRaw,
            course: courseRaw.isEmpty ? inferCourseFromStream(streamVal) : courseRaw,
            yearLevel: intValue(obj["year_level"]) ?? inferYearFromStream(streamVal),
            stream: streamVal,
            groupName: (obj["group_name"] as? String) ?? "G1",
            role: (obj["role"] as? String) ?? "student",
            accessToken: accessToken,
            refreshToken: ""
        )
    }

    func upsertProfile(
        accessToken: String,
        userId: String,
        fullName: String,
        university: String,
        campus: String,
        course: String,
        yearLevel: Int,
        stream: String,
        groupName: String,
        phoneNumber: String = "",
        termsAcceptedAtMillis: Int64 = 0
    ) async -> Bool {
        guard SupabaseConfig.isConfigured, !accessToken.isEmpty, !userId.isEmpty,
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/profiles") else {
            return false
        }

        var fullPayload: [String: Any] = [
            "id": userId,
            "full_name": fullName,
            "university": university,
            "campus": campus,
            "course": course,
            "year_level": yearLevel,
            "stream": stream,
            "group_name": groupName
        ]
        if !phoneNumber.isEmpty { fullPayload["phone_number"] = phoneNumber }
        if termsAcceptedAtMillis > 0 { fullPayload["terms_accepted_at_millis"] = termsAcceptedAtMillis }

        if await postUpsert(url: url, accessToken: accessToken, payload: fullPayload) {
            return true
        }

        let v13Payload: [String: Any] = [
            "id": userId,
            "full_name": fullName,
            "university": university,
            "campus": campus,
            "course": course,
            "year_level": yearLevel,
            "stream": stream,
            "group_name": groupName
        ]
        return await postUpsert(url: url, accessToken: accessToken, payload: v13Payload)
    }

    func fetchProgramsCatalog(accessToken: String? = nil) async -> [ProgramInfo]? {
        guard SupabaseConfig.isConfigured,
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/programs?is_active=eq.true&order=university.asc,campus.asc,course.asc,year_level.asc,stream.asc") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        if let token = accessToken, !token.isEmpty {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let arr = (try? JSONSerialization.jsonObject(with: data)) as? [[String: Any]],
              !arr.isEmpty else {
            return nil
        }

        return arr.compactMap { obj in
            guard let stream = obj["stream"] as? String, !stream.isEmpty else { return nil }
            let course = (obj["course"] as? String) ?? "BEF"
            let groups = (obj["available_groups"] as? [String]) ?? ["ALL"]
            return ProgramInfo(
                stream: stream,
                university: (obj["university"] as? String) ?? "IFM",
                campus: (obj["campus"] as? String) ?? "Main Campus",
                course: course,
                courseName: (obj["course_name"] as? String) ?? course,
                yearLevel: intValue(obj["year_level"]) ?? 1,
                streamLabel: (obj["stream_label"] as? String) ?? "All Students",
                groups: groups.isEmpty ? ["ALL"] : groups,
                isActive: (obj["is_active"] as? Bool) ?? true
            )
        }
    }

    func fetchTimetableForStreamAndGroup(stream: String, groupName: String, accessToken: String? = nil) async -> [TimetableSession]? {
        guard SupabaseConfig.isConfigured,
              let encStream = urlQueryEncode(stream),
              let encGroup = urlQueryEncode(groupName) else {
            return nil
        }
        let groupFilter = (groupName == "ALL") ? "ALL" : "ALL,\(encGroup)"
        guard let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/timetables?stream=eq.\(encStream)&group_name=in.(\(groupFilter))&order=day_of_week.asc,start_time.asc") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        if let token = accessToken, !token.isEmpty {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let arr = (try? JSONSerialization.jsonObject(with: data)) as? [[String: Any]] else {
            return nil
        }

        return arr.map { obj in
            TimetableSession(
                stream: (obj["stream"] as? String) ?? stream,
                groupName: (obj["group_name"] as? String) ?? "ALL",
                dayOfWeek: intValue(obj["day_of_week"]) ?? 1,
                startTime: (obj["start_time"] as? String) ?? "09:00",
                endTime: (obj["end_time"] as? String) ?? "11:00",
                type: (obj["type"] as? String) ?? "Lecture",
                courseCode: (obj["course_code"] as? String) ?? "",
                courseName: (obj["course_name"] as? String) ?? "",
                room: (obj["room"] as? String) ?? "TBA",
                lecturer: (obj["lecturer"] as? String) ?? "",
                colorHex: (obj["color_hex"] as? String) ?? "#6C5CE7",
                isEnabled: true,
                isOfficialSynced: true
            )
        }
    }

    func fetchVersionInfo(stream: String, accessToken: String? = nil) async -> CloudVersionInfo? {
        guard SupabaseConfig.isConfigured,
              let encStream = urlQueryEncode(stream),
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/timetable_versions?stream=eq.\(encStream)&select=*") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        if let token = accessToken, !token.isEmpty {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let arr = (try? JSONSerialization.jsonObject(with: data)) as? [[String: Any]],
              let obj = arr.first else {
            return nil
        }

        return CloudVersionInfo(
            stream: (obj["stream"] as? String) ?? stream,
            version: intValue(obj["version"]) ?? 1,
            changeSummary: (obj["change_summary"] as? String) ?? "",
            minAppVersion: intValue(obj["min_app_version"]) ?? 1,
            latestAppVersion: intValue(obj["latest_app_version"]) ?? 1,
            updateUrl: (obj["update_url"] as? String) ?? ""
        )
    }

    func fetchActiveAnnouncements(university: String, stream: String, accessToken: String? = nil) async -> [AnnouncementItem]? {
        guard SupabaseConfig.isConfigured,
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/announcements?is_active=eq.true&order=created_at_millis.desc&limit=30") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        if let token = accessToken, !token.isEmpty {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let arr = (try? JSONSerialization.jsonObject(with: data)) as? [[String: Any]] else {
            return nil
        }

        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        return arr.enumerated().compactMap { idx, obj in
            let expires = int64Value(obj["expires_at_millis"])
            if expires > 0 && expires <= nowMillis { return nil }
            let title = ((obj["title"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            if title.isEmpty { return nil }
            let targetUniRaw = ((obj["target_university"] as? String) ?? "ALL").trimmingCharacters(in: .whitespacesAndNewlines)
            let targetStreamRaw = ((obj["target_stream"] as? String) ?? "ALL").trimmingCharacters(in: .whitespacesAndNewlines)
            let item = AnnouncementItem(
                id: (obj["id"] as? String) ?? "ann_\(idx)",
                title: title,
                message: ((obj["message"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines),
                priority: ((obj["priority"] as? String) ?? "NORMAL").uppercased(),
                targetUniversity: targetUniRaw.isEmpty ? "ALL" : targetUniRaw,
                targetStream: targetStreamRaw.isEmpty ? "ALL" : targetStreamRaw,
                createdAtMillis: int64Value(obj["created_at_millis"], default: nowMillis),
                expiresAtMillis: expires,
                isActive: true,
                isRead: false
            )
            return item.matches(university: university, stream: stream) ? item : nil
        }
    }

    func fetchUserRoutines(accessToken: String, userId: String) async -> [CloudRoutineRow]? {
        guard SupabaseConfig.isConfigured, !accessToken.isEmpty, !userId.isEmpty,
              let encUser = urlQueryEncode(userId),
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/user_routines?user_id=eq.\(encUser)&select=*&order=start_time.asc") else {
            return nil
        }
        var req = URLRequest(url: url)
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")

        guard let (data, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode,
              (200...299).contains(status),
              let arr = (try? JSONSerialization.jsonObject(with: data)) as? [[String: Any]] else {
            return nil
        }

        return arr.compactMap { obj in
            guard let id = (obj["id"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines), !id.isEmpty else {
                return nil
            }
            return CloudRoutineRow(
                id: id,
                title: ((obj["title"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines),
                category: (obj["category"] as? String) ?? "Personal",
                dayOfWeek: intValue(obj["day_of_week"]) ?? 0,
                startTime: (obj["start_time"] as? String) ?? "08:00",
                endTime: (obj["end_time"] as? String) ?? "09:00",
                priority: (obj["priority"] as? String) ?? "MEDIUM",
                soundKey: (obj["sound_key"] as? String) ?? "sound_morning_chime",
                isCompleted: (obj["is_completed"] as? Bool) ?? false,
                isDeleted: (obj["is_deleted"] as? Bool) ?? false,
                updatedAtMillis: int64Value(obj["updated_at_millis"])
            )
        }
    }

    func upsertUserRoutine(accessToken: String, userId: String, routine: RoutineItem) async -> Bool {
        guard SupabaseConfig.isConfigured, !accessToken.isEmpty, !userId.isEmpty, !routine.syncId.isEmpty,
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/user_routines") else {
            return false
        }
        let payload: [String: Any] = [
            "id": routine.syncId,
            "user_id": userId,
            "title": routine.title,
            "category": routine.category,
            "day_of_week": routine.dayOfWeek,
            "start_time": routine.startTime,
            "end_time": routine.endTime,
            "priority": routine.priority,
            "sound_key": routine.soundKey,
            "is_completed": routine.isCompleted,
            "is_deleted": routine.isDeleted,
            "updated_at_millis": routine.updatedAtMillis
        ]
        return await postUpsert(url: url, accessToken: accessToken, payload: payload)
    }

    func submitLectureCheckIn(
        accessToken: String,
        userId: String,
        stream: String,
        courseCode: String,
        courseName: String,
        sessionType: String,
        rating: String,
        note: String
    ) async -> Bool {
        guard SupabaseConfig.isConfigured, !accessToken.isEmpty, !userId.isEmpty,
              let url = URL(string: "\(SupabaseConfig.baseURL)/rest/v1/lecture_checkins") else {
            return false
        }
        let payload: [String: Any] = [
            "user_id": userId,
            "stream": stream,
            "course_code": courseCode,
            "course_name": courseName,
            "session_type": sessionType,
            "rating": rating,
            "note": note
        ]
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? JSONSerialization.data(withJSONObject: payload)
        guard let (_, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode else {
            return false
        }
        return (200...299).contains(status)
    }

    // MARK: - Helpers

    private func postUpsert(url: URL, accessToken: String, payload: [String: Any]) async -> Bool {
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue(SupabaseConfig.anonKey, forHTTPHeaderField: "apikey")
        req.setValue("Bearer \(accessToken)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.setValue("resolution=merge-duplicates", forHTTPHeaderField: "Prefer")
        req.httpBody = try? JSONSerialization.data(withJSONObject: payload)
        guard let (_, response) = try? await session.data(for: req),
              let status = (response as? HTTPURLResponse)?.statusCode else {
            return false
        }
        return (200...299).contains(status)
    }

    private func urlQueryEncode(_ value: String) -> String? {
        var allowed = CharacterSet.urlQueryAllowed
        allowed.remove(charactersIn: "+&=")
        return value.addingPercentEncoding(withAllowedCharacters: allowed)
    }

    private func intValue(_ any: Any?) -> Int? {
        if let v = any as? Int { return v }
        if let v = any as? NSNumber { return v.intValue }
        if let v = any as? String { return Int(v) }
        return nil
    }

    private func int64Value(_ any: Any?, default fallback: Int64 = 0) -> Int64 {
        if let v = any as? Int64 { return v }
        if let v = any as? Int { return Int64(v) }
        if let v = any as? NSNumber { return v.int64Value }
        if let v = any as? String, let parsed = Int64(v) { return parsed }
        return fallback
    }

    private func inferCourseFromStream(_ stream: String) -> String {
        let trimmed = stream.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let range = trimmed.range(of: #"^(.+?)\s+[123](?:[A-D]|(?:\s*\(.*\)))?$"#, options: .regularExpression) else {
            return "BEF"
        }
        let prefix = trimmed[range]
        return prefix.split(separator: " ").dropLast().joined(separator: " ")
    }

    private func inferYearFromStream(_ stream: String) -> Int {
        for yr in ["1", "2", "3", "4"] {
            if stream.contains(" \(yr)") {
                return Int(yr) ?? 2
            }
        }
        return 2
    }

    private func parseFriendlyError(data: Data, fallback: String, isPhoneFlow: Bool) -> String {
        guard let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
            return fallback
        }
        let rawMsg = ((json["error_description"] as? String)
            ?? (json["msg"] as? String)
            ?? (json["message"] as? String)
            ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let lower = rawMsg.lowercased()
        if lower.contains("invalid login credentials") {
            return isPhoneFlow ? "Incorrect phone number or password." : "Incorrect phone/email or password."
        }
        if lower.contains("user already registered") {
            return isPhoneFlow
                ? "An account with this phone number already exists. Try signing in."
                : "An account with this email already exists. Try signing in."
        }
        if lower.contains("password should be") {
            return "Password must be at least 6 characters."
        }
        if lower.contains("email not confirmed") {
            return isPhoneFlow
                ? "Phone account awaits database auto-confirm trigger. Please run the latest SQL migration."
                : "Please verify your email address before signing in."
        }
        if !rawMsg.isEmpty {
            return rawMsg.replacingOccurrences(of: "supabase", with: "server", options: .caseInsensitive)
        }
        return fallback
    }
}
