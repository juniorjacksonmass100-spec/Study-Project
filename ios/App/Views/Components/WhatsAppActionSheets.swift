import SwiftUI
import UIKit

enum WhatsAppHelper {
    static func openDeveloperChat(customMessage: String? = nil) {
        let fallback = "Hello CEO Junior Massawe, I'm using Timetable Reminder (iOS) and wanted to reach out."
        let text = (customMessage?.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty == false)
            ? customMessage!
            : fallback
        let encoded = text.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ""
        if let url = URL(string: "https://wa.me/\(AppConstants.developerWhatsAppE164)?text=\(encoded)") {
            UIApplication.shared.open(url)
        }
    }

    static func buildReportErrorMessage(profile: UserProfile, issueType: String, details: String) -> String {
        let name = profile.name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "A student" : profile.name
        let phone = profile.phoneNumber.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? (profile.email.isEmpty ? "Not provided" : profile.email) : profile.phoneNumber
        let uni = profile.university.isEmpty ? "IFM" : profile.university
        let campus = profile.campus.isEmpty ? "Main Campus" : profile.campus
        let stream = profile.stream.isEmpty ? "BEF 2A" : profile.stream
        let group = profile.groupName.isEmpty ? "ALL" : profile.groupName
        let cleanDetails = details.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "No additional notes provided." : details

        return """
        Hello CEO Junior Massawe,

        I'm reporting an error or adjustment needed in Timetable Reminder:
        • Issue Type: \(issueType)
        • Student: \(name) (\(phone))
        • University: \(uni) (\(campus))
        • Stream / Group: \(stream) • \(group)
        • App Version: iOS v\(AppConstants.appVersionName) (Code \(AppConstants.appBuildCode))

        Details:
        \(cleanDetails)
        """
    }

    static func buildTimetableRequestMessage(
        studentName: String,
        studentPhone: String,
        universityName: String,
        courseAndYear: String,
        extraDetails: String
    ) -> String {
        let name = studentName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "A student" : studentName
        let uni = universityName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "[University Name]" : universityName
        let course = courseAndYear.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "[Course & Year]" : courseAndYear
        var lines = [
            "Hello CEO Junior Massawe,",
            "",
            "I'm registering on Timetable Reminder and my university timetable isn't listed yet. Please help add it:",
            "• Student: \(name)"
        ]
        if !studentPhone.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            lines.append("• Phone: \(studentPhone.trimmingCharacters(in: .whitespacesAndNewlines))")
        }
        lines.append("• University: \(uni)")
        lines.append("• Course & Year: \(course)")
        if !extraDetails.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            lines.append("• Notes: \(extraDetails.trimmingCharacters(in: .whitespacesAndNewlines))")
        }
        lines.append("")
        lines.append("I can share the PDF/photo of our class timetable here on WhatsApp.")
        return lines.joined(separator: "\n")
    }
}

struct DeveloperContactCard: View {
    let palette: TimeThemePalette

    var body: some View {
        Button {
            WhatsAppHelper.openDeveloperChat()
        } label: {
            HStack(spacing: 12) {
                Image(systemName: "message.fill")
                    .font(.system(size: 16))
                    .foregroundColor(.whatsAppGreen)
                    .frame(width: 36, height: 36)
                    .background(Color.whatsAppGreen.opacity(0.16))
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                VStack(alignment: .leading, spacing: 2) {
                    Text("Developed by CEO Junior Massawe")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.textPrimary)
                    Text("WhatsApp: \(AppConstants.developerPhoneDisplay) • Tap to chat")
                        .font(.caption2.weight(.medium))
                        .foregroundColor(.whatsAppGreen)
                }
                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(palette.cardBackground)
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.cardBorder, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("developer_whatsapp_card")
    }
}

struct TimetableRequestWhatsAppCard: View {
    let studentName: String
    let studentPhone: String
    let palette: TimeThemePalette

    @State private var expanded = false
    @State private var universityInput = ""
    @State private var courseInput = ""
    @State private var notesInput = ""
    @State private var errorMsg: String?

    private var preview: String {
        WhatsAppHelper.buildTimetableRequestMessage(
            studentName: studentName,
            studentPhone: studentPhone,
            universityName: universityInput,
            courseAndYear: courseInput,
            extraDetails: notesInput
        )
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Button {
                withAnimation(.easeInOut(duration: 0.2)) { expanded.toggle() }
            } label: {
                HStack(spacing: 10) {
                    Image(systemName: "graduationcap.circle.fill")
                        .font(.title3)
                        .foregroundColor(.whatsAppGreen)
                    VStack(alignment: .leading, spacing: 2) {
                        Text("University or Course Not Listed?")
                            .font(.caption.weight(.bold))
                            .foregroundColor(palette.textPrimary)
                        Text("Send a personalised WhatsApp request to add your timetable")
                            .font(.caption2)
                            .foregroundColor(palette.textSecondary)
                    }
                    Spacer()
                    Image(systemName: expanded ? "chevron.up" : "chevron.down")
                        .font(.caption.weight(.bold))
                        .foregroundColor(palette.primary)
                }
            }
            .buttonStyle(.plain)

            if expanded {
                VStack(alignment: .leading, spacing: 8) {
                    TextField("University / Institute Name (e.g. UDSM, CBE)", text: $universityInput)
                        .textFieldStyle(.roundedBorder)
                    TextField("Course & Year (e.g. BSc CS - Year 1)", text: $courseInput)
                        .textFieldStyle(.roundedBorder)
                    TextField("Extra Details (Stream, campus, group)", text: $notesInput)
                        .textFieldStyle(.roundedBorder)

                    VStack(alignment: .leading, spacing: 4) {
                        Text("WhatsApp Message Preview")
                            .font(.caption2.weight(.bold))
                            .foregroundColor(palette.primary)
                        Text(preview)
                            .font(.caption2)
                            .foregroundColor(palette.textSecondary)
                    }
                    .padding(10)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(palette.surfaceVariant.opacity(0.6))
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                    if let errorMsg {
                        Text(errorMsg)
                            .font(.caption2.weight(.medium))
                            .foregroundColor(.red)
                    }

                    Button {
                        if universityInput.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
                            courseInput.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                            errorMsg = "Please enter both your university and course/year first."
                        } else {
                            errorMsg = nil
                            WhatsAppHelper.openDeveloperChat(customMessage: preview)
                        }
                    } label: {
                        Label("Send Request on WhatsApp", systemImage: "message.fill")
                            .font(.caption.weight(.bold))
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(Color.whatsAppGreen)
                            .foregroundColor(.white)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                    .buttonStyle(.plain)
                    .accessibilityIdentifier("auth_request_timetable_whatsapp")
                }
            }
        }
        .padding(14)
        .background(palette.surfaceVariant.opacity(0.45))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.primary.opacity(0.35), lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}

struct ReportErrorSheet: View {
    let profile: UserProfile
    let palette: TimeThemePalette

    @Environment(\.dismiss) private var dismiss
    @State private var selectedType = "Timetable / Venue Error"
    @State private var detailsInput = ""
    @State private var errorMsg: String?
    @State private var copiedFeedback = false

    private let issueTypes = [
        "Timetable / Venue Error",
        "Missing Module or Group",
        "App Bug / Crash",
        "Feature Adjustment"
    ]

    private var previewMessage: String {
        WhatsAppHelper.buildReportErrorMessage(profile: profile, issueType: selectedType, details: detailsInput)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("Sends directly to CEO Junior Massawe on WhatsApp")
                        .font(.caption)
                        .foregroundColor(palette.textSecondary)

                    Text("Select Issue Category")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.textSecondary)

                    LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
                        ForEach(issueTypes, id: \.self) { type in
                            let selected = selectedType == type
                            Button {
                                selectedType = type
                            } label: {
                                Text(type)
                                    .font(.caption.weight(selected ? .bold : .medium))
                                    .frame(maxWidth: .infinity, minHeight: 40)
                                    .padding(.horizontal, 6)
                                    .background(selected ? palette.primary : palette.surfaceVariant.opacity(0.6))
                                    .foregroundColor(selected ? .white : palette.textPrimary)
                                    .clipShape(RoundedRectangle(cornerRadius: 10))
                            }
                            .buttonStyle(.plain)
                        }
                    }

                    VStack(alignment: .leading, spacing: 6) {
                        Text("Describe the error or adjustment")
                            .font(.caption.weight(.semibold))
                            .foregroundColor(palette.textSecondary)
                        TextEditor(text: $detailsInput)
                            .frame(minHeight: 90)
                            .padding(8)
                            .background(palette.surfaceVariant.opacity(0.45))
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(palette.cardBorder, lineWidth: 1))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text("WhatsApp Preview (iOS v\(AppConstants.appVersionName))")
                            .font(.caption2.weight(.bold))
                            .foregroundColor(palette.primary)
                        Text(previewMessage)
                            .font(.caption2)
                            .foregroundColor(palette.textSecondary)
                    }
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(palette.surfaceVariant.opacity(0.5))
                    .clipShape(RoundedRectangle(cornerRadius: 12))

                    if let errorMsg {
                        Text(errorMsg)
                            .font(.caption.weight(.medium))
                            .foregroundColor(.red)
                    }

                    HStack(spacing: 10) {
                        Button {
                            UIPasteboard.general.string = previewMessage
                            copiedFeedback = true
                        } label: {
                            Label(copiedFeedback ? "Copied!" : "Copy", systemImage: "doc.on.doc")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity, minHeight: 46)
                                .overlay(RoundedRectangle(cornerRadius: 12).stroke(palette.cardBorder, lineWidth: 1))
                        }
                        .buttonStyle(.plain)

                        Button {
                            if detailsInput.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                errorMsg = "Please write a brief description of the error or adjustment."
                            } else {
                                errorMsg = nil
                                WhatsAppHelper.openDeveloperChat(customMessage: previewMessage)
                                dismiss()
                            }
                        } label: {
                            Label("Send on WhatsApp", systemImage: "message.fill")
                                .font(.subheadline.weight(.bold))
                                .frame(maxWidth: .infinity, minHeight: 46)
                                .background(Color.whatsAppGreen)
                                .foregroundColor(.white)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding()
            }
            .navigationTitle("Report Error or Adjustment")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { dismiss() }
                }
            }
        }
    }
}
