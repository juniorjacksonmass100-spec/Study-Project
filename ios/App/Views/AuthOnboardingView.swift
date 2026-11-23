import SwiftUI

struct AuthOnboardingView: View {
    @EnvironmentObject var store: StudySyncStore

    @State private var isCreateAccount = true
    @State private var fullName = ""
    @State private var phoneNumber = ""
    @State private var loginIdentifier = ""
    @State private var password = ""
    @State private var showPassword = false
    @State private var termsAccepted = false
    @State private var showTermsSheet = false
    @State private var selection = ProgramSelection.empty

    private var isLoading: Bool {
        if case .loading = store.authFeedback { return true }
        return false
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 18) {
                VStack(spacing: 6) {
                    ZStack {
                        Circle()
                            .fill(store.palette.primary.opacity(0.18))
                            .frame(width: 82, height: 82)
                            .overlay(Circle().stroke(store.palette.primary, lineWidth: 2))
                        Image(systemName: "bell.badge.fill")
                            .font(.system(size: 34))
                            .foregroundColor(store.palette.primary)
                    }
                    Text("Timetable Reminder ✨")
                        .font(.title2.weight(.bold))
                        .foregroundColor(store.palette.textPrimary)
                    Text("Welcome — Born to Shine ✨")
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(store.palette.primary)
                    Text("Plan • Prepare • Achieve")
                        .font(.caption)
                        .foregroundColor(store.palette.textSecondary)
                }
                .padding(.top, 12)

                VStack(alignment: .leading, spacing: 14) {
                    Picker("Mode", selection: $isCreateAccount) {
                        Text("Create Account").tag(true)
                        Text("Sign In").tag(false)
                    }
                    .pickerStyle(.segmented)
                    .disabled(isLoading)

                    if isCreateAccount {
                        VStack(alignment: .leading, spacing: 10) {
                            TextField("Full Name (e.g. Junior Massawe)", text: $fullName)
                                .textContentType(.name)
                                .padding(12)
                                .background(store.palette.surfaceVariant.opacity(0.5))
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                                .disabled(isLoading)
                                .accessibilityIdentifier("auth_input_name")

                            TextField("Phone (0712 345 678 or +255712345678)", text: $phoneNumber)
                                .keyboardType(.phonePad)
                                .textContentType(.telephoneNumber)
                                .padding(12)
                                .background(store.palette.surfaceVariant.opacity(0.5))
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                                .disabled(isLoading)
                                .accessibilityIdentifier("auth_input_phone")

                            Text("New accounts sign in with their phone number (no SMS code needed).")
                                .font(.caption2)
                                .foregroundColor(store.palette.textSecondary)
                        }
                    } else {
                        VStack(alignment: .leading, spacing: 6) {
                            TextField("Phone Number or Email", text: $loginIdentifier)
                                .textInputAutocapitalization(.never)
                                .autocorrectionDisabled()
                                .padding(12)
                                .background(store.palette.surfaceVariant.opacity(0.5))
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                                .disabled(isLoading)
                                .accessibilityIdentifier("auth_input_identifier")

                            Text("Use your phone number, or your email if you registered earlier.")
                                .font(.caption2)
                                .foregroundColor(store.palette.textSecondary)
                        }
                    }

                    HStack {
                        Group {
                            if showPassword {
                                TextField("Password", text: $password)
                            } else {
                                SecureField("Password", text: $password)
                            }
                        }
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .disabled(isLoading)
                        .accessibilityIdentifier("auth_input_password")

                        Button {
                            showPassword.toggle()
                        } label: {
                            Image(systemName: showPassword ? "eye.slash" : "eye")
                                .foregroundColor(store.palette.textSecondary)
                        }
                    }
                    .padding(12)
                    .background(store.palette.surfaceVariant.opacity(0.5))
                    .clipShape(RoundedRectangle(cornerRadius: 12))

                    if isCreateAccount {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Academic Programme")
                                .font(.subheadline.weight(.bold))
                                .foregroundColor(store.palette.textPrimary)

                            CascadingProgramSelectorView(
                                programs: store.programs,
                                selection: $selection,
                                palette: store.palette,
                                requireExplicitUniversity: true,
                                isEnabled: !isLoading
                            )

                            if !selection.university.isEmpty && !selection.stream.isEmpty {
                                let count = BundledCatalogLoader.sessionCount(for: selection.stream, groupName: selection.groupName)
                                let groupLabel = selection.groupName == "ALL" ? "all sessions" : "Group \(selection.groupName.replacingOccurrences(of: "G", with: "")) sessions"
                                Text("\(BundledCatalogLoader.universityFullName(for: selection.university)) • \(selection.stream) (\(groupLabel)) will be configured automatically (\(count) weekly sessions ready offline).")
                                    .font(.caption)
                                    .foregroundColor(store.palette.onPrimaryContainer)
                                    .padding(10)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .background(store.palette.primaryContainer.opacity(0.7))
                                    .clipShape(RoundedRectangle(cornerRadius: 12))
                            }

                            TimetableRequestWhatsAppCard(
                                studentName: fullName,
                                studentPhone: phoneNumber,
                                palette: store.palette
                            )

                            HStack(spacing: 10) {
                                Button {
                                    termsAccepted.toggle()
                                } label: {
                                    Image(systemName: termsAccepted ? "checkmark.square.fill" : "square")
                                        .font(.title3)
                                        .foregroundColor(termsAccepted ? store.palette.primary : store.palette.textSecondary)
                                }
                                .buttonStyle(.plain)
                                .accessibilityIdentifier("auth_terms_checkbox")

                                Button {
                                    showTermsSheet = true
                                } label: {
                                    Text("I accept the ")
                                        .foregroundColor(store.palette.textPrimary) +
                                    Text("Terms of Service & Privacy Conditions")
                                        .underline()
                                        .fontWeight(.bold)
                                        .foregroundColor(store.palette.primary)
                                }
                                .font(.caption)
                                .multilineTextAlignment(.leading)
                            }
                            .padding(10)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(store.palette.surfaceVariant.opacity(0.4))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                    }

                    switch store.authFeedback {
                    case .idle:
                        EmptyView()
                    case .loading(let msg):
                        HStack(spacing: 8) {
                            ProgressView()
                            Text(msg).font(.caption).foregroundColor(store.palette.textPrimary)
                        }
                        .frame(maxWidth: .infinity)
                    case .info(let msg):
                        Text(msg)
                            .font(.caption)
                            .foregroundColor(store.palette.onPrimaryContainer)
                            .padding(10)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(store.palette.primaryContainer)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    case .error(let msg):
                        Text(msg)
                            .font(.caption.weight(.medium))
                            .foregroundColor(.red)
                            .padding(10)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Color.red.opacity(0.12))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }

                    Button {
                        if isCreateAccount {
                            store.signUpWithPhone(
                                fullName: fullName,
                                phoneNumber: phoneNumber,
                                password: password,
                                termsAccepted: termsAccepted,
                                selection: selection
                            )
                        } else {
                            store.signIn(identifier: loginIdentifier, password: password)
                        }
                    } label: {
                        Text(isCreateAccount ? "Create Account & Setup Schedule" : "Sign In")
                            .font(.subheadline.weight(.bold))
                            .frame(maxWidth: .infinity, minHeight: 50)
                            .background(store.palette.primary)
                            .foregroundColor(.white)
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                    }
                    .buttonStyle(.plain)
                    .disabled(isLoading)
                    .accessibilityIdentifier("auth_submit_button")

                    if isCreateAccount && !selection.university.isEmpty && !selection.stream.isEmpty {
                        Button {
                            store.continueOfflineSetup(fullName: fullName, selection: selection)
                        } label: {
                            Text("Start Offline Without Cloud Account")
                                .font(.caption.weight(.semibold))
                                .foregroundColor(store.palette.primary)
                                .frame(maxWidth: .infinity, minHeight: 36)
                        }
                        .disabled(isLoading)
                    }

                    if !isCreateAccount {
                        Button("View Terms & Privacy Policy") {
                            showTermsSheet = true
                        }
                        .font(.caption)
                        .foregroundColor(store.palette.textSecondary)
                        .frame(maxWidth: .infinity)
                    }
                }
                .padding(18)
                .background(store.palette.cardBackground)
                .overlay(RoundedRectangle(cornerRadius: 22).stroke(store.palette.cardBorder, lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: 22))

                DeveloperContactCard(palette: store.palette)
            }
            .padding()
            .frame(maxWidth: 600)
            .frame(maxWidth: .infinity)
        }
        .sheet(isPresented: $showTermsSheet) {
            TermsAndPrivacySheet(showAcceptButton: isCreateAccount, palette: store.palette) {
                termsAccepted = true
            }
        }
    }
}
