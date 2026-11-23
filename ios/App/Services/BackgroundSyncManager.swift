import BackgroundTasks
import Foundation

enum BackgroundSyncManager {
    static func register() {
        BGTaskScheduler.shared.register(
            forTaskWithIdentifier: AppConstants.backgroundTaskIdentifier,
            using: nil
        ) { task in
            guard let appRefreshTask = task as? BGAppRefreshTask else {
                task.setTaskCompleted(success: false)
                return
            }
            handleAppRefresh(task: appRefreshTask)
        }
    }

    static func scheduleNextRefresh() {
        let request = BGAppRefreshTaskRequest(identifier: AppConstants.backgroundTaskIdentifier)
        request.earliestBeginDate = Date(timeIntervalSinceNow: 4 * 60 * 60)
        try? BGTaskScheduler.shared.submit(request)
    }

    private static func handleAppRefresh(task: BGAppRefreshTask) {
        scheduleNextRefresh()

        let operation = Task {
            let success = await performSilentSync()
            task.setTaskCompleted(success: success)
        }

        task.expirationHandler = {
            operation.cancel()
        }
    }

    @discardableResult
    static func performSilentSync() async -> Bool {
        guard SupabaseConfig.isConfigured else { return true }

        var state = LocalDataStore.shared.loadState()
        guard state.profile.isOnboarded else { return true }

        var creds = KeychainStore.loadCredentials()
        var token = creds?.accessToken

        // Refresh programs catalog
        if let cloudPrograms = await SupabaseClient.shared.fetchProgramsCatalog(accessToken: token),
           !cloudPrograms.isEmpty {
            let bundled = BundledCatalogLoader.programs()
            var mergedMap = Dictionary(uniqueKeysWithValues: bundled.map { ($0.stream, $0) })
            for prog in cloudPrograms where prog.stream.caseInsensitiveCompare("CE 2") != .orderedSame {
                mergedMap[prog.stream] = prog
            }
            state.programs = Array(mergedMap.values)
        }

        let resolvedStream = BundledCatalogLoader.normalizeLegacyStream(state.profile.stream)

        // Check timetable version delta, refreshing auth session if expired
        var versionInfo = await SupabaseClient.shared.fetchVersionInfo(stream: resolvedStream, accessToken: token)
        if versionInfo == nil, let refreshToken = creds?.refreshToken, !refreshToken.isEmpty {
            if let refreshed = await SupabaseClient.shared.refreshSession(refreshToken: refreshToken) {
                token = refreshed.accessToken
                if var updatedCreds = creds {
                    updatedCreds.accessToken = refreshed.accessToken
                    updatedCreds.refreshToken = refreshed.refreshToken
                    KeychainStore.saveCredentials(updatedCreds)
                    creds = updatedCreds
                }
                versionInfo = await SupabaseClient.shared.fetchVersionInfo(stream: resolvedStream, accessToken: token)
            }
        }

        var scheduleUpdated = false
        if let versionInfo, versionInfo.version > state.profile.lastSyncedVersion {
            if let rows = await SupabaseClient.shared.fetchTimetableForStreamAndGroup(
                stream: resolvedStream,
                groupName: state.profile.groupName,
                accessToken: token
            ), !rows.isEmpty {
                state.timetables = rows
                state.profile.stream = resolvedStream
                state.profile.lastSyncedVersion = versionInfo.version
                state.profile.lastSyncTimestamp = Date()
                scheduleUpdated = true

                let summary = versionInfo.changeSummary.isEmpty
                    ? "Your \(resolvedStream) (\(state.profile.groupName)) schedule updated automatically."
                    : versionInfo.changeSummary
                await NotificationScheduler.showImmediateNotification(
                    id: "sync_update_\(versionInfo.version)",
                    title: "Timetable Updated ✨",
                    body: summary
                )
            }
        }

        // Sync announcements
        if let remoteAnnouncements = await SupabaseClient.shared.fetchActiveAnnouncements(
            university: state.profile.university,
            stream: resolvedStream,
            accessToken: token
        ) {
            let existingReadIds = Set(state.announcements.filter { $0.isRead }.map { $0.id })
            let existingIds = Set(state.announcements.map { $0.id })
            let newlyArrived = remoteAnnouncements.filter { !existingIds.contains($0.id) }

            state.announcements = remoteAnnouncements.map { row in
                var item = row
                item.isRead = existingReadIds.contains(row.id)
                return item
            }

            for ann in newlyArrived.prefix(2) {
                let prefix = ann.priority.caseInsensitiveCompare("URGENT") == .orderedSame ? "URGENT: " : ""
                await NotificationScheduler.showImmediateNotification(
                    id: "ann_\(ann.id)",
                    title: "\(prefix)\(ann.title)",
                    body: ann.message.isEmpty ? ann.title : ann.message
                )
            }
        }

        LocalDataStore.shared.saveStateSynchronously(state)

        if scheduleUpdated {
            await NotificationScheduler.rescheduleAll(
                timetables: state.timetables,
                routines: state.routines,
                reminders: state.reminders,
                settings: state.settings
            )
        }

        return true
    }
}
