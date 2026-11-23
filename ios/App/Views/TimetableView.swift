import SwiftUI

struct TimetableView: View {
    @EnvironmentObject var store: StudySyncStore

    @State private var selectedDay: Int = min(max(ScheduleStateHelper.isoDayOfWeek(), 1), 6)
    @State private var searchQuery = ""
    @State private var showAddSessionSheet = false
    @State private var showSwitchSheet = false

    private let days: [(Int, String)] = [
        (1, "Mon"), (2, "Tue"), (3, "Wed"), (4, "Thu"), (5, "Fri"), (6, "Sat")
    ]

    private var filteredSessions: [TimetableSession] {
        let q = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return store.timetables
            .filter { item in
                guard item.dayOfWeek == selectedDay else { return false }
                if q.isEmpty { return true }
                return item.courseCode.lowercased().contains(q) ||
                    item.courseName.lowercased().contains(q) ||
                    item.room.lowercased().contains(q) ||
                    item.lecturer.lowercased().contains(q)
            }
            .sorted { $0.startTime < $1.startTime }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                HStack(spacing: 6) {
                    ForEach(days, id: \.0) { dayNum, shortName in
                        let selected = dayNum == selectedDay
                        let count = store.timetables.filter { $0.dayOfWeek == dayNum && $0.isEnabled }.count
                        Button {
                            selectedDay = dayNum
                        } label: {
                            VStack(spacing: 2) {
                                Text(shortName)
                                    .font(.caption.weight(.bold))
                                Text("\(count)")
                                    .font(.caption2)
                                    .opacity(0.85)
                            }
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(selected ? store.palette.primary : store.palette.cardBackground)
                            .foregroundColor(selected ? .white : store.palette.textPrimary)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal)

                ScrollView {
                    LazyVStack(spacing: 10) {
                        if filteredSessions.isEmpty {
                            ContentUnavailableView(
                                "No Sessions on \(ScheduleStateHelper.dayName(for: selectedDay))",
                                systemImage: "calendar.badge.checkmark",
                                description: Text("Tap + to add an extra study block or switch your stream.")
                            )
                            .padding(.top, 36)
                        } else {
                            ForEach(filteredSessions) { item in
                                HStack(alignment: .top, spacing: 10) {
                                    TimetableSessionCard(session: item, palette: store.palette) {
                                        store.pendingCheckIn = PendingLectureCheckInTarget(
                                            courseCode: item.courseCode,
                                            courseName: item.courseName,
                                            sessionType: item.type
                                        )
                                    }
                                    VStack(spacing: 8) {
                                        Button {
                                            store.toggleTimetableEnabled(item)
                                        } label: {
                                            Image(systemName: item.isEnabled ? "bell.fill" : "bell.slash")
                                                .foregroundColor(item.isEnabled ? store.palette.primary : store.palette.textSecondary)
                                                .frame(width: 36, height: 36)
                                                .background(store.palette.cardBackground)
                                                .clipShape(Circle())
                                        }
                                        .buttonStyle(.plain)

                                        if !item.isOfficialSynced {
                                            Button(role: .destructive) {
                                                store.deleteCustomTimetableSession(item)
                                            } label: {
                                                Image(systemName: "trash")
                                                    .font(.caption)
                                                    .frame(width: 32, height: 32)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    .padding(.horizontal)
                    .padding(.bottom, 20)
                }
            }
            .background(store.palette.backgroundGradient.ignoresSafeArea())
            .searchable(text: $searchQuery, prompt: "Filter module, room, or lecturer")
            .navigationTitle("\(store.profile.stream) (\(store.profile.groupName))")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("Switch") { showSwitchSheet = true }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        showAddSessionSheet = true
                    } label: {
                        Image(systemName: "plus.circle.fill")
                    }
                }
            }
            .sheet(isPresented: $showAddSessionSheet) {
                AddCustomSessionSheet(defaultDay: selectedDay)
                    .environmentObject(store)
            }
            .sheet(isPresented: $showSwitchSheet) {
                SwitchProgramSheet()
                    .environmentObject(store)
            }
        }
    }
}

private struct AddCustomSessionSheet: View {
    let defaultDay: Int
    @EnvironmentObject var store: StudySyncStore
    @Environment(\.dismiss) private var dismiss

    @State private var courseCode = ""
    @State private var courseName = ""
    @State private var room = ""
    @State private var lecturer = ""
    @State private var type = "Self Study"
    @State private var dayOfWeek: Int = 1
    @State private var startDate = Calendar.current.date(bySettingHour: 16, minute: 0, second: 0, of: Date()) ?? Date()
    @State private var endDate = Calendar.current.date(bySettingHour: 17, minute: 30, second: 0, of: Date()) ?? Date()

    var body: some View {
        NavigationStack {
            Form {
                Section("Class / Study Details") {
                    TextField("Course Code (e.g. AFU 07301)", text: $courseCode)
                    TextField("Module / Study Title", text: $courseName)
                    TextField("Room / Venue", text: $room)
                    TextField("Lecturer (optional)", text: $lecturer)
                    Picker("Type", selection: $type) {
                        ForEach(["Self Study", "Lecture", "Tutorial", "Practical Lab"], id: \.self) {
                            Text($0).tag($0)
                        }
                    }
                }
                Section("Timing") {
                    Picker("Day", selection: $dayOfWeek) {
                        ForEach(1...7, id: \.self) { d in
                            Text(ScheduleStateHelper.dayName(for: d)).tag(d)
                        }
                    }
                    DatePicker("Starts", selection: $startDate, displayedComponents: .hourAndMinute)
                    DatePicker("Ends", selection: $endDate, displayedComponents: .hourAndMinute)
                }
            }
            .navigationTitle("Add Extra Session")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        let startStr = ScheduleStateHelper.hhmmString(from: startDate)
                        let endStr = ScheduleStateHelper.hhmmString(from: endDate)
                        store.addCustomTimetableSession(TimetableSession(
                            stream: store.profile.stream,
                            groupName: store.profile.groupName,
                            dayOfWeek: dayOfWeek,
                            startTime: startStr,
                            endTime: endStr,
                            type: type,
                            courseCode: courseCode.isEmpty ? "STUDY" : courseCode.trimmingCharacters(in: .whitespaces),
                            courseName: courseName.trimmingCharacters(in: .whitespaces),
                            room: room.isEmpty ? "Library" : room.trimmingCharacters(in: .whitespaces),
                            lecturer: lecturer.trimmingCharacters(in: .whitespaces),
                            colorHex: "#00B894",
                            isEnabled: true,
                            isOfficialSynced: false
                        ))
                        dismiss()
                    }
                    .disabled(courseName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
            .onAppear { dayOfWeek = defaultDay }
        }
    }
}
