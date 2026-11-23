import Foundation
import Combine
import SwiftUI
import UserNotifications

enum AuthFeedbackState: Equatable, Sendable {
    case idle
    case loading(String)
    case info(String)
    case error(String)
}

struct PendingLectureCheckInTarget: Identifiable, Equatable, Sendable {
    var id: String { "\(courseCode)_\(courseName)_\(sessionType)" }
    let courseCode: String
    let courseName: String
    let sessionType: String
}

@MainActor
final class StudySyncStore: ObservableObject {
    static let shared = StudySyncStore()

    @Published var profile: UserProfile
    @Published var programs: [ProgramInfo]
    @Published var timetables: [TimetableSession]
    @Published var preparations: [PreparationChecklistItem]
    @Published var routines: [RoutineItem]
    @Published var reminders: [ReminderTask]
    @Published var settings: AcademicNotificationSettings
    @Published var announcements: [AnnouncementItem]
    @Published var lectureCheckIns: [LectureCheckIn]

    @Published var authFeedback: AuthFeedbackState = .idle
    @Published var isSyncing: Bool = false
    @Published var syncToastMessage: String?
    @Published var availableVersionUpdate: CloudVersionInfo?
    @Published var pendingCheckIn: PendingLectureCheckInTarget?
    @Published var currentCategory: TimeCategory = .current()
    @Published var nowDate: Date = Date()
    @Published var pendingNotificationCount: Int = 0
    @Published var notificationAuthStatus: UNAuthorizationStatus = .notDetermined

    private let dataStore = LocalDataStore.shared
    private let realtime = RealtimeSyncService()
    private var minuteTimer: AnyCancellable?

    var palette: TimeThemePalette {
        TimeThemePalette.resolve(themeMode: profile.themeMode, category: currentCategory)
    }

    var activeRoutines: [RoutineItem] {
        routines.filter { !$0.isDeleted }.sorted { $0.startTime < $1.startTime }
    }

    var visibleAnnouncements: [AnnouncementItem] {
        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        return announcements.filter { item in
            let notExpired = item.expiresAtMillis == 0 || item.expiresAtMillis > nowMillis
            return notExpired && item.matches(university: profile.university, stream: profile.stream)
        }.sorted { $0.createdAtMillis > $1.createdAtMillis }
    }

    var unreadAnnouncementCount: Int {
        visibleAnnouncements.filter { !$0.isRead }.count
    }

    init() {
        let loaded = dataStore.loadState()
        let creds = KeychainStore.loadCredentials()
        let bundledPrograms = BundledCatalogLoader.programs()

        var hydratedProfile = loaded.profile
        if let creds, !creds.accessToken.isEmpty {
            hydratedProfile.authUserId = creds.userId
            if hydratedProfile.email.isEmpty { hydratedProfile.email = creds.email }
            hydratedProfile.isLoggedIn = true
        }

        let initialPrograms: [ProgramInfo]
        if loaded.programs.count < bundledPrograms.count {
            initialPrograms = bundledPrograms
        } else {
            initialPrograms = loaded.programs
        }

        var initialTimetables = loaded.timetables
        if initialTimetables.isEmpty && hydratedProfile.isOnboarded {
            initialTimetables = BundledCatalogLoader.timetable(
                for: hydratedProfile.stream,
                groupName: hydratedProfile.groupName
            )
        }

        self.profile = hydratedProfile
        self.programs = initialPrograms
        self.timetables = initialTimetables
        self.preparations = loaded.preparations
        self.routines = loaded.routines
        self.reminders = loaded.reminders
        self.settings = loaded.settings
        self.announcements = loaded.announcements
        self.lectureCheckIns = loaded.lectureCheckIns

        if self.preparations.isEmpty && !self.timetables.isEmpty {
            self.preparations = Self.generatePreparations(for: self.timetables, existing: [])
        }

        configureRealtimeCallbacks()
        startClockTimer()

        Task {
            await NotificationScheduler.rescheduleAll(
                timetables: timetables,
                routines: routines,
                reminders: reminders,
                settings: settings
            )
            await refreshNotificationDiagnostics()
            if profile.isOnboarded {
                realtime.start(accessToken: KeychainStore.loadCredentials()?.accessToken)
                await checkForRemoteUpdates(notifyOnUpdate: false)
            }
        }
    }

    private func configureRealtimeCallbacks() {
        realtime.onAnnouncementEvent = { [weak self] item, isInsert in
            await self?.handleIncomingAnnouncement(item, notifyUser: isInsert)
        }
        realtime.onAnnouncementRemoved = { [weak self] id in
            await self?.removeAnnouncement(id: id)
        }
        realtime.onTimetableVersionChanged = { [weak self] stream, newVersion in
            await self?.handleRemoteTimetableVersionBump(stream: stream, newVersion: newVersion)
        }
    }

    private func startClockTimer() {
        minuteTimer = Timer.publish(every: 60, on: .main, in: .common)
            .autoconnect()
            .sink { [weak self] date in
                self?.nowDate = date
                self?.currentCategory = .current(date: date)
            }
    }

    private func persistState() {
        let snapshot = PersistedAppState(
            profile: profile,
            programs: programs,
            timetables: timetables,
            preparations: preparations,
            routines: routines,
            reminders: reminders,
            settings: settings,
            announcements: announcements,
            lectureCheckIns: lectureCheckIns
        )
        dataStore.saveState(snapshot)
    }

    // MARK: - Onboarding & Authentication

    func signUpWithPhone(
        fullName: String,
        phoneNumber: String,
        password: String,
        termsAccepted: Bool,
        selection: ProgramSelection
    ) {
        let trimmedName = fullName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedName.isEmpty else {
            authFeedback = .error("Please enter your full name.")
            return
        }
        guard let normalizedPhone = PhoneAuthHelper.normalizePhoneNumber(phoneNumber) else {
            authFeedback = .error("Please enter a valid phone number (e.g. 0712 345 678 or +255712345678).")
            return
        }
        guard password.count >= 6 else {
            authFeedback = .error("Password must be at least 6 characters.")
            return
        }
        guard !selection.university.isEmpty && !selection.stream.isEmpty else {
            authFeedback = .error("Please select your University, Course, Year, and Stream.")
            return
        }
        guard termsAccepted else {
            authFeedback = .error("Please accept the Terms & Privacy Conditions to continue.")
            return
        }

        let acceptedAt = Int64(Date().timeIntervalSince1970 * 1000)

        Task {
            authFeedback = .loading("Creating account & setting up schedule...")
            let res = await SupabaseClient.shared.signUpWithPhone(
                phoneNumber: normalizedPhone,
                password: password,
                fullName: trimmedName,
                termsAcceptedAtMillis: acceptedAt,
                university: selection.university,
                campus: selection.campus,
                course: selection.course,
                yearLevel: selection.yearLevel,
                stream: selection.stream,
                groupName: selection.groupName
            )

            switch res {
            case .success(let cloud):
                if !profile.authUserId.isEmpty && profile.authUserId != cloud.userId {
                    routines.removeAll { !$0.pendingSync }
                }
                KeychainStore.saveCredentials(SessionCredentials(
                    userId: cloud.userId,
                    accessToken: cloud.accessToken,
                    refreshToken: cloud.refreshToken,
                    email: cloud.email
                ))
                profile.name = cloud.fullName
                profile.email = cloud.email
                profile.phoneNumber = cloud.phoneNumber
                profile.termsAcceptedAtMillis = cloud.termsAcceptedAtMillis
                profile.university = cloud.university
                profile.campus = cloud.campus
                profile.course = cloud.course
                profile.yearLevel = cloud.yearLevel
                profile.stream = cloud.stream
                profile.groupName = cloud.groupName
                profile.authUserId = cloud.userId
                profile.role = cloud.role
                profile.isLoggedIn = true
                profile.isOnboarded = true
                persistState()

                _ = await NotificationScheduler.requestPermission()
                await provisionTimetable(
                    stream: cloud.stream,
                    groupName: cloud.groupName,
                    accessToken: cloud.accessToken,
                    notifyOnUpdate: false
                )
                await syncAnnouncements(accessToken: cloud.accessToken, notifyUnread: false)
                await syncRoutines(tokenOverride: cloud.accessToken)
                realtime.start(accessToken: cloud.accessToken)
                authFeedback = .idle

            case .confirmationRequired(let msg):
                authFeedback = .info(msg)

            case .error(let msg):
                authFeedback = .error(msg)
            }
        }
    }

    func signIn(identifier: String, password: String) {
        let trimmedId = identifier.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedId.isEmpty, !password.isEmpty else {
            authFeedback = .error("Please enter your phone number (or email) and password.")
            return
        }
        Task {
            authFeedback = .loading("Signing you in...")
            let res = await SupabaseClient.shared.signIn(identifier: trimmedId, password: password)
            switch res {
            case .success(let cloud):
                let resolvedStream = BundledCatalogLoader.normalizeLegacyStream(cloud.stream)
                if !profile.authUserId.isEmpty && profile.authUserId != cloud.userId {
                    routines.removeAll { !$0.pendingSync }
                }
                KeychainStore.saveCredentials(SessionCredentials(
                    userId: cloud.userId,
                    accessToken: cloud.accessToken,
                    refreshToken: cloud.refreshToken,
                    email: cloud.email
                ))
                profile.name = cloud.fullName
                if !cloud.email.isEmpty { profile.email = cloud.email }
                if !cloud.phoneNumber.isEmpty { profile.phoneNumber = cloud.phoneNumber }
                profile.termsAcceptedAtMillis = max(profile.termsAcceptedAtMillis, cloud.termsAcceptedAtMillis)
                profile.university = cloud.university
                profile.campus = cloud.campus
                profile.course = cloud.course
                profile.yearLevel = cloud.yearLevel
                profile.stream = resolvedStream
                profile.groupName = cloud.groupName
                profile.authUserId = cloud.userId
                profile.role = cloud.role
                profile.isLoggedIn = true
                profile.isOnboarded = true
                persistState()

                _ = await NotificationScheduler.requestPermission()
                await refreshProgramsCatalog(accessToken: cloud.accessToken)
                await provisionTimetable(
                    stream: resolvedStream,
                    groupName: cloud.groupName,
                    accessToken: cloud.accessToken,
                    notifyOnUpdate: false
                )
                await syncAnnouncements(accessToken: cloud.accessToken, notifyUnread: false)
                await syncRoutines(tokenOverride: cloud.accessToken)
                realtime.start(accessToken: cloud.accessToken)
                authFeedback = .idle

            case .confirmationRequired(let msg):
                authFeedback = .info(msg)

            case .error(let msg):
                authFeedback = .error(msg)
            }
        }
    }

    func continueOfflineSetup(fullName: String, selection: ProgramSelection) {
        guard !selection.university.isEmpty && !selection.stream.isEmpty else {
            authFeedback = .error("Please choose your University, Course, Year, and Stream first.")
            return
        }
        let cleanName = fullName.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.name = cleanName.isEmpty ? "Student" : cleanName
        profile.university = selection.university
        profile.campus = selection.campus
        profile.course = selection.course
        profile.yearLevel = selection.yearLevel
        profile.stream = selection.stream
        profile.groupName = selection.groupName
        profile.isOnboarded = true
        profile.isLoggedIn = false

        let items = BundledCatalogLoader.timetable(for: selection.stream, groupName: selection.groupName)
        applyOfficialTimetable(items)
        persistState()

        Task {
            _ = await NotificationScheduler.requestPermission()
            await rescheduleAllNotifications()
            authFeedback = .idle
        }
    }

    func signOut() {
        realtime.stop()
        KeychainStore.clearCredentials()
        profile.isLoggedIn = false
        profile.isOnboarded = false
        profile.authUserId = ""
        authFeedback = .idle
        persistState()
    }

    // MARK: - Programme Switching & Cloud Sync

    func switchProgram(_ selection: ProgramSelection) {
        Task {
            isSyncing = true
            defer { isSyncing = false }

            let creds = KeychainStore.loadCredentials()
            if let creds, !creds.accessToken.isEmpty, !creds.userId.isEmpty {
                _ = await SupabaseClient.shared.upsertProfile(
                    accessToken: creds.accessToken,
                    userId: creds.userId,
                    fullName: profile.name,
                    university: selection.university,
                    campus: selection.campus,
                    course: selection.course,
                    yearLevel: selection.yearLevel,
                    stream: selection.stream,
                    groupName: selection.groupName
                )
            }

            profile.university = selection.university
            profile.campus = selection.campus
            profile.course = selection.course
            profile.yearLevel = selection.yearLevel
            profile.stream = selection.stream
            profile.groupName = selection.groupName
            profile.lastSyncedVersion = 0
            persistState()

            _ = await provisionTimetable(
                stream: selection.stream,
                groupName: selection.groupName,
                accessToken: creds?.accessToken,
                notifyOnUpdate: false
            )
            await syncAnnouncements(accessToken: creds?.accessToken, notifyUnread: false)
            syncToastMessage = "Switched to \(selection.stream) (\(selection.groupName))"
        }
    }

    func manualSyncNow() {
        Task {
            isSyncing = true
            defer { isSyncing = false }
            let version = await checkForRemoteUpdates(notifyOnUpdate: true)
            if version != nil {
                syncToastMessage = "Synced \(profile.stream) (v\(version!.version))"
            } else if !SupabaseConfig.isConfigured {
                syncToastMessage = "Offline catalog ready (\(timetables.count) weekly classes)."
            } else {
                syncToastMessage = "Sync complete."
            }
        }
    }

    @discardableResult
    func checkForRemoteUpdates(notifyOnUpdate: Bool) async -> CloudVersionInfo? {
        var creds = KeychainStore.loadCredentials()
        var token = creds?.accessToken

        await refreshProgramsCatalog(accessToken: token)

        let effectiveStream = BundledCatalogLoader.normalizeLegacyStream(profile.stream)
        let migrated = effectiveStream != profile.stream
        if migrated {
            profile.stream = effectiveStream
            persistState()
        }

        var versionInfo = await SupabaseClient.shared.fetchVersionInfo(stream: effectiveStream, accessToken: token)
        if versionInfo == nil, let refreshToken = creds?.refreshToken, !refreshToken.isEmpty {
            if let refreshed = await SupabaseClient.shared.refreshSession(refreshToken: refreshToken) {
                token = refreshed.accessToken
                if var updatedCreds = creds {
                    updatedCreds.accessToken = refreshed.accessToken
                    updatedCreds.refreshToken = refreshed.refreshToken
                    KeychainStore.saveCredentials(updatedCreds)
                    creds = updatedCreds
                }
                versionInfo = await SupabaseClient.shared.fetchVersionInfo(stream: effectiveStream, accessToken: token)
            }
        }

        if let versionInfo {
            availableVersionUpdate = versionInfo
            if migrated || versionInfo.version > profile.lastSyncedVersion || timetables.isEmpty {
                _ = await provisionTimetable(
                    stream: effectiveStream,
                    groupName: profile.groupName,
                    accessToken: token,
                    notifyOnUpdate: notifyOnUpdate && profile.lastSyncedVersion > 0
                )
            }
        } else if migrated || timetables.isEmpty {
            _ = await provisionTimetable(
                stream: effectiveStream,
                groupName: profile.groupName,
                accessToken: token,
                notifyOnUpdate: false
            )
        }

        await syncAnnouncements(accessToken: token, notifyUnread: notifyOnUpdate)
        if profile.isLoggedIn {
            await syncRoutines(tokenOverride: token)
        }
        profile.lastSyncTimestamp = Date()
        persistState()
        return versionInfo
    }

    func refreshProgramsCatalog(accessToken: String? = nil) async {
        let bundled = BundledCatalogLoader.programs()
        guard let cloudPrograms = await SupabaseClient.shared.fetchProgramsCatalog(accessToken: accessToken),
              !cloudPrograms.isEmpty else {
            if programs.count < bundled.count {
                programs = bundled
                persistState()
            }
            return
        }
        var merged = Dictionary(uniqueKeysWithValues: bundled.map { ($0.stream, $0) })
        for prog in cloudPrograms where prog.stream.caseInsensitiveCompare("CE 2") != .orderedSame {
            merged[prog.stream] = prog
        }
        programs = Array(merged.values).sorted {
            if $0.university != $1.university { return $0.university < $1.university }
            return $0.stream < $1.stream
        }
        persistState()
    }

    @discardableResult
    func provisionTimetable(
        stream: String,
        groupName: String,
        accessToken: String?,
        notifyOnUpdate: Bool
    ) async -> Bool {
        let resolvedStream = BundledCatalogLoader.normalizeLegacyStream(stream)
        let cloudRows = await SupabaseClient.shared.fetchTimetableForStreamAndGroup(
            stream: resolvedStream,
            groupName: groupName,
            accessToken: accessToken
        )
        let versionInfo = await SupabaseClient.shared.fetchVersionInfo(
            stream: resolvedStream,
            accessToken: accessToken
        )

        let resolved: [TimetableSession]
        if let cloudRows, !cloudRows.isEmpty {
            resolved = cloudRows
        } else {
            resolved = BundledCatalogLoader.timetable(for: resolvedStream, groupName: groupName)
        }
        guard !resolved.isEmpty else { return false }

        applyOfficialTimetable(resolved)
        profile.stream = resolvedStream
        if let versionInfo {
            profile.lastSyncedVersion = versionInfo.version
        }
        profile.lastSyncTimestamp = Date()
        persistState()

        await rescheduleAllNotifications()

        if notifyOnUpdate {
            let summary = (versionInfo?.changeSummary.isEmpty == false ? versionInfo?.changeSummary : nil)
                ?? "Your \(resolvedStream) (\(groupName)) timetable has been updated."
            await NotificationScheduler.showImmediateNotification(
                id: "schedule_update_\(resolvedStream)_\(versionInfo?.version ?? 0)",
                title: "Schedule Updated ✨",
                body: summary ?? ""
            )
            syncToastMessage = summary
        }
        return true
    }

    private func handleRemoteTimetableVersionBump(stream: String, newVersion: Int) async {
        await refreshProgramsCatalog(accessToken: KeychainStore.loadCredentials()?.accessToken)
        guard profile.stream.caseInsensitiveCompare(stream) == .orderedSame,
              newVersion > profile.lastSyncedVersion else { return }
        _ = await provisionTimetable(
            stream: profile.stream,
            groupName: profile.groupName,
            accessToken: KeychainStore.loadCredentials()?.accessToken,
            notifyOnUpdate: true
        )
    }

    private func applyOfficialTimetable(_ officialItems: [TimetableSession]) {
        let customItems = timetables.filter { !$0.isOfficialSynced }
        timetables = (officialItems + customItems).sorted {
            if $0.dayOfWeek != $1.dayOfWeek { return $0.dayOfWeek < $1.dayOfWeek }
            return $0.startTime < $1.startTime
        }
        preparations = Self.generatePreparations(for: timetables, existing: preparations)
    }

    // MARK: - Timetable Item Management

    func toggleTimetableEnabled(_ item: TimetableSession) {
        guard let idx = timetables.firstIndex(where: { $0.id == item.id }) else { return }
        timetables[idx].isEnabled.toggle()
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    func addCustomTimetableSession(_ item: TimetableSession) {
        var newItem = item
        newItem.isOfficialSynced = false
        timetables.append(newItem)
        timetables.sort {
            if $0.dayOfWeek != $1.dayOfWeek { return $0.dayOfWeek < $1.dayOfWeek }
            return $0.startTime < $1.startTime
        }
        preparations = Self.generatePreparations(for: timetables, existing: preparations)
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    func deleteCustomTimetableSession(_ item: TimetableSession) {
        guard !item.isOfficialSynced else { return }
        timetables.removeAll { $0.id == item.id }
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    // MARK: - Preparations

    func togglePreparation(_ item: PreparationChecklistItem) {
        guard let idx = preparations.firstIndex(where: { $0.id == item.id }) else { return }
        preparations[idx].isCompleted.toggle()
        persistState()
    }

    func addPreparation(courseCode: String, title: String, category: String) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        preparations.append(PreparationChecklistItem(courseCode: courseCode, title: trimmed, category: category))
        persistState()
    }

    // MARK: - Routines (Bidirectional Cloud Sync)

    func addRoutine(title: String, category: String, dayOfWeek: Int, startTime: String, endTime: String, priority: String, soundKey: String) {
        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        let item = RoutineItem(
            title: title.trimmingCharacters(in: .whitespacesAndNewlines),
            category: category,
            dayOfWeek: dayOfWeek,
            startTime: startTime,
            endTime: endTime,
            isCompleted: false,
            priority: priority,
            soundKey: soundKey,
            syncId: UUID().uuidString,
            isDeleted: false,
            pendingSync: true,
            updatedAtMillis: nowMillis
        )
        routines.append(item)
        persistState()
        Task {
            await rescheduleAllNotifications()
            await pushSingleRoutine(item)
        }
    }

    func toggleRoutineCompleted(_ item: RoutineItem) {
        guard let idx = routines.firstIndex(where: { $0.id == item.id }) else { return }
        routines[idx].isCompleted.toggle()
        routines[idx].pendingSync = true
        routines[idx].updatedAtMillis = Int64(Date().timeIntervalSince1970 * 1000)
        let updated = routines[idx]
        persistState()
        Task { await pushSingleRoutine(updated) }
    }

    func resetAllRoutines() {
        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        for i in routines.indices where !routines[i].isDeleted {
            routines[i].isCompleted = false
            routines[i].pendingSync = true
            routines[i].updatedAtMillis = nowMillis
        }
        persistState()
        Task { await syncRoutines() }
    }

    func deleteRoutine(_ item: RoutineItem) {
        guard let idx = routines.firstIndex(where: { $0.id == item.id }) else { return }
        if profile.isLoggedIn && !profile.authUserId.isEmpty {
            routines[idx].isDeleted = true
            routines[idx].pendingSync = true
            routines[idx].updatedAtMillis = Int64(Date().timeIntervalSince1970 * 1000)
            let softDeleted = routines[idx]
            persistState()
            Task {
                await rescheduleAllNotifications()
                await pushSingleRoutine(softDeleted)
            }
        } else {
            routines.remove(at: idx)
            persistState()
            Task { await rescheduleAllNotifications() }
        }
    }

    private func pushSingleRoutine(_ item: RoutineItem) async {
        guard profile.isLoggedIn, let creds = KeychainStore.loadCredentials() else { return }
        var token = creds.accessToken
        var ok = await SupabaseClient.shared.upsertUserRoutine(accessToken: token, userId: creds.userId, routine: item)
        if !ok && !creds.refreshToken.isEmpty,
           let refreshed = await SupabaseClient.shared.refreshSession(refreshToken: creds.refreshToken) {
            token = refreshed.accessToken
            KeychainStore.saveCredentials(SessionCredentials(
                userId: creds.userId,
                accessToken: refreshed.accessToken,
                refreshToken: refreshed.refreshToken,
                email: creds.email
            ))
            ok = await SupabaseClient.shared.upsertUserRoutine(accessToken: token, userId: creds.userId, routine: item)
        }
        if ok {
            if item.isDeleted {
                routines.removeAll { $0.syncId == item.syncId }
            } else if let idx = routines.firstIndex(where: { $0.syncId == item.syncId }) {
                routines[idx].pendingSync = false
            }
            persistState()
        }
    }

    func syncRoutines(tokenOverride: String? = nil) async {
        guard profile.isLoggedIn, var creds = KeychainStore.loadCredentials() else { return }
        var token = tokenOverride ?? creds.accessToken
        guard !token.isEmpty else { return }

        // Push pending local mutations
        for local in routines where local.pendingSync {
            var ok = await SupabaseClient.shared.upsertUserRoutine(accessToken: token, userId: creds.userId, routine: local)
            if !ok && !creds.refreshToken.isEmpty,
               let refreshed = await SupabaseClient.shared.refreshSession(refreshToken: creds.refreshToken) {
                token = refreshed.accessToken
                creds = SessionCredentials(
                    userId: creds.userId,
                    accessToken: refreshed.accessToken,
                    refreshToken: refreshed.refreshToken,
                    email: creds.email
                )
                KeychainStore.saveCredentials(creds)
                ok = await SupabaseClient.shared.upsertUserRoutine(accessToken: token, userId: creds.userId, routine: local)
            }
            if ok {
                if local.isDeleted {
                    routines.removeAll { $0.syncId == local.syncId }
                } else if let idx = routines.firstIndex(where: { $0.syncId == local.syncId }) {
                    routines[idx].pendingSync = false
                }
            }
        }

        // Pull remote rows and reconcile by updatedAtMillis
        guard let remoteRows = await SupabaseClient.shared.fetchUserRoutines(accessToken: token, userId: creds.userId) else {
            persistState()
            return
        }

        var changed = false
        for row in remoteRows {
            if let idx = routines.firstIndex(where: { $0.syncId == row.id }) {
                let local = routines[idx]
                if row.isDeleted {
                    if !local.pendingSync || row.updatedAtMillis >= local.updatedAtMillis {
                        routines.remove(at: idx)
                        changed = true
                    }
                } else if !local.pendingSync || row.updatedAtMillis > local.updatedAtMillis {
                    routines[idx] = row.toRoutineItem(existingId: local.id)
                    changed = true
                }
            } else if !row.isDeleted {
                routines.append(row.toRoutineItem())
                changed = true
            }
        }
        persistState()
        if changed {
            await rescheduleAllNotifications()
        }
    }

    // MARK: - Reminders / Tasks

    func addReminder(title: String, details: String, category: String, dueDate: Date, priority: String, soundKey: String) {
        let task = ReminderTask(
            title: title.trimmingCharacters(in: .whitespacesAndNewlines),
            details: details.trimmingCharacters(in: .whitespacesAndNewlines),
            category: category,
            dueDate: dueDate,
            priority: priority,
            isCompleted: false,
            soundKey: soundKey
        )
        reminders.append(task)
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    func toggleReminderCompleted(_ task: ReminderTask) {
        guard let idx = reminders.firstIndex(where: { $0.id == task.id }) else { return }
        reminders[idx].isCompleted.toggle()
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    func deleteReminder(_ task: ReminderTask) {
        reminders.removeAll { $0.id == task.id }
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    // MARK: - Announcements & Lecture Check-Ins

    func syncAnnouncements(accessToken: String? = nil, notifyUnread: Bool = false) async {
        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        announcements.removeAll { $0.expiresAtMillis > 0 && $0.expiresAtMillis <= nowMillis }

        let token = accessToken ?? KeychainStore.loadCredentials()?.accessToken
        guard let remote = await SupabaseClient.shared.fetchActiveAnnouncements(
            university: profile.university,
            stream: profile.stream,
            accessToken: token
        ) else {
            persistState()
            return
        }

        let existingMap = Dictionary(uniqueKeysWithValues: announcements.map { ($0.id, $0) })
        var newlyArrived: [AnnouncementItem] = []

        announcements = remote.map { row in
            var copy = row
            if let old = existingMap[row.id] {
                copy.isRead = old.isRead
            } else {
                newlyArrived.append(copy)
            }
            return copy
        }
        persistState()

        if notifyUnread {
            for ann in newlyArrived.prefix(3) {
                let prefix = ann.priority.caseInsensitiveCompare("URGENT") == .orderedSame ? "URGENT: " : ""
                await NotificationScheduler.showImmediateNotification(
                    id: "ann_\(ann.id)",
                    title: "\(prefix)\(ann.title)",
                    body: ann.message.isEmpty ? ann.title : ann.message
                )
            }
        }
    }

    func markAllAnnouncementsRead() {
        for i in announcements.indices {
            announcements[i].isRead = true
        }
        persistState()
    }

    private func handleIncomingAnnouncement(_ announcement: AnnouncementItem, notifyUser: Bool) async {
        guard announcement.matches(university: profile.university, stream: profile.stream) else { return }
        let alreadySeen = announcements.contains { $0.id == announcement.id }
        if let idx = announcements.firstIndex(where: { $0.id == announcement.id }) {
            var updated = announcement
            updated.isRead = announcements[idx].isRead
            announcements[idx] = updated
        } else {
            announcements.insert(announcement, at: 0)
        }
        persistState()
        if notifyUser && !alreadySeen {
            let prefix = announcement.priority.caseInsensitiveCompare("URGENT") == .orderedSame ? "URGENT: " : ""
            await NotificationScheduler.showImmediateNotification(
                id: "ann_\(announcement.id)",
                title: "\(prefix)\(announcement.title)",
                body: announcement.message.isEmpty ? announcement.title : announcement.message
            )
        }
    }

    private func removeAnnouncement(id: String) async {
        announcements.removeAll { $0.id == id }
        persistState()
    }

    func submitLectureCheckIn(rating: String, note: String) {
        guard let target = pendingCheckIn else { return }
        let cleanNote = note.trimmingCharacters(in: .whitespacesAndNewlines)
        let entry = LectureCheckIn(
            stream: profile.stream,
            courseCode: target.courseCode,
            courseName: target.courseName,
            sessionType: target.sessionType,
            rating: rating,
            note: cleanNote
        )
        lectureCheckIns.insert(entry, at: 0)
        pendingCheckIn = nil
        persistState()
        syncToastMessage = "Check-in saved! Keep shining ✨"

        if let creds = KeychainStore.loadCredentials(), !creds.accessToken.isEmpty {
            let stream = profile.stream
            Task {
                _ = await SupabaseClient.shared.submitLectureCheckIn(
                    accessToken: creds.accessToken,
                    userId: creds.userId,
                    stream: stream,
                    courseCode: target.courseCode,
                    courseName: target.courseName,
                    sessionType: target.sessionType,
                    rating: rating,
                    note: cleanNote
                )
            }
        }
    }

    // MARK: - Settings & Notifications

    func updateNotificationSettings(_ updated: AcademicNotificationSettings) {
        settings = updated
        persistState()
        Task { await rescheduleAllNotifications() }
    }

    func updateThemeMode(_ mode: String) {
        profile.themeMode = mode
        persistState()
    }

    func rescheduleAllNotifications() async {
        await NotificationScheduler.rescheduleAll(
            timetables: timetables,
            routines: routines,
            reminders: reminders,
            settings: settings
        )
        await refreshNotificationDiagnostics()
    }

    func refreshNotificationDiagnostics() async {
        notificationAuthStatus = await NotificationScheduler.authorizationStatus()
        pendingNotificationCount = await NotificationScheduler.pendingNotificationCount()
    }

    func requestAndTestNotification() {
        Task {
            let granted = await NotificationScheduler.requestPermission()
            await refreshNotificationDiagnostics()
            if granted {
                await rescheduleAllNotifications()
                await NotificationScheduler.showImmediateNotification(
                    id: "test_verification_\(Int(Date().timeIntervalSince1970))",
                    title: "Timetable Reminder Active 🔔",
                    body: "Your academic alerts, lead-time reminders, and daily alarms are scheduled cleanly.",
                    soundKey: settings.lectureSoundKey
                )
                syncToastMessage = "Test notification firing in 1 second!"
            } else {
                syncToastMessage = "Enable Notifications in iPhone Settings to receive alerts."
            }
        }
    }

    func exportScheduleJSON() -> String {
        let payload: [String: Any] = [
            "version": 3,
            "platform": "ios",
            "exportedAt": ISO8601DateFormatter().string(from: Date()),
            "profile": [
                "name": profile.name,
                "university": profile.university,
                "campus": profile.campus,
                "course": profile.course,
                "yearLevel": profile.yearLevel,
                "stream": profile.stream,
                "groupName": profile.groupName,
                "lastSyncedVersion": profile.lastSyncedVersion
            ],
            "timetables": timetables.map { item in
                [
                    "stream": item.stream,
                    "groupName": item.groupName,
                    "dayOfWeek": item.dayOfWeek,
                    "startTime": item.startTime,
                    "endTime": item.endTime,
                    "type": item.type,
                    "courseCode": item.courseCode,
                    "courseName": item.courseName,
                    "room": item.room,
                    "lecturer": item.lecturer,
                    "colorHex": item.colorHex
                ] as [String: Any]
            }
        ]
        guard let data = try? JSONSerialization.data(withJSONObject: payload, options: [.prettyPrinted, .sortedKeys]),
              let str = String(data: data, encoding: .utf8) else {
            return "{}"
        }
        return str
    }

    // MARK: - Preparation Auto-Templates

    private static func generatePreparations(
        for timetables: [TimetableSession],
        existing: [PreparationChecklistItem]
    ) -> [PreparationChecklistItem] {
        let completedKeys = Set(existing.filter { $0.isCompleted }.map { "\($0.courseCode)::\($0.title)" })
        var seenCourses = Set<String>()
        var result: [PreparationChecklistItem] = []

        for item in timetables {
            guard !seenCourses.contains(item.courseCode) else { continue }
            seenCourses.insert(item.courseCode)

            let venueNote = (item.room.isEmpty || item.room.caseInsensitiveCompare("TBA") == .orderedSame)
                ? "Check department notice / app sync for assigned room"
                : "Confirm venue: \(item.room)"

            let lowerName = item.courseName.lowercased()
            let lowerType = item.type.lowercased()

            let templates: [(String, String)]
            if lowerName.contains("econometrics") {
                templates = [
                    ("Review regression formulas & statistical tests", "Notes"),
                    ("Bring scientific calculator & statistical tables", "Equipment"),
                    ("Complete problem set practice exercises", "Exercise"),
                    (venueNote, "Equipment")
                ]
            } else if lowerName.contains("corporate finance") {
                templates = [
                    ("Review capital budgeting & cash flow models", "Notes"),
                    ("Bring financial calculator & formula sheet", "Equipment"),
                    ("Read assigned case study", "Reading")
                ]
            } else if lowerName.contains("calculus") || lowerName.contains("linear algebra") || lowerName.contains("mathematics") || lowerName.contains("statistics") {
                templates = [
                    ("Bring scientific calculator & formula notes", "Equipment"),
                    ("Solve practice exercises from previous class", "Exercise"),
                    (venueNote, "Equipment")
                ]
            } else if lowerType.contains("workshop") || lowerType.contains("practical") {
                templates = [
                    ("Wear required safety gear & bring lab manual", "Equipment"),
                    ("Review practical worksheet & procedure notes", "Notes"),
                    (venueNote, "Equipment")
                ]
            } else if lowerName.contains("computer") || lowerName.contains("programming") {
                templates = [
                    ("Charge laptop & verify required software", "Equipment"),
                    ("Review lab manual & previous code exercises", "Notes"),
                    (venueNote, "Equipment")
                ]
            } else {
                templates = [
                    ("Review previous session notes", "Notes"),
                    ("Pack notebook, pens & course syllabus", "Equipment"),
                    (venueNote, "Equipment")
                ]
            }

            for (title, category) in templates {
                let key = "\(item.courseCode)::\(title)"
                result.append(PreparationChecklistItem(
                    courseCode: item.courseCode,
                    title: title,
                    category: category,
                    isCompleted: completedKeys.contains(key)
                ))
            }
        }
        return result
    }
}
