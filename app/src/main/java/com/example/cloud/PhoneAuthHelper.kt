package com.example.cloud

/**
 * Normalizes student phone numbers (no SMS OTP required) and routes Sign In inputs
 * between legacy email accounts and phone-registered accounts.
 */
object PhoneAuthHelper {

    private const val PHONE_ALIAS_DOMAIN = "phone.studysync.app"

    sealed class LoginIdentifier {
        data class Email(val email: String) : LoginIdentifier()
        data class Phone(val normalizedE164: String, val authEmail: String) : LoginIdentifier()
        data class Invalid(val reason: String) : LoginIdentifier()
    }

    /**
     * Normalizes local or international phone numbers to E.164 format (e.g. "+255712345678").
     * Defaults local leading-zero numbers (9–11 digits) to Tanzania "+255" while preserving
     * any explicit "+<countryCode>" prefix.
     */
    fun normalizePhoneNumber(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains("@")) return null

        val stripped = trimmed.replace(Regex("[\\s()\\-]+"), "")
        val normalized = when {
            stripped.startsWith("+") -> "+" + stripped.drop(1).filter { it.isDigit() }
            stripped.startsWith("00") -> "+" + stripped.drop(2).filter { it.isDigit() }
            stripped.startsWith("0") -> {
                val localDigits = stripped.drop(1).filter { it.isDigit() }
                if (localDigits.length in 8..10) "+255$localDigits" else "+$localDigits"
            }
            else -> {
                val digits = stripped.filter { it.isDigit() }
                if (digits.length == 9) "+255$digits" else "+$digits"
            }
        }

        // Verify original input didn't contain unexpected letters
        val disallowedChars = stripped.removePrefix("+").any { !it.isDigit() }
        if (disallowedChars) return null

        val digitCount = normalized.removePrefix("+").length
        return if (digitCount in 9..15) normalized else null
    }

    fun toAuthEmail(normalizedPhone: String): String {
        val digits = normalizedPhone.filter { it.isDigit() }
        return "p_${digits}@$PHONE_ALIAS_DOMAIN"
    }

    fun isSyntheticPhoneEmail(email: String): Boolean =
        email.trim().lowercase().endsWith("@$PHONE_ALIAS_DOMAIN")

    fun resolveSignInIdentifier(rawInput: String): LoginIdentifier {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return LoginIdentifier.Invalid("Please enter your phone number or email address.")
        }
        if (trimmed.contains("@")) {
            return if (trimmed.length >= 5 && trimmed.contains(".")) {
                LoginIdentifier.Email(trimmed)
            } else {
                LoginIdentifier.Invalid("Please enter a valid email address.")
            }
        }
        val normalized = normalizePhoneNumber(trimmed)
            ?: return LoginIdentifier.Invalid(
                "Please enter a valid phone number (e.g. 0712 345 678 or +255712345678) or email address."
            )
        return LoginIdentifier.Phone(
            normalizedE164 = normalized,
            authEmail = toAuthEmail(normalized)
        )
    }
}
