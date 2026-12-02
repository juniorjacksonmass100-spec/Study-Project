package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class TimeCategory(val label: String, val icon: String) {
    DAWN("Dawn", "🌅"),
    MORNING("Morning", "☀️"),
    AFTERNOON("Afternoon", "🌤️"),
    EVENING("Evening", "🌇"),
    NIGHT("Night", "🌙")
}

data class TimeThemePalette(
    val category: TimeCategory,
    val isDark: Boolean,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentGlow: Color,
    val gradientBrush: Brush
)

val LocalTimeThemePalette = staticCompositionLocalOf {
    getThemePaletteForTime(TimeCategory.NIGHT, isDark = true)
}

object TimeThemeEngine {

    fun getCurrentCategory(calendar: Calendar = Calendar.getInstance()): TimeCategory {
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..6 -> TimeCategory.DAWN
            in 7..11 -> TimeCategory.MORNING
            in 12..16 -> TimeCategory.AFTERNOON
            in 17..20 -> TimeCategory.EVENING
            else -> TimeCategory.NIGHT
        }
    }

    fun getCategoryLabel(category: TimeCategory, lang: String): String {
        val s = com.example.i18n.stringsFor(lang)
        return when (category) {
            TimeCategory.DAWN -> s.timeDawn
            TimeCategory.MORNING -> s.timeMorning
            TimeCategory.AFTERNOON -> s.timeAfternoon
            TimeCategory.EVENING -> s.timeEvening
            TimeCategory.NIGHT -> s.timeNight
        }
    }

    fun getRandomGreeting(category: TimeCategory, name: String, lang: String = "en"): String {
        if (lang.equals("sw", ignoreCase = true)) {
            return when (category) {
                TimeCategory.DAWN -> "Alfajiri njema, $name! Siku mpya yenye baraka na umakini inakusubiri. ✨"
                TimeCategory.MORNING -> "Habari za asubuhi, $name! Siku mpya, nafasi mpya ya kufanya maendeleo."
                TimeCategory.AFTERNOON -> "Habari za mchana, $name! Endelea na kasi nzuri katika vipindi vyako."
                TimeCategory.EVENING -> "Habari za jioni, $name! Umefanya vyema leo, pumzika na kagua maandalizi."
                TimeCategory.NIGHT -> "Usiku mwema, $name! Pumzika kwa amani na uwe tayari kwa kesho. 🌙"
            }
        }
        val greetings = when (category) {
            TimeCategory.DAWN -> listOf(
                "Rise and shine, $name! A beautiful new day is waiting for you. ✨",
                "Early dawn peace, $name. Quiet hours bring deep focus and clarity.",
                "Good dawn, $name! Ahead of the schedule and ready to conquer."
            )
            TimeCategory.MORNING -> listOf(
                "Good morning, $name! A fresh day, new opportunities and another chance to make progress.",
                "Rise and shine, $name! You've got this! Let's make today count.",
                "Hey $name! Fresh energy, bright morning. Let's see what's on your schedule."
            )
            TimeCategory.AFTERNOON -> listOf(
                "Hey $name! Hope your day is going beautifully. Let's see what is coming up next.",
                "Good afternoon, $name! Keep the momentum going strong.",
                "Hey $name! Stay focused and refreshed for your afternoon sessions."
            )
            TimeCategory.EVENING -> listOf(
                "Good evening, $name! You've made it through another day. Let's finish strong.",
                "Sunset review time, $name. Time to celebrate today's progress!",
                "Hey $name! Take a relaxing breath and review tomorrow's preparation."
            )
            TimeCategory.NIGHT -> listOf(
                "Hey $name! It's getting late. Take a moment to prepare for tomorrow and get some rest. 🌙",
                "Good night, $name! Brilliant effort today. Wind down and sleep well.",
                "Rest peacefully, $name. Tomorrow brings another chance to shine."
            )
        }
        return greetings.first()
    }
}

fun getThemePaletteForTime(category: TimeCategory, isDark: Boolean): TimeThemePalette {
    return when (category) {
        TimeCategory.DAWN -> {
            TimeThemePalette(
                category = TimeCategory.DAWN,
                isDark = isDark,
                primary = Color(0xFFE07A5F),
                primaryContainer = Color(0xFFFFE3D8),
                onPrimaryContainer = Color(0xFF4A1A0C),
                secondary = Color(0xFFB5838D),
                background = if (isDark) Color(0xFF1E1724) else Color(0xFFFFF8F5),
                surface = if (isDark) Color(0xFF281E32) else Color(0xFFFFFFFF),
                surfaceVariant = if (isDark) Color(0xFF352943) else Color(0xFFFDE8E1),
                cardBackground = if (isDark) Color(0xDD2A2035) else Color(0xEEFFFFFF),
                cardBorder = if (isDark) Color(0x44E07A5F) else Color(0x44F4A261),
                textPrimary = if (isDark) Color(0xFFF9EAE1) else Color(0xFF2D1810),
                textSecondary = if (isDark) Color(0xFFCEB5AB) else Color(0xFF6B4E42),
                accentGlow = Color(0xFFFFB4A2),
                gradientBrush = Brush.verticalGradient(
                    colors = if (isDark) listOf(Color(0xFF2B1938), Color(0xFF1A1224))
                    else listOf(Color(0xFFFFECD2), Color(0xFFFCB69F))
                )
            )
        }
        TimeCategory.MORNING -> {
            TimeThemePalette(
                category = TimeCategory.MORNING,
                isDark = isDark,
                primary = Color(0xFF6C5CE7),
                primaryContainer = Color(0xFFEDE9FE),
                onPrimaryContainer = Color(0xFF2D1B69),
                secondary = Color(0xFF00B894),
                background = if (isDark) Color(0xFF19182B) else Color(0xFFF9F9FF),
                surface = if (isDark) Color(0xFF23223C) else Color(0xFFFFFFFF),
                surfaceVariant = if (isDark) Color(0xFF2F2D4E) else Color(0xFFF1F0FF),
                cardBackground = if (isDark) Color(0xDD252340) else Color(0xEEFFFFFF),
                cardBorder = if (isDark) Color(0x446C5CE7) else Color(0x336C5CE7),
                textPrimary = if (isDark) Color(0xFFEDEAFE) else Color(0xFF1F1D36),
                textSecondary = if (isDark) Color(0xFFA6A2C9) else Color(0xFF5B5675),
                accentGlow = Color(0xFFA29BFE),
                gradientBrush = Brush.verticalGradient(
                    colors = if (isDark) listOf(Color(0xFF26204E), Color(0xFF15132B))
                    else listOf(Color(0xFFE8E5FF), Color(0xFFFFF2D6))
                )
            )
        }
        TimeCategory.AFTERNOON -> {
            TimeThemePalette(
                category = TimeCategory.AFTERNOON,
                isDark = isDark,
                primary = Color(0xFF0984E3),
                primaryContainer = Color(0xFFDFF0FF),
                onPrimaryContainer = Color(0xFF00325C),
                secondary = Color(0xFF00CEC9),
                background = if (isDark) Color(0xFF141F30) else Color(0xFFF5FAFF),
                surface = if (isDark) Color(0xFF1C2B42) else Color(0xFFFFFFFF),
                surfaceVariant = if (isDark) Color(0xFF253957) else Color(0xFFE8F4FD),
                cardBackground = if (isDark) Color(0xDD1E2D44) else Color(0xEEFFFFFF),
                cardBorder = if (isDark) Color(0x440984E3) else Color(0x3374B9FF),
                textPrimary = if (isDark) Color(0xFFE8F2FA) else Color(0xFF11263C),
                textSecondary = if (isDark) Color(0xFF9EBDD8) else Color(0xFF4C6B8A),
                accentGlow = Color(0xFF74B9FF),
                gradientBrush = Brush.verticalGradient(
                    colors = if (isDark) listOf(Color(0xFF1A2F4D), Color(0xFF0E1A29))
                    else listOf(Color(0xFFE0F2FE), Color(0xFFEFF6FF))
                )
            )
        }
        TimeCategory.EVENING -> {
            TimeThemePalette(
                category = TimeCategory.EVENING,
                isDark = isDark,
                primary = Color(0xFFE84393),
                primaryContainer = Color(0xFFFFDFEC),
                onPrimaryContainer = Color(0xFF57002C),
                secondary = Color(0xFFFD79A8),
                background = if (isDark) Color(0xFF211529) else Color(0xFFFFF7F9),
                surface = if (isDark) Color(0xFF2E1E3A) else Color(0xFFFFFFFF),
                surfaceVariant = if (isDark) Color(0xFF3C274B) else Color(0xFFFFEEF4),
                cardBackground = if (isDark) Color(0xDD311F3D) else Color(0xEEFFFFFF),
                cardBorder = if (isDark) Color(0x44E84393) else Color(0x33FD79A8),
                textPrimary = if (isDark) Color(0xFFFDE8F2) else Color(0xFF330E22),
                textSecondary = if (isDark) Color(0xFFD6A4BE) else Color(0xFF7A425F),
                accentGlow = Color(0xFFFF7675),
                gradientBrush = Brush.verticalGradient(
                    colors = if (isDark) listOf(Color(0xFF381A3F), Color(0xFF1B0F24))
                    else listOf(Color(0xFFFFDEE9), Color(0xFFB5FFFC))
                )
            )
        }
        TimeCategory.NIGHT -> {
            TimeThemePalette(
                category = TimeCategory.NIGHT,
                isDark = true,
                primary = Color(0xFFA29BFE),
                primaryContainer = Color(0xFF383163),
                onPrimaryContainer = Color(0xFFEDEAFE),
                secondary = Color(0xFFFD79A8),
                background = Color(0xFF121024),
                surface = Color(0xFF1C1936),
                surfaceVariant = Color(0xFF2A264F),
                cardBackground = Color(0xCC201D3D),
                cardBorder = Color(0x446C5CE7),
                textPrimary = Color(0xFFF1F0FD),
                textSecondary = Color(0xFFAEA7DB),
                accentGlow = Color(0xFFB8B0FF),
                gradientBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF231B42), Color(0xFF100D1E))
                )
            )
        }
    }
}
