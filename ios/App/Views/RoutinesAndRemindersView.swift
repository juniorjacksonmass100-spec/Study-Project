import SwiftUI

struct RoutinesAndRemindersView: View {
    @EnvironmentObject var store: StudySyncStore
    @Binding var subTab: Int

    @State private var showAddRoutineSheet = false
    @State private var showAddReminderSheet = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                Picker("Section", selection: $subTab) {
                    Text("Daily Routine (\(store.activeRoutines.count))").tag(0)
                    Text("Tasks & Exams (\(store.reminders.count))").tag(1)
                }
                .pickerStyle(.segmented)
                .padding(.horizontal)

                if subTab == 0 {
                    routinesList
                } else {
                    remindersList
                }
            }
            .background(store.palette.backgroundGradient.ignoresSafeArea())
            .navigationTitle(subTab == 0 ? "Daily Routine" : "Tasks & Deadlines")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if subTab == 0 && !store.activeRoutines.isEmpty {
                    ToolbarItem(placement: .topBarLeading) {
                        Button("Reset") { store.resetAllRoutines() }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        if subTab == 0 { showAddRoutineSheet = true } else { showAddReminderSheet = true }
                    } label: {
                        Image(systemName: "plus.circle.fill")
                    }
                }
            }
            .sheet(isPresented: $showAddRoutineSheet) {
                AddRoutineSheet().environmentObject(store)
            }
            .sheet(isPresented: $showAddReminderSheet) {
                AddReminderSheet().environmentObject(store)
            }
        }
    }

    private var routinesList: some View {
        ScrollView {
            LazyVStack(spacing: 10) {
                if store.activeRoutines.isEmpty {
                    ContentUnavailableView(
                        "No Daily Routines Yet",
                        systemImage: "alarm",
                        description: Text("Add recurring study, devotion, or fitness routines synced across your devices.")
                    )
                    .padding(.top, 40)
                } else {
                    ForEach(store.activeRoutines) { routine in
                        HStack(spacing: 12) {
                            Button {
                                store.toggleRoutineCompleted(routine)
                            } label: {
                                Image(systemName: routine.isCompleted ? "checkmark.circle.fill" : "circle")
                                    .font(.title3)
                                    .foregroundColor(routine.isCompleted ? .green : store.palette.primary)
                            }
                            .buttonStyle(.plain)

                            VStack(alignment: .leading, spacing: 3) {
                                Text(routine.title)
                                    .font(.subheadline.weight(.bold))
                                    .strikethrough(routine.isCompleted)
                                    .foregroundColor(store.palette.textPrimary)
                                let dayStr = routine.dayOfWeek == 0 ? "Every day" : ScheduleStateHelper.dayName(for: routine.dayOfWeek)
                                Text("\(dayStr) • \(routine.startTime) – \(routine.endTime) • \(routine.category)")
                                    .font(.caption2)
                                    .foregroundColor(store.palette.textSecondary)
                            }
                            Spacer()

                            Button(role: .destructive) {
                                store.deleteRoutine(routine)
                            } label: {
                                Image(systemName: "trash")
                                    .font(.caption)
                                    .foregroundColor(.red.opacity(0.8))
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(12)
                        .background(store.palette.cardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(store.palette.cardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 16))
                    }
                }
            }
            .padding()
        }
    }

    private var remindersList: some View {
        ScrollView {
            LazyVStack(spacing: 10) {
                if store.reminders.isEmpty {
                    ContentUnavailableView(
                        "No Tasks or Deadlines",
                        systemImage: "bell.badge",
                        description: Text("Tap + to schedule an assignment, quiz, or exam alert.")
                    )
                    .padding(.top, 40)
                } else {
                    ForEach(store.reminders.sorted { $0.dueDate < $1.dueDate }) { task in
                        HStack(spacing: 12) {
                            Button {
                                store.toggleReminderCompleted(task)
                            } label: {
                                Image(systemName: task.isCompleted ? "checkmark.circle.fill" : "circle")
                                    .font(.title3)
                                    .foregroundColor(task.isCompleted ? .green : store.palette.primary)
                            }
                            .buttonStyle(.plain)

                            VStack(alignment: .leading, spacing: 3) {
                                Text(task.title)
                                    .font(.subheadline.weight(.bold))
                                    .strikethrough(task.isCompleted)
                                    .foregroundColor(store.palette.textPrimary)
                                Text("\(task.category) • Due \(task.dueDate.formatted(date: .abbreviated, time: .shortened))")
                                    .font(.caption2)
                                    .foregroundColor(store.palette.textSecondary)
                                if !task.details.isEmpty {
                                    Text(task.details)
                                        .font(.caption2)
                                        .foregroundColor(store.palette.textSecondary)
                                        .lineLimit(2)
                                }
                            }
                            Spacer()

                            Button(role: .destructive) {
                                store.deleteReminder(task)
                            } label: {
                                Image(systemName: "trash")
                                    .font(.caption)
                                    .foregroundColor(.red.opacity(0.8))
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(12)
                        .background(store.palette.cardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(store.palette.cardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 16))
                    }
                }
            }
            .padding()
        }
    }
}

private struct AddRoutineSheet: View {
    @EnvironmentObject var store: StudySyncStore
    @StateObject private var player = SoundPlayerService.shared
    @Environment(\.dismiss) private var dismiss

    @State private var title = ""
    @State private var category = "Study"
    @State private var dayOfWeek = 0
    @State private var priority = "MEDIUM"
    @State private var soundKey = "sound_morning_chime"
    @State private var startDate = Calendar.current.date(bySettingHour: 7, minute: 0, second: 0, of: Date()) ?? Date()
    @State private var endDate = Calendar.current.date(bySettingHour: 8, minute: 0, second: 0, of: Date()) ?? Date()

    var body: some View {
        NavigationStack {
            Form {
                Section("Routine") {
                    TextField("Title (e.g. Morning Revision)", text: $title)
                    Picker("Category", selection: $category) {
                        ForEach(["Study", "Devotion", "Fitness", "Personal", "Sleep"], id: \.self) { Text($0) }
                    }
                    Picker("Schedule", selection: $dayOfWeek) {
                        Text("Every day").tag(0)
                        ForEach(1...7, id: \.self) { d in
                            Text(ScheduleStateHelper.dayName(for: d)).tag(d)
                        }
                    }
                    DatePicker("Starts", selection: $startDate, displayedComponents: .hourAndMinute)
                    DatePicker("Ends", selection: $endDate, displayedComponents: .hourAndMinute)
                    Picker("Priority", selection: $priority) {
                        ForEach(["HIGH", "MEDIUM", "LOW"], id: \.self) { Text($0) }
                    }
                }
                Section("Notification Sound") {
                    Picker("Alert Sound", selection: $soundKey) {
                        ForEach(SoundCatalog.builtInSounds) { s in
                            Text(s.displayName).tag(s.key)
                        }
                    }
                    Button {
                        player.playSound(key: soundKey)
                    } label: {
                        Label("Preview Sound", systemImage: "speaker.wave.2.fill")
                    }
                }
            }
            .navigationTitle("Add Routine")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        store.addRoutine(
                            title: title,
                            category: category,
                            dayOfWeek: dayOfWeek,
                            startTime: ScheduleStateHelper.hhmmString(from: startDate),
                            endTime: ScheduleStateHelper.hhmmString(from: endDate),
                            priority: priority,
                            soundKey: soundKey
                        )
                        dismiss()
                    }
                    .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
        }
    }
}

private struct AddReminderSheet: View {
    @EnvironmentObject var store: StudySyncStore
    @StateObject private var player = SoundPlayerService.shared
    @Environment(\.dismiss) private var dismiss

    @State private var title = ""
    @State private var details = ""
    @State private var category = "Assignment"
    @State private var priority = "HIGH"
    @State private var soundKey = "sound_cute_notification"
    @State private var dueDate = Date().addingTimeInterval(3600 * 24)

    var body: some View {
        NavigationStack {
            Form {
                Section("Task / Deadline") {
                    TextField("Title (e.g. Econometrics Assignment 2)", text: $title)
                    TextField("Notes / Venue / Submission link", text: $details)
                    Picker("Category", selection: $category) {
                        ForEach(["Assignment", "Exam / CAT", "Project", "Personal"], id: \.self) { Text($0) }
                    }
                    DatePicker("Due Date & Time", selection: $dueDate, in: Date()...)
                    Picker("Priority", selection: $priority) {
                        ForEach(["HIGH", "MEDIUM", "LOW"], id: \.self) { Text($0) }
                    }
                }
                Section("Alert Sound") {
                    Picker("Sound", selection: $soundKey) {
                        ForEach(SoundCatalog.builtInSounds) { s in
                            Text(s.displayName).tag(s.key)
                        }
                    }
                    Button {
                        player.playSound(key: soundKey)
                    } label: {
                        Label("Preview Sound", systemImage: "speaker.wave.2.fill")
                    }
                }
            }
            .navigationTitle("New Reminder")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        store.addReminder(
                            title: title,
                            details: details,
                            category: category,
                            dueDate: dueDate,
                            priority: priority,
                            soundKey: soundKey
                        )
                        dismiss()
                    }
                    .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
        }
    }
}
