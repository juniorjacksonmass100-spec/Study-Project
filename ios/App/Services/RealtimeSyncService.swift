import Foundation

final class RealtimeSyncService: @unchecked Sendable {
    private var webSocketTask: URLSessionWebSocketTask?
    private var heartbeatTask: Task<Void, Never>?
    private var receiveTask: Task<Void, Never>?
    private var reconnectTask: Task<Void, Never>?
    private var isStarted = false
    private var reconnectAttempt = 0
    private var refCounter = 1
    private var currentToken: String?

    var onAnnouncementEvent: (@Sendable (AnnouncementItem, Bool) async -> Void)?
    var onAnnouncementRemoved: (@Sendable (String) async -> Void)?
    var onTimetableVersionChanged: (@Sendable (String, Int) async -> Void)?

    func start(accessToken: String?) {
        currentToken = accessToken
        guard !isStarted, SupabaseConfig.isConfigured else { return }
        isStarted = true
        connect()
    }

    func updateToken(_ accessToken: String?) {
        currentToken = accessToken
        if isStarted && webSocketTask == nil {
            connect()
        }
    }

    func stop() {
        isStarted = false
        heartbeatTask?.cancel()
        receiveTask?.cancel()
        reconnectTask?.cancel()
        webSocketTask?.cancel(with: .normalClosure, reason: nil)
        webSocketTask = nil
    }

    private func connect() {
        let httpUrl = SupabaseConfig.baseURL
        let anonKey = SupabaseConfig.anonKey
        guard httpUrl.hasPrefix("https://"), !anonKey.isEmpty else { return }

        let wsBase = "wss://" + httpUrl.dropFirst("https://".count)
        guard let url = URL(string: "\(wsBase)/realtime/v1/websocket?apikey=\(anonKey)&vsn=1.0.0") else {
            return
        }

        let task = URLSession.shared.webSocketTask(with: url)
        self.webSocketTask = task
        task.resume()
        reconnectAttempt = 0

        sendTableJoin(task: task, tableName: "announcements")
        sendTableJoin(task: task, tableName: "timetable_versions")
        startHeartbeat(task: task)
        startReceiveLoop(task: task)
    }

    private func sendTableJoin(task: URLSessionWebSocketTask, tableName: String) {
        var payload: [String: Any] = [
            "config": [
                "broadcast": ["self": true],
                "presence": ["key": ""],
                "postgres_changes": [
                    ["event": "*", "schema": "public", "table": tableName]
                ]
            ]
        ]
        if let token = currentToken, !token.isEmpty {
            payload["access_token"] = token
        }
        refCounter += 1
        let frame: [String: Any] = [
            "topic": "realtime:public:\(tableName)",
            "event": "phx_join",
            "payload": payload,
            "ref": "\(refCounter)"
        ]
        sendJSON(task: task, object: frame)
    }

    private func startHeartbeat(task: URLSessionWebSocketTask) {
        heartbeatTask?.cancel()
        heartbeatTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 25_000_000_000)
                guard let self, self.isStarted, self.webSocketTask === task else { break }
                self.refCounter += 1
                let beat: [String: Any] = [
                    "topic": "phoenix",
                    "event": "heartbeat",
                    "payload": [String: Any](),
                    "ref": "\(self.refCounter)"
                ]
                self.sendJSON(task: task, object: beat)
            }
        }
    }

    private func startReceiveLoop(task: URLSessionWebSocketTask) {
        receiveTask?.cancel()
        receiveTask = Task { [weak self] in
            while !Task.isCancelled {
                do {
                    let message = try await task.receive()
                    if case .string(let text) = message {
                        self?.handleIncomingMessage(text)
                    }
                } catch {
                    self?.handleDisconnect(task: task)
                    break
                }
            }
        }
    }

    private func handleDisconnect(task: URLSessionWebSocketTask) {
        guard webSocketTask === task else { return }
        webSocketTask = nil
        heartbeatTask?.cancel()
        scheduleReconnect()
    }

    private func scheduleReconnect() {
        guard isStarted else { return }
        reconnectTask?.cancel()
        let seconds: UInt64 = switch reconnectAttempt {
        case 0: 3
        case 1: 10
        default: 30
        }
        reconnectAttempt += 1
        reconnectTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: seconds * 1_000_000_000)
            guard let self, self.isStarted else { return }
            self.connect()
        }
    }

    private func sendJSON(task: URLSessionWebSocketTask, object: [String: Any]) {
        guard let data = try? JSONSerialization.data(withJSONObject: object),
              let text = String(data: data, encoding: .utf8) else { return }
        task.send(.string(text)) { _ in }
    }

    private func handleIncomingMessage(_ raw: String) {
        guard let data = raw.data(using: .utf8),
              let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any],
              (json["event"] as? String) == "postgres_changes",
              let payload = json["payload"] as? [String: Any],
              let eventData = payload["data"] as? [String: Any] else {
            return
        }

        let changeType = (eventData["type"] as? String) ?? ""
        let tableName = (eventData["table"] as? String) ?? ""
        let topic = (json["topic"] as? String) ?? ""

        if tableName == "timetable_versions" || topic.hasSuffix(":timetable_versions") {
            guard changeType == "INSERT" || changeType == "UPDATE",
                  let record = eventData["record"] as? [String: Any],
                  let stream = (record["stream"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines),
                  !stream.isEmpty else {
                return
            }
            let version = (record["version"] as? Int) ?? (record["version"] as? NSNumber)?.intValue ?? 0
            if version > 0 {
                let callback = onTimetableVersionChanged
                Task { await callback?(stream, version) }
            }
            return
        }

        guard tableName == "announcements" || topic.hasSuffix(":announcements") else { return }

        if changeType == "DELETE" {
            let oldRecord = eventData["old_record"] as? [String: Any]
            let record = eventData["record"] as? [String: Any]
            let deletedId = ((oldRecord?["id"] as? String) ?? (record?["id"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            if !deletedId.isEmpty {
                let callback = onAnnouncementRemoved
                Task { await callback?(deletedId) }
            }
            return
        }

        guard changeType == "INSERT" || changeType == "UPDATE",
              let record = eventData["record"] as? [String: Any],
              let id = (record["id"] as? String), !id.isEmpty else {
            return
        }

        let nowMillis = Int64(Date().timeIntervalSince1970 * 1000)
        let expires = (record["expires_at_millis"] as? Int64) ?? (record["expires_at_millis"] as? NSNumber)?.int64Value ?? 0
        let isActive = (record["is_active"] as? Bool) ?? true

        if !isActive || (expires > 0 && expires <= nowMillis) {
            let callback = onAnnouncementRemoved
            Task { await callback?(id) }
            return
        }

        let title = ((record["title"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        guard !title.isEmpty else { return }
        let message = ((record["message"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let targetUni = ((record["target_university"] as? String) ?? "ALL").trimmingCharacters(in: .whitespacesAndNewlines)
        let targetStream = ((record["target_stream"] as? String) ?? "ALL").trimmingCharacters(in: .whitespacesAndNewlines)
        let created = (record["created_at_millis"] as? Int64) ?? (record["created_at_millis"] as? NSNumber)?.int64Value ?? nowMillis

        let entity = AnnouncementItem(
            id: id,
            title: title,
            message: message,
            priority: ((record["priority"] as? String) ?? "NORMAL").uppercased(),
            targetUniversity: targetUni.isEmpty ? "ALL" : targetUni,
            targetStream: targetStream.isEmpty ? "ALL" : targetStream,
            createdAtMillis: created,
            expiresAtMillis: expires,
            isActive: true,
            isRead: false
        )
        let callback = onAnnouncementEvent
        Task { await callback?(entity, changeType == "INSERT") }
    }
}
