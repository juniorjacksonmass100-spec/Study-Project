import SwiftUI

struct DashboardView: View {
    @EnvironmentObject var store: StudySyncStore
    @Binding var selectedTab: MainTab
    @Binding var routinesSubTab: Int

    @State private var showSwitchProgramSheet = false
    @State private var showNewsSheet = false
    @State private var showReportErrorSheet = false
    @State private var showSignOutAlert = false

    private var currentIsoDay: Int {
        ScheduleStateHelper.isoDayOfWeek(from: store.nowDate)
    }

    private var currentHHmm: String {
        ScheduleStateHelper.hhmmString(from: store.nowDate)
    }

    private var todayClasses: [TimetableSession] {
        store.timetables
            .filter { $0.dayOfWeek == currentIsoDay && $0.isEnabled }
            .sorted { $0.startTime < $1.startTime }
    }

    private var heroState: HeroScheduleState {
        ScheduleStateHelper.computeHeroState(
            allTimetables: store.timetables,
            currentDayOfWeek: currentIsoDay,
            currentTimeStr: currentHHmm
        )
    }

    private var formattedHeaderDate: String {
        let fmt = DateFormatter()
        fmt.dateFormat = "EEE, d MMM yyyy • h:mm a"
        return fmt.string(from: store.nowDate)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    headerCard
                    newsTickerCard
                    heroScheduleCard
                    dailyMetricsRow
                    quickActionsSection
                    todayTimelineSection
                    DeveloperContactCard(palette: store.palette)
                }
                .padding()
                .frame(maxWidth: 680)
                .frame(maxWidth: .infinity)
            }
            .background(store.palette.backgroundGradient.ignoresSafeArea())
            .navigationBarHidden(true)
        }
        .sheet(isPresented: $showSwitchProgramSheet) {
            SwitchProgramSheet()
                .environmentObject(store)
        }
        .sheet(isPresented: $showNewsSheet) {
            CampusNewsSheet()
                .environmentObject(store)
        }
        .sheet(isPresented: $showReportErrorSheet) {
            ReportErrorSheet(profile: store.profile, palette: store.palette)
        }
        .alert("Sign Out", isPresented: $showSignOutAlert) {
            Button("Cancel", role: .cancel) {}
            Button("Sign Out", role: .destructive) { store.signOut() }
        } message: {
            Text("Sign out of your synced account on this iPhone?")
        }
    }

    private var headerCard: some View {
        HStack(spacing: 12) {
            ZStack {
                Circle()
                    .fill(store.palette.primary.opacity(0.18))
                    .frame(width: 52, height: 52)
                Text(store.currentCategory.icon)
                    .font(.title2)
            }

            VStack(alignment: .leading, spacing: 3) {
                Text(store.currentCategory.greeting(name: store.profile.name))
                    .font(.subheadline.weight(.bold))
                    .foregroundColor(store.palette.textPrimary)
                    .lineLimit(2)
                HStack(spacing: 6) {
                    Text("\(store.profile.university) • \(store.profile.stream) (\(store.profile.groupName))")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(store.palette.primary)
                    Button("Switch") {
                        showSwitchProgramSheet = true
                    }
                    .font(.caption2.weight(.bold))
                    .padding(.horizontal, 7)
                    .padding(.vertical, 2)
                    .background(store.palette.primary.opacity(0.14))
                    .foregroundColor(store.palette.primary)
                    .clipShape(Capsule())
                }
                Text(formattedHeaderDate)
                    .font(.caption2)
                    .foregroundColor(store.palette.textSecondary)
            }
            Spacer()

            Button {
                store.manualSyncNow()
            } label: {
                if store.isSyncing {
                    ProgressView().frame(width: 36, height: 36)
                } else {
                    Image(systemName: "arrow.triangle.2.circlepath")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundColor(store.palette.primary)
                        .frame(width: 36, height: 36)
                        .background(store.palette.primary.opacity(0.12))
                        .clipShape(Circle())
                }
            }
            .accessibilityLabel("Sync timetable now")
        }
    }

    @ViewBuilder
    private var newsTickerCard: some View {
        Button {
            showNewsSheet = true
        } label: {
            HStack(spacing: 10) {
                Image(systemName: "megaphone.fill")
                    .foregroundColor(store.unreadAnnouncementCount > 0 ? .orange : store.palette.primary)
                if let latest = store.visibleAnnouncements.first {
                    VStack(alignment: .leading, spacing: 1) {
                        Text(latest.title)
                            .font(.caption.weight(.bold))
                            .foregroundColor(store.palette.textPrimary)
                            .lineLimit(1)
                        Text(latest.message.isEmpty ? "Tap to read campus announcement" : latest.message)
                            .font(.caption2)
                            .foregroundColor(store.palette.textSecondary)
                            .lineLimit(1)
                    }
                } else {
                    Text("Campus News & Live Notices • Tap to view")
                        .font(.caption.weight(.medium))
                        .foregroundColor(store.palette.textSecondary)
                }
                Spacer()
                if store.unreadAnnouncementCount > 0 {
                    Text("\(store.unreadAnnouncementCount)")
                        .font(.caption2.weight(.bold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 2)
                        .background(Color.red)
                        .clipShape(Capsule())
                }
                Image(systemName: "chevron.right")
                    .font(.caption2)
                    .foregroundColor(store.palette.textSecondary)
            }
            .padding(12)
            .background(store.palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(store.palette.cardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private var heroScheduleCard: some View {
        switch heroState {
        case .upcomingOrActive(let item, let isLiveNow):
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text(isLiveNow ? "LIVE SESSION NOW" : "NEXT UP TODAY")
                        .font(.caption2.weight(.heavy))
                        .foregroundColor(.white)
                        .padding(.horizontal, 9)
                        .padding(.vertical, 4)
                        .background(isLiveNow ? Color.green : store.palette.primary)
                        .clipShape(Capsule())
                    Spacer()
                    Text("\(item.startTime) – \(item.endTime)")
                        .font(.caption.weight(.bold))
                        .foregroundColor(store.palette.primary)
                }
                Text(item.courseName)
                    .font(.title3.weight(.bold))
                    .foregroundColor(store.palette.textPrimary)
                HStack(spacing: 12) {
                    Label(item.courseCode, systemImage: "book.closed.fill")
                    Label(item.room.isEmpty ? "TBA" : item.room, systemImage: "mappin.and.ellipse")
                    Label(item.type, systemImage: "tag.fill")
                }
                .font(.caption)
                .foregroundColor(store.palette.textSecondary)

                if !item.lecturer.isEmpty {
                    Label(item.lecturer, systemImage: "person.fill")
                        .font(.caption)
                        .foregroundColor(store.palette.textSecondary)
                }

                Button {
                    store.pendingCheckIn = PendingLectureCheckInTarget(
                        courseCode: item.courseCode,
                        courseName: item.courseName,
                        sessionType: item.type
                    )
                } label: {
                    Label("Quick Lecture Check-In", systemImage: "star.bubble.fill")
                        .font(.caption.weight(.bold))
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(store.palette.primary.opacity(0.14))
                        .foregroundColor(store.palette.primary)
                        .clipShape(Capsule())
                }
                .buttonStyle(.plain)
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(store.palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(store.palette.primary.opacity(0.35), lineWidth: 1.5))
            .clipShape(RoundedRectangle(cornerRadius: 20))

        case .allDoneForToday(let count, let nextDay, let nextClass):
            VStack(alignment: .leading, spacing: 8) {
                Text("ALL DONE FOR TODAY 🎉")
                    .font(.caption2.weight(.heavy))
                    .foregroundColor(.green)
                Text("You completed all \(count) scheduled session\(count == 1 ? "" : "s") today!")
                    .font(.headline)
                    .foregroundColor(store.palette.textPrimary)
                if let nextDay, let nextClass {
                    Text("Next up \(nextDay): \(nextClass.courseName) at \(nextClass.startTime) (\(nextClass.room))")
                        .font(.caption)
                        .foregroundColor(store.palette.textSecondary)
                }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(store.palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color.green.opacity(0.35), lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 20))

        case .noClassesToday(let nextDay, let nextClass):
            VStack(alignment: .leading, spacing: 8) {
                Text("NO CLASSES TODAY ☀️")
                    .font(.caption2.weight(.heavy))
                    .foregroundColor(store.palette.primary)
                Text("Free study day — focus on your routines & preparation.")
                    .font(.headline)
                    .foregroundColor(store.palette.textPrimary)
                if let nextDay, let nextClass {
                    Text("Next class \(nextDay): \(nextClass.courseName) at \(nextClass.startTime) (\(nextClass.room))")
                        .font(.caption)
                        .foregroundColor(store.palette.textSecondary)
                }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(store.palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(store.palette.cardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 20))
        }
    }

    private var dailyMetricsRow: some View {
        let lectureCount = todayClasses.filter {
            $0.type.caseInsensitiveCompare("Lecture") == .orderedSame ||
            $0.type.caseInsensitiveCompare("Theory") == .orderedSame
        }.count
        let tutorialCount = todayClasses.filter {
            $0.type.caseInsensitiveCompare("Tutorial") == .orderedSame ||
            $0.type.localizedCaseInsensitiveContains("Practical")
        }.count
        let pendingTasks = store.reminders.filter { !$0.isCompleted }.count

        return HStack(spacing: 10) {
            metricTile(value: "\(lectureCount)", label: "Lectures", icon: "🎓")
            metricTile(value: "\(tutorialCount)", label: "Tutorials", icon: "🧪")
            metricTile(value: "\(pendingTasks)", label: "Tasks Due", icon: "🔔")
        }
    }

    private func metricTile(value: String, label: String, icon: String) -> some View {
        VStack(spacing: 4) {
            Text(icon).font(.title3)
            Text(value)
                .font(.headline.weight(.bold))
                .foregroundColor(store.palette.textPrimary)
            Text(label)
                .font(.caption2)
                .foregroundColor(store.palette.textSecondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .background(store.palette.cardBackground)
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(store.palette.cardBorder, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private var quickActionsSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Quick Actions")
                .font(.headline)
                .foregroundColor(store.palette.textPrimary)

            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 3), spacing: 10) {
                quickActionTile(icon: "📅", title: "Timetable") { selectedTab = .timetable }
                quickActionTile(icon: "🎒", title: "Preparation") { selectedTab = .prepAndProgress }
                quickActionTile(icon: "🔔", title: "Tasks") {
                    routinesSubTab = 1
                    selectedTab = .routines
                }
                quickActionTile(icon: "⏰", title: "Routines") {
                    routinesSubTab = 0
                    selectedTab = .routines
                }
                quickActionTile(icon: "🛠️", title: "Report Error", badge: "DIRECT") {
                    showReportErrorSheet = true
                }
                quickActionTile(icon: "⚙️", title: "Settings") { selectedTab = .settings }
            }
        }
    }

    private func quickActionTile(icon: String, title: String, badge: String? = nil, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            ZStack(alignment: .topTrailing) {
                VStack(spacing: 6) {
                    Text(icon).font(.title2)
                    Text(title)
                        .font(.caption.weight(.semibold))
                        .foregroundColor(store.palette.textPrimary)
                        .lineLimit(1)
                }
                .frame(maxWidth: .infinity, minHeight: 72)
                .padding(.horizontal, 6)

                if let badge {
                    Text(badge)
                        .font(.system(size: 8, weight: .heavy))
                        .foregroundColor(.whatsAppGreen)
                        .padding(.horizontal, 5)
                        .padding(.vertical, 2)
                        .background(Color.whatsAppGreen.opacity(0.16))
                        .clipShape(RoundedRectangle(cornerRadius: 5))
                        .padding(6)
                }
            }
            .background(store.palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(badge != nil ? Color.whatsAppGreen.opacity(0.4) : store.palette.cardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }

    private var todayTimelineSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("Today's Timeline (\(ScheduleStateHelper.dayName(for: currentIsoDay)))")
                    .font(.headline)
                    .foregroundColor(store.palette.textPrimary)
                Spacer()
                Button("Full Week") { selectedTab = .timetable }
                    .font(.caption.weight(.semibold))
                    .foregroundColor(store.palette.primary)
            }

            if todayClasses.isEmpty {
                Text("No classes scheduled for \(ScheduleStateHelper.dayName(for: currentIsoDay)).")
                    .font(.subheadline)
                    .foregroundColor(store.palette.textSecondary)
                    .padding()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(store.palette.cardBackground)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
            } else {
                ForEach(todayClasses) { item in
                    TimetableSessionCard(session: item, palette: store.palette) {
                        store.pendingCheckIn = PendingLectureCheckInTarget(
                            courseCode: item.courseCode,
                            courseName: item.courseName,
                            sessionType: item.type
                        )
                    }
                }
            }
        }
    }
}

struct TimetableSessionCard: View {
    let session: TimetableSession
    let palette: TimeThemePalette
    var onTap: (() -> Void)? = nil

    var body: some View {
        Button {
            onTap?()
        } label: {
            HStack(spacing: 12) {
                RoundedRectangle(cornerRadius: 4)
                    .fill(Color(hexString: session.colorHex, fallback: palette.primary))
                    .frame(width: 5)

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text("\(session.startTime) – \(session.endTime)")
                            .font(.caption.weight(.bold))
                            .foregroundColor(palette.primary)
                        Spacer()
                        Text(session.type)
                            .font(.caption2.weight(.semibold))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 2)
                            .background(palette.surfaceVariant)
                            .foregroundColor(palette.textSecondary)
                            .clipShape(Capsule())
                    }
                    Text(session.courseName)
                        .font(.subheadline.weight(.bold))
                        .foregroundColor(palette.textPrimary)
                        .multilineTextAlignment(.leading)

                    HStack(spacing: 10) {
                        Label(session.courseCode, systemImage: "book")
                        Label(session.room.isEmpty ? "TBA" : session.room, systemImage: "mappin")
                    }
                    .font(.caption2)
                    .foregroundColor(palette.textSecondary)

                    if !session.lecturer.isEmpty {
                        Label(session.lecturer, systemImage: "person")
                            .font(.caption2)
                            .foregroundColor(palette.textSecondary)
                    }
                }
            }
            .padding(12)
            .background(palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.cardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }
}

struct SwitchProgramSheet: View {
    @EnvironmentObject var store: StudySyncStore
    @Environment(\.dismiss) private var dismiss
    @State private var selection: ProgramSelection = .empty

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    CascadingProgramSelectorView(
                        programs: store.programs,
                        selection: $selection,
                        palette: store.palette
                    )

                    Button {
                        store.switchProgram(selection)
                        dismiss()
                    } label: {
                        Text("Apply & Sync Timetable")
                            .font(.headline)
                            .frame(maxWidth: .infinity, minHeight: 50)
                            .background(store.palette.primary)
                            .foregroundColor(.white)
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                    }
                    .buttonStyle(.plain)
                }
                .padding()
            }
            .navigationTitle("Switch Programme / Group")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
            }
            .onAppear {
                selection = BundledCatalogLoader.resolveSelection(from: store.programs, profile: store.profile)
            }
        }
    }
}
