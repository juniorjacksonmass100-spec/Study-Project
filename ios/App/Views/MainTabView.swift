import SwiftUI

enum MainTab: Int, Hashable {
    case today = 0
    case timetable = 1
    case routines = 2
    case prepAndProgress = 3
    case settings = 4
}

struct MainTabView: View {
    @EnvironmentObject var store: StudySyncStore
    @State private var selectedTab: MainTab = .today
    @State private var routinesSubTab: Int = 0 // 0 = Routines, 1 = Reminders

    var body: some View {
        TabView(selection: $selectedTab) {
            DashboardView(
                selectedTab: $selectedTab,
                routinesSubTab: $routinesSubTab
            )
            .tabItem {
                Label("Today", systemImage: "house.fill")
            }
            .tag(MainTab.today)

            TimetableView()
                .tabItem {
                    Label("Timetable", systemImage: "calendar")
                }
                .tag(MainTab.timetable)

            RoutinesAndRemindersView(subTab: $routinesSubTab)
                .tabItem {
                    Label("Routines", systemImage: "alarm.fill")
                }
                .tag(MainTab.routines)

            PrepAndProgressView()
                .tabItem {
                    Label("Prep & Log", systemImage: "checklist")
                }
                .tag(MainTab.prepAndProgress)

            SettingsView()
                .tabItem {
                    Label("Settings", systemImage: "gearshape.fill")
                }
                .tag(MainTab.settings)
        }
        .tint(store.palette.primary)
        .overlay(alignment: .top) {
            if let toast = store.syncToastMessage {
                HStack(spacing: 8) {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundColor(.green)
                    Text(toast)
                        .font(.caption.weight(.semibold))
                        .foregroundColor(store.palette.textPrimary)
                        .lineLimit(2)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(.ultraThinMaterial)
                .clipShape(Capsule())
                .shadow(radius: 6)
                .padding(.top, 8)
                .transition(.move(edge: .top).combined(with: .opacity))
                .onAppear {
                    DispatchQueue.main.asyncAfter(deadline: .now() + 3.0) {
                        if store.syncToastMessage == toast {
                            withAnimation { store.syncToastMessage = nil }
                        }
                    }
                }
            }
        }
    }
}
