import SwiftUI

enum TimeCategory: String, CaseIterable, Sendable {
    case dawn = "Dawn"
    case morning = "Morning"
    case afternoon = "Afternoon"
    case evening = "Evening"
    case night = "Night"

    var icon: String {
        switch self {
        case .dawn: return "🌅"
        case .morning: return "☀️"
        case .afternoon: return "🌤️"
        case .evening: return "🌇"
        case .night: return "🌙"
        }
    }

    static func current(date: Date = Date(), calendar: Calendar = .current) -> TimeCategory {
        let hour = calendar.component(.hour, from: date)
        switch hour {
        case 5...6: return .dawn
        case 7...11: return .morning
        case 12...16: return .afternoon
        case 17...20: return .evening
        default: return .night
        }
    }

    func greeting(name: String) -> String {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Student" : name
        switch self {
        case .dawn:
            return "Rise and shine, \(clean)! Quiet morning hours bring deep focus. ✨"
        case .morning:
            return "Good morning, \(clean)! A fresh day to stay ahead of your schedule."
        case .afternoon:
            return "Good afternoon, \(clean)! Keep the momentum going strong."
        case .evening:
            return "Good evening, \(clean)! Review today's progress and prepare for tomorrow."
        case .night:
            return "Hey \(clean)! Winding down — tomorrow's classes are queued and ready. 🌙"
        }
    }
}

struct TimeThemePalette: Sendable {
    let category: TimeCategory
    let isDark: Bool
    let primary: Color
    let primaryContainer: Color
    let onPrimaryContainer: Color
    let secondary: Color
    let backgroundTop: Color
    let backgroundBottom: Color
    let surface: Color
    let surfaceVariant: Color
    let cardBackground: Color
    let cardBorder: Color
    let textPrimary: Color
    let textSecondary: Color

    var colorScheme: ColorScheme { isDark ? .dark : .light }

    var backgroundGradient: LinearGradient {
        LinearGradient(
            colors: [backgroundTop, backgroundBottom],
            startPoint: .top,
            endPoint: .bottom
        )
    }

    static func resolve(themeMode: String, category: TimeCategory = .current()) -> TimeThemePalette {
        let isDark: Bool
        switch themeMode {
        case "PERMANENT_LIGHT": isDark = false
        case "PERMANENT_DARK": isDark = true
        default: isDark = (category == .night || category == .dawn)
        }
        return palette(for: category, isDark: isDark)
    }

    static func palette(for category: TimeCategory, isDark: Bool) -> TimeThemePalette {
        switch category {
        case .dawn:
            return TimeThemePalette(
                category: .dawn,
                isDark: isDark,
                primary: Color(hex: 0xE07A5F),
                primaryContainer: isDark ? Color(hex: 0x4A2632) : Color(hex: 0xFFE3D8),
                onPrimaryContainer: isDark ? Color(hex: 0xFFE3D8) : Color(hex: 0x4A1A0C),
                secondary: Color(hex: 0xB5838D),
                backgroundTop: isDark ? Color(hex: 0x2B1938) : Color(hex: 0xFFECD2),
                backgroundBottom: isDark ? Color(hex: 0x1A1224) : Color(hex: 0xFCB69F),
                surface: isDark ? Color(hex: 0x281E32) : .white,
                surfaceVariant: isDark ? Color(hex: 0x352943) : Color(hex: 0xFDE8E1),
                cardBackground: isDark ? Color(hex: 0x2A2035).opacity(0.92) : Color.white.opacity(0.92),
                cardBorder: Color(hex: 0xE07A5F).opacity(0.28),
                textPrimary: isDark ? Color(hex: 0xF9EAE1) : Color(hex: 0x2D1810),
                textSecondary: isDark ? Color(hex: 0xCEB5AB) : Color(hex: 0x6B4E42)
            )
        case .morning:
            return TimeThemePalette(
                category: .morning,
                isDark: isDark,
                primary: Color(hex: 0x6C5CE7),
                primaryContainer: isDark ? Color(hex: 0x383163) : Color(hex: 0xEDE9FE),
                onPrimaryContainer: isDark ? Color(hex: 0xEDEAFE) : Color(hex: 0x2D1B69),
                secondary: Color(hex: 0x00B894),
                backgroundTop: isDark ? Color(hex: 0x26204E) : Color(hex: 0xE8E5FF),
                backgroundBottom: isDark ? Color(hex: 0x15132B) : Color(hex: 0xFFF2D6),
                surface: isDark ? Color(hex: 0x23223C) : .white,
                surfaceVariant: isDark ? Color(hex: 0x2F2D4E) : Color(hex: 0xF1F0FF),
                cardBackground: isDark ? Color(hex: 0x252340).opacity(0.92) : Color.white.opacity(0.92),
                cardBorder: Color(hex: 0x6C5CE7).opacity(0.24),
                textPrimary: isDark ? Color(hex: 0xEDEAFE) : Color(hex: 0x1F1D36),
                textSecondary: isDark ? Color(hex: 0xA6A2C9) : Color(hex: 0x5B5675)
            )
        case .afternoon:
            return TimeThemePalette(
                category: .afternoon,
                isDark: isDark,
                primary: Color(hex: 0x0984E3),
                primaryContainer: isDark ? Color(hex: 0x1B3958) : Color(hex: 0xDFF0FF),
                onPrimaryContainer: isDark ? Color(hex: 0xDFF0FF) : Color(hex: 0x00325C),
                secondary: Color(hex: 0x00CEC9),
                backgroundTop: isDark ? Color(hex: 0x1A2F4D) : Color(hex: 0xE0F2FE),
                backgroundBottom: isDark ? Color(hex: 0x0E1A29) : Color(hex: 0xEFF6FF),
                surface: isDark ? Color(hex: 0x1C2B42) : .white,
                surfaceVariant: isDark ? Color(hex: 0x253957) : Color(hex: 0xE8F4FD),
                cardBackground: isDark ? Color(hex: 0x1E2D44).opacity(0.92) : Color.white.opacity(0.92),
                cardBorder: Color(hex: 0x0984E3).opacity(0.24),
                textPrimary: isDark ? Color(hex: 0xE8F2FA) : Color(hex: 0x11263C),
                textSecondary: isDark ? Color(hex: 0x9EBDD8) : Color(hex: 0x4C6B8A)
            )
        case .evening:
            return TimeThemePalette(
                category: .evening,
                isDark: isDark,
                primary: Color(hex: 0xE84393),
                primaryContainer: isDark ? Color(hex: 0x4F2041) : Color(hex: 0xFFDFEC),
                onPrimaryContainer: isDark ? Color(hex: 0xFFDFEC) : Color(hex: 0x57002C),
                secondary: Color(hex: 0xFD79A8),
                backgroundTop: isDark ? Color(hex: 0x381A3F) : Color(hex: 0xFFDEE9),
                backgroundBottom: isDark ? Color(hex: 0x1B0F24) : Color(hex: 0xE0F7FA),
                surface: isDark ? Color(hex: 0x2E1E3A) : .white,
                surfaceVariant: isDark ? Color(hex: 0x3C274B) : Color(hex: 0xFFFFEEF4),
                cardBackground: isDark ? Color(hex: 0x311F3D).opacity(0.92) : Color.white.opacity(0.92),
                cardBorder: Color(hex: 0xE84393).opacity(0.26),
                textPrimary: isDark ? Color(hex: 0xFDE8F2) : Color(hex: 0x330E22),
                textSecondary: isDark ? Color(hex: 0xD6A4BE) : Color(hex: 0x7A425F)
            )
        case .night:
            return TimeThemePalette(
                category: .night,
                isDark: true,
                primary: Color(hex: 0xA29BFE),
                primaryContainer: Color(hex: 0x383163),
                onPrimaryContainer: Color(hex: 0xEDEAFE),
                secondary: Color(hex: 0xFD79A8),
                backgroundTop: Color(hex: 0x231B42),
                backgroundBottom: Color(hex: 0x100D1E),
                surface: Color(hex: 0x1C1936),
                surfaceVariant: Color(hex: 0x2A264F),
                cardBackground: Color(hex: 0x201D3D).opacity(0.92),
                cardBorder: Color(hex: 0x6C5CE7).opacity(0.32),
                textPrimary: Color(hex: 0xF1F0FD),
                textSecondary: Color(hex: 0xAEA7DB)
            )
        }
    }
}

extension Color {
    static let whatsAppGreen = Color(hex: 0x25D366)

    init(hex: UInt, alpha: Double = 1.0) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: alpha
        )
    }

    init(hexString: String, fallback: Color = Color(hex: 0x6C5CE7)) {
        let cleaned = hexString.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        guard let value = UInt(cleaned, radix: 16) else {
            self = fallback
            return
        }
        if cleaned.count == 6 {
            self.init(hex: value)
        } else if cleaned.count == 8 {
            let a = Double((value >> 24) & 0xFF) / 255.0
            let rgb = value & 0x00FFFFFF
            self.init(hex: rgb, alpha: a)
        } else {
            self = fallback
        }
    }
}
