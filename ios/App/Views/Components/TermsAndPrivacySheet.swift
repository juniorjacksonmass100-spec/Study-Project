import SwiftUI

struct TermsAndPrivacySheet: View {
    let showAcceptButton: Bool
    let palette: TimeThemePalette
    let onAccept: () -> Void

    @Environment(\.dismiss) private var dismiss

    private let sections: [(String, String)] = [
        ("1. Academic Timetable Disclaimer",
         "Schedules, venues, and lecturer assignments are synced from official published drafts for your convenience. Always check campus noticeboards and live in-app announcements for sudden venue or time changes."),
        ("2. Phone Number & Legacy Email Accounts",
         "New students register using their phone number and password solely to identify their account and sync timetables, preferences, and personal daily routines across devices. Previously registered students may continue signing in with their email address. Phone numbers are never sold or shared for marketing."),
        ("3. Offline Cache & Cloud Synchronization",
         "Your timetable, custom routines, reminders, and campus news banners are stored locally on your device for offline access and synced over encrypted HTTPS connections when you are online."),
        ("4. Local Notifications & Sound Alerts",
         "When enabled, local iOS notifications alert you before lectures, tutorials, and personal routines. You can customize or mute alerts anytime inside Settings."),
        ("5. Your Data Control",
         "You own your custom routines, reminders, and lecture check-ins and can edit or delete them anytime inside the app.")
    ]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text("Timetable Reminder • Effective November 2026")
                        .font(.caption)
                        .foregroundColor(palette.textSecondary)

                    ForEach(sections, id: \.0) { title, bodyText in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(title)
                                .font(.subheadline.weight(.bold))
                                .foregroundColor(palette.primary)
                            Text(bodyText)
                                .font(.caption)
                                .foregroundColor(palette.textSecondary)
                        }
                        .padding(14)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(palette.surfaceVariant.opacity(0.5))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    }
                }
                .padding()
            }
            .navigationTitle("Terms & Privacy Conditions")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { dismiss() }
                }
                if showAcceptButton {
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Accept") {
                            onAccept()
                            dismiss()
                        }
                        .fontWeight(.bold)
                    }
                }
            }
        }
    }
}
