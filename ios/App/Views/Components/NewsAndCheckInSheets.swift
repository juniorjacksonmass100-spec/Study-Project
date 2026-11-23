import SwiftUI

struct CampusNewsSheet: View {
    @EnvironmentObject var store: StudySyncStore
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                if store.visibleAnnouncements.isEmpty {
                    ContentUnavailableView(
                        "All Caught Up",
                        systemImage: "megaphone.fill",
                        description: Text("No active campus announcements or timetable alerts for \(store.profile.stream) right now.")
                    )
                } else {
                    ForEach(store.visibleAnnouncements) { ann in
                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                if ann.priority.caseInsensitiveCompare("URGENT") == .orderedSame {
                                    Text("URGENT")
                                        .font(.caption2.weight(.heavy))
                                        .foregroundColor(.white)
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 3)
                                        .background(Color.red)
                                        .clipShape(Capsule())
                                }
                                Text(ann.targetStream == "ALL" ? "Campus News (\(ann.targetUniversity))" : ann.targetStream)
                                    .font(.caption2.weight(.semibold))
                                    .foregroundColor(store.palette.primary)
                                Spacer()
                            }
                            Text(ann.title)
                                .font(.headline)
                                .foregroundColor(store.palette.textPrimary)
                            if !ann.message.isEmpty {
                                Text(ann.message)
                                    .font(.subheadline)
                                    .foregroundColor(store.palette.textSecondary)
                            }
                        }
                        .padding(.vertical, 6)
                    }
                }
            }
            .navigationTitle("Campus News & Alerts")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") {
                        store.markAllAnnouncementsRead()
                        dismiss()
                    }
                }
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        Task { await store.syncAnnouncements(notifyUnread: false) }
                    } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                }
            }
            .onAppear {
                store.markAllAnnouncementsRead()
            }
        }
    }
}

struct LectureCheckInSheet: View {
    let target: PendingLectureCheckInTarget
    @EnvironmentObject var store: StudySyncStore
    @Environment(\.dismiss) private var dismiss

    @State private var selectedRating = "Great"
    @State private var note = ""

    private let options: [(key: String, label: String)] = [
        ("Great", "🔥 Great"),
        ("Okay", "🙂 Okay"),
        ("Tough", "😕 Tough")
    ]

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("How was the \(target.sessionType.lowercased())?")
                        .font(.title3.weight(.bold))
                        .foregroundColor(store.palette.textPrimary)
                    Text(target.courseCode.isEmpty ? target.courseName : "\(target.courseName) (\(target.courseCode))")
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(store.palette.primary)
                    Text("Quick check-in helps track which modules need extra review before exams.")
                        .font(.caption)
                        .foregroundColor(store.palette.textSecondary)
                }

                HStack(spacing: 8) {
                    ForEach(options, id: \.key) { opt in
                        let selected = selectedRating == opt.key
                        Button {
                            selectedRating = opt.key
                        } label: {
                            Text(opt.label)
                                .font(.subheadline.weight(selected ? .bold : .medium))
                                .frame(maxWidth: .infinity, minHeight: 46)
                                .background(selected ? store.palette.primary : store.palette.surfaceVariant.opacity(0.6))
                                .foregroundColor(selected ? .white : store.palette.textPrimary)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                        .buttonStyle(.plain)
                    }
                }

                VStack(alignment: .leading, spacing: 6) {
                    Text("Quick takeaway (optional)")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(store.palette.textSecondary)
                    TextField("e.g. Review slide 12 or practice Q4", text: $note, axis: .vertical)
                        .lineLimit(2...4)
                        .textFieldStyle(.roundedBorder)
                }

                Button {
                    store.submitLectureCheckIn(rating: selectedRating, note: note)
                    dismiss()
                } label: {
                    Text("Save Reflection")
                        .font(.headline)
                        .frame(maxWidth: .infinity, minHeight: 50)
                        .background(store.palette.primary)
                        .foregroundColor(.white)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(.plain)

                Spacer()
            }
            .padding()
            .navigationTitle("Post-Lecture Check-In")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Skip") {
                        store.pendingCheckIn = nil
                        dismiss()
                    }
                }
            }
        }
    }
}
