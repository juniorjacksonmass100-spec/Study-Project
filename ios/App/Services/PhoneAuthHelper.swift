import Foundation

enum PhoneAuthHelper {
    enum LoginIdentifier: Equatable, Sendable {
        case phone(normalizedE164: String, authEmail: String)
        case email(String)
        case invalid(String)
    }

    private static let emailRegex = try! NSRegularExpression(
        pattern: "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    )

    static func isEmail(_ input: String) -> Bool {
        let trimmed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.contains("@") else { return false }
        let range = NSRange(trimmed.startIndex..<trimmed.endIndex, in: trimmed)
        return emailRegex.firstMatch(in: trimmed, range: range) != nil
    }

    /// Normalizes local or international phone numbers to E.164 format (e.g. "+255712345678").
    /// Defaults local leading-zero numbers (9–11 digits) to Tanzania "+255" while preserving
    /// explicit international numbers starting with "+".
    static func normalizePhoneNumber(_ rawInput: String) -> String? {
        let trimmed = rawInput.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }

        var stripped = ""
        for (idx, ch) in trimmed.enumerated() {
            if ch.isNumber {
                stripped.append(ch)
            } else if ch == "+" && idx == 0 {
                stripped.append(ch)
            }
        }
        guard !stripped.isEmpty else { return nil }

        let e164: String
        if stripped.hasPrefix("+") {
            e164 = stripped
        } else if stripped.hasPrefix("00") && stripped.count > 4 {
            e164 = "+\(stripped.dropFirst(2))"
        } else if stripped.hasPrefix("0") {
            let localDigits = String(stripped.dropFirst())
            e164 = (8...10).contains(localDigits.count) ? "+255\(localDigits)" : "+\(localDigits)"
        } else {
            e164 = stripped.count == 9 ? "+255\(stripped)" : "+\(stripped)"
        }

        let digits = String(e164.dropFirst())
        guard (9...15).contains(digits.count), digits.allSatisfy({ $0.isNumber }) else {
            return nil
        }
        return "+\(digits)"
    }

    static func toAuthEmail(_ normalizedE164: String) -> String {
        let digits = normalizedE164.filter { $0.isNumber }
        return "p_\(digits)@phone.studysync.app"
    }

    static func resolveSignInIdentifier(_ rawInput: String) -> LoginIdentifier {
        let trimmed = rawInput.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            return .invalid("Please enter your phone number or email address.")
        }
        if trimmed.contains("@") {
            if isEmail(trimmed) {
                return .email(trimmed.lowercased())
            } else {
                return .invalid("Please enter a valid email address.")
            }
        }
        if let e164 = normalizePhoneNumber(trimmed) {
            return .phone(normalizedE164: e164, authEmail: toAuthEmail(e164))
        }
        return .invalid("Please enter a valid phone number (e.g. 0712 345 678 or +255712345678) or email address.")
    }
}
