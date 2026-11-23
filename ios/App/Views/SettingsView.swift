import SwiftUI
import UIKit

struct SettingsView: View {
    @EnvironmentObject var store: StudySyncStore
    @StateObject private var player = SoundPlayerService.shared

    @State private var showSwitchProgram = false
    @State private var showReportError = false
    @State private var showSignOutConfirm = false
    @State private var showTermsSheet = false

    private var authStatusLabel: String {
        switch store.notificationAuthStatus {
        case .authorized, .provisional, .ephemeral: return "Enabled"
        case .denied: return "Denied (Open iOS Settings)"
        case .notDetermined: return "Not Requested Yet"
        @unknown default: return "Unknown"
        }
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Academic Profile & Session") {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(store.profile.name.isEmpty ? "Student" : store.profile.name)
                            .font(.headline)
                        Text("\(store.profile.university) • \(store.profile.stream) • \(store.profile.groupName)")
                            .font(.subheadline)
                            .foregroundColor(store.palette.primary)
                        Text(store.profile.isLoggedIn
                             ? "Signed in (Keychain-persisted across SideStore refreshes)"
                             : "Offline Mode (Local catalog active)")
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                    .padding(.vertical, 4)

                    Button("Switch University / Stream / Group") {
                        showSwitchProgram = true
                    }

                    Button {
                        store.manualSyncNow()
                    } label: {
                        HStack {
                            Label("Sync Timetable & News Now", systemImage: "arrow.triangle.2.circlepath")
                            Spacer()
                            if store.isSyncing {
                                ProgressView()
                            } else if store.profile.lastSyncedVersion > 0 {
                                Text("v\(store.profile.lastSyncedVersion)")
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                            }
                        }
                    }
                }

                Section("Notification Reliability & Budget") {
                    LabeledContent("Notification Permission", value: authStatusLabel)
                    LabeledContent("Scheduled Alerts", value: "\(store.pendingNotificationCount) / \(NotificationScheduler.maxPendingNotificationBudget)")

                    Button {
                        store.requestAndTestNotification()
                    } label: {
                        Label("Enable & Fire Test Alert (1s)", systemImage: "bell.badge.fill")
                    }

                    if store.notificationAuthStatus == .denied {
                        Button("Open iPhone Notification Settings") {
                            if let url = URL(string: UIApplication.openSettingsURLString) {
                                UIApplication.shared.open(url)
                            }
                        }
                    }
                }

                Section("Automatic Class Alerts") {
                    Toggle("Enable Automatic Class Alerts", isOn: Binding(
                        get: { store.settings.autoAcademicNotificationsEnabled },
                        set: { val in
                            var updated = store.settings
                            updated.autoAcademicNotificationsEnabled = val
                            store.updateNotificationSettings(updated)
                        }
                    ))

                    if store.settings.autoAcademicNotificationsEnabled {
                        settingToggle("At Class Start Time", get: { $0.notifyAtStartTime }) { $0.notifyAtStartTime = $1 }
                        settingToggle("30 Minutes Before", get: { $0.notifyThirtyMinBefore }) { $0.notifyThirtyMinBefore = $1 }
                        settingToggle("1 Hour Before", get: { $0.notifyOneHourBefore }) { $0.notifyOneHourBefore = $1 }
                        settingToggle("Morning Daily Briefing (07:00)", get: { $0.notifyDayMorning }) { $0.notifyDayMorning = $1 }
                        settingToggle("Previous Evening Briefing (19:00)", get: { $0.notifyPreviousEvening }) { $0.notifyPreviousEvening = $1 }
                        settingToggle("Post-Lecture Check-In Prompt", get: { $0.notifyAfterLectureEnd }) { $0.notifyAfterLectureEnd = $1 }
                    }
                }

                Section("Alert Sounds") {
                    soundPickerRow(
                        title: "Lecture Sound",
                        selection: Binding(
                            get: { store.settings.lectureSoundKey },
                            set: { val in
                                var updated = store.settings
                                updated.lectureSoundKey = val
                                store.updateNotificationSettings(updated)
                                player.playSound(key: val)
                            }
                        )
                    )
                    soundPickerRow(
                        title: "Tutorial Sound",
                        selection: Binding(
                            get: { store.settings.tutorialSoundKey },
                            set: { val in
                                var updated = store.settings
                                updated.tutorialSoundKey = val
                                store.updateNotificationSettings(updated)
                                player.playSound(key: val)
                            }
                        )
                    )
                }

                Section("Appearance") {
                    Picker("Theme Mode", selection: Binding(
                        get: { store.profile.themeMode },
                        set: { store.updateThemeMode($0) }
                    )) {
                        Text("Auto (Time of Day)").tag("AUTO_TIME")
                        Text("Light").tag("PERMANENT_LIGHT")
                        Text("Dark").tag("PERMANENT_DARK")
                    }
                }

                Section("Backup & Support") {
                    ShareLink(
                        item: store.exportScheduleJSON(),
                        subject: Text("Timetable Reminder Backup"),
                        message: Text("Schedule backup for \(store.profile.stream)")
                    ) {
                        Label("Export Schedule Backup (JSON)", systemImage: "square.and.arrow.up")
                    }

                    Button {
                        showReportError = true
                    } label: {
                        Label("Report Timetable Error / Adjustment", systemImage: "wrench.and.screwdriver")
                    }

                    Button {
                        showTermsSheet = true
                    } label: {
                        Label("Terms & Privacy Policy", systemImage: "doc.text")
                    }
                }

                Section("Sideload Auto-Sync Info") {
                    Text("Auth tokens persist in iOS Keychain (AfterFirstUnlock) across SideStore 7-day refreshes, and background fetch updates timetables automatically without rebuilding the IPA.")
                        .font(.caption)
                        .foregroundColor(.secondary)

                    Button(role: .destructive) {
                        showSignOutConfirm = true
                    } label: {
                        Label(store.profile.isLoggedIn ? "Sign Out" : "Reset Onboarding", systemImage: "rectangle.portrait.and.arrow.right")
                    }
                }
            }
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .sheet(isPresented: $showSwitchProgram) {
                SwitchProgramSheet().environmentObject(store)
            }
            .sheet(isPresented: $showReportError) {
                ReportErrorSheet(profile: store.profile, palette: store.palette)
            }
            .sheet(isPresented: $showTermsSheet) {
                TermsAndPrivacySheet(showAcceptButton: false, palette: store.palette, onAccept: {})
            }
            .alert("Sign Out?", isPresented: $showSignOutConfirm) {
                Button("Cancel", role: .cancel) {}
                Button("Confirm", role: .destructive) { store.signOut() }
            } message: {
                Text("This clears your Keychain login session and returns to onboarding.")
            }
        }
    }

    private func settingToggle(
        _ title: String,
        get: @escaping (AcademicNotificationSettings) -> Bool,
        set: @escaping (inout AcademicNotificationSettings, Bool) -> Void
    ) -> some View {
        Toggle(title, isOn: Binding(
            get: { get(store.settings) },
            set: { val in
                var copy = store.settings
                set(&copy, val)
                store.updateNotificationSettings(copy)
            }
        ))
    }

    private func soundPickerRow(title: String, selection: Binding<String>) -> some View {
        Picker(title, selection: selection) {
            ForEach(SoundCatalog.builtInSounds) { sound in
                Text(sound.displayName).tag(sound.key)
            }
        }
    }
}
