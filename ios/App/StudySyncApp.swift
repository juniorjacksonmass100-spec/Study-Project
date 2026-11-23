import SwiftUI
import UIKit
import UserNotifications

final class StudySyncAppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        NotificationScheduler.registerCategories()
        BackgroundSyncManager.register()
        BackgroundSyncManager.scheduleNextRefresh()
        return true
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        [.banner, .sound, .list]
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        let userInfo = response.notification.request.content.userInfo
        if let courseName = userInfo["checkin_course_name"] as? String, !courseName.isEmpty {
            let courseCode = (userInfo["checkin_course_code"] as? String) ?? ""
            let sessionType = (userInfo["checkin_session_type"] as? String) ?? "Lecture"
            await MainActor.run {
                StudySyncStore.shared.pendingCheckIn = PendingLectureCheckInTarget(
                    courseCode: courseCode,
                    courseName: courseName,
                    sessionType: sessionType
                )
            }
        }
    }
}

@main
struct StudySyncApp: App {
    @UIApplicationDelegateAdaptor(StudySyncAppDelegate.self) private var appDelegate
    @StateObject private var store = StudySyncStore.shared
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            RootContainerView()
                .environmentObject(store)
                .preferredColorScheme(store.palette.colorScheme)
                .onChange(of: scenePhase) { _, newPhase in
                    switch newPhase {
                    case .active:
                        store.nowDate = Date()
                        store.currentCategory = .current()
                        Task {
                            await store.refreshNotificationDiagnostics()
                            if store.profile.isOnboarded {
                                await store.checkForRemoteUpdates(notifyOnUpdate: false)
                            }
                        }
                    case .background:
                        BackgroundSyncManager.scheduleNextRefresh()
                    default:
                        break
                    }
                }
        }
    }
}

struct RootContainerView: View {
    @EnvironmentObject var store: StudySyncStore

    var body: some View {
        ZStack {
            store.palette.backgroundGradient
                .ignoresSafeArea()

            if store.profile.isOnboarded {
                MainTabView()
            } else {
                AuthOnboardingView()
            }
        }
        .sheet(item: $store.pendingCheckIn) { target in
            LectureCheckInSheet(target: target)
                .environmentObject(store)
        }
    }
}
