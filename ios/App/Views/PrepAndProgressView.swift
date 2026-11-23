import SwiftUI

struct PrepAndProgressView: View {
    @EnvironmentObject var store: StudySyncStore
    @State private var selectedSection = 0 // 0 = Prep Checklists, 1 = Check-In Log

    private var groupedPreps: [(String, [PreparationChecklistItem])] {
        Dictionary(grouping: store.preparations) { $0.courseCode }
            .sorted { $0.key < $1.key }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                Picker("View", selection: $selectedSection) {
                    Text("Prep Checklists").tag(0)
                    Text("Check-Ins (\(store.lectureCheckIns.count))").tag(1)
                }
                .pickerStyle(.segmented)
                .padding(.horizontal)

                if selectedSection == 0 {
                    prepListView
                } else {
                    checkInLogView
                }
            }
            .background(store.palette.backgroundGradient.ignoresSafeArea())
            .navigationTitle("Preparation & Progress")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var prepListView: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 14) {
                let completed = store.preparations.filter { $0.isCompleted }.count
                let total = max(store.preparations.count, 1)
                VStack(alignment: .leading, spacing: 6) {
                    Text("Readiness: \(completed) of \(store.preparations.count) items ready")
                        .font(.subheadline.weight(.bold))
                        .foregroundColor(store.palette.textPrimary)
                    ProgressView(value: Double(completed), total: Double(total))
                        .tint(store.palette.primary)
                }
                .padding(14)
                .background(store.palette.cardBackground)
                .clipShape(RoundedRectangle(cornerRadius: 16))

                if groupedPreps.isEmpty {
                    ContentUnavailableView(
                        "No Preparation Checklists",
                        systemImage: "backpack",
                        description: Text("Checklists generate automatically once your programme timetable loads.")
                    )
                } else {
                    ForEach(groupedPreps, id: \.0) { courseCode, items in
                        VStack(alignment: .leading, spacing: 8) {
                            Text(courseCode)
                                .font(.caption.weight(.heavy))
                                .foregroundColor(store.palette.primary)
                            ForEach(items) { prep in
                                Button {
                                    store.togglePreparation(prep)
                                } label: {
                                    HStack(spacing: 10) {
                                        Image(systemName: prep.isCompleted ? "checkmark.square.fill" : "square")
                                            .foregroundColor(prep.isCompleted ? .green : store.palette.textSecondary)
                                        Text(prep.title)
                                            .font(.subheadline)
                                            .strikethrough(prep.isCompleted)
                                            .foregroundColor(store.palette.textPrimary)
                                            .multilineTextAlignment(.leading)
                                        Spacer()
                                        Text(prep.category)
                                            .font(.caption2)
                                            .foregroundColor(store.palette.textSecondary)
                                    }
                                    .padding(.vertical, 4)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(14)
                        .background(store.palette.cardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(store.palette.cardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 16))
                    }
                }
            }
            .padding()
        }
    }

    private var checkInLogView: some View {
        ScrollView {
            LazyVStack(spacing: 10) {
                if store.lectureCheckIns.isEmpty {
                    ContentUnavailableView(
                        "No Lecture Check-Ins Yet",
                        systemImage: "star.bubble",
                        description: Text("Tap any lecture card on Home or rate after a post-class notification to log takeaways.")
                    )
                    .padding(.top, 40)
                } else {
                    ForEach(store.lectureCheckIns) { entry in
                        VStack(alignment: .leading, spacing: 4) {
                            HStack {
                                Text("\(entry.courseName) (\(entry.courseCode))")
                                    .font(.subheadline.weight(.bold))
                                    .foregroundColor(store.palette.textPrimary)
                                Spacer()
                                Text(entry.rating)
                                    .font(.caption.weight(.bold))
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .background(store.palette.primaryContainer)
                                    .foregroundColor(store.palette.onPrimaryContainer)
                                    .clipShape(Capsule())
                            }
                            Text("\(entry.sessionType) • \(entry.createdAt.formatted(date: .abbreviated, time: .shortened))")
                                .font(.caption2)
                                .foregroundColor(store.palette.textSecondary)
                            if !entry.note.isEmpty {
                                Text(entry.note)
                                    .font(.caption)
                                    .foregroundColor(store.palette.textPrimary)
                                    .padding(.top, 2)
                            }
                        }
                        .padding(12)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(store.palette.cardBackground)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(store.palette.cardBorder, lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    }
                }
            }
            .padding()
        }
    }
}
