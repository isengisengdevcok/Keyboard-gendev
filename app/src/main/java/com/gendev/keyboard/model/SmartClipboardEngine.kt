package com.gendev.keyboard.model

enum class SmartClipCategory(
    val id: String,
    val label: String,
    val badgeLabel: String
) {
    ALL("all", "Semua", "Teks"),
    PINNED("pinned", "Pin", "Pin"),
    OTP("otp", "OTP/Kode", "OTP"),
    LINK("link", "Link", "Link"),
    PHONE("phone", "Nomor/Email", "Kontak")
}

data class SmartClipAnalysis(
    val primaryCategory: SmartClipCategory,
    val extractedOtp: String? = null,
    val extractedUrl: String? = null,
    val extractedEmail: String? = null,
    val extractedPhone: String? = null,
    val smartTokens: List<Pair<String, String>> = emptyList() // Pair(label, valueToPaste)
)

/**
 * Zero-lag local smart clipboard analyzer that detects OTP verification codes, URLs,
 * email addresses, and phone numbers inside copied text, and provides 1-tap extraction
 * and text case/format transformations.
 */
object SmartClipboardEngine {
    private val OTP_KEYWORD_REGEX = Regex(
        pattern = "(?:otp|kode|code|pin|verifikasi|verification|token|passcode|sandi)[^0-9]{0,20}([0-9]{4,8})",
        option = RegexOption.IGNORE_CASE
    )
    private val STANDALONE_OTP_REGEX = Regex("\\b([0-9]{4,8})\\b")
    private val URL_REGEX = Regex(
        pattern = "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+|www\\.[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)",
        option = RegexOption.IGNORE_CASE
    )
    private val EMAIL_REGEX = Regex(
        pattern = "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"
    )
    private val PHONE_REGEX = Regex(
        pattern = "(?:\\+62|62|08)[0-9\\-\\s]{7,14}"
    )

    fun analyze(text: String, isPinned: Boolean = false): SmartClipAnalysis {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return SmartClipAnalysis(
                primaryCategory = if (isPinned) SmartClipCategory.PINNED else SmartClipCategory.ALL
            )
        }

        val urlMatch = URL_REGEX.find(trimmed)?.value
        val emailMatch = EMAIL_REGEX.find(trimmed)?.value
        val phoneMatch = PHONE_REGEX.find(trimmed)?.value?.replace(Regex("[\\s\\-]"), "")

        // Detect OTP: either pure 4-8 digit text or text containing OTP keywords + 4-8 digits
        val otpMatch = when {
            trimmed.matches(Regex("^[0-9]{4,8}$")) -> trimmed
            else -> OTP_KEYWORD_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
                ?: if (trimmed.length <= 140 && urlMatch == null && phoneMatch == null) {
                    STANDALONE_OTP_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
                } else null
        }

        val tokens = mutableListOf<Pair<String, String>>()
        if (otpMatch != null && otpMatch != trimmed) {
            tokens.add("Kode: $otpMatch" to otpMatch)
        }
        if (urlMatch != null && urlMatch != trimmed) {
            tokens.add("Link" to urlMatch)
        }
        if (emailMatch != null && emailMatch != trimmed) {
            tokens.add(emailMatch to emailMatch)
        }
        if (phoneMatch != null && phoneMatch != trimmed) {
            tokens.add(phoneMatch to phoneMatch)
        }

        val primary = when {
            otpMatch != null -> SmartClipCategory.OTP
            urlMatch != null -> SmartClipCategory.LINK
            emailMatch != null || phoneMatch != null -> SmartClipCategory.PHONE
            isPinned -> SmartClipCategory.PINNED
            else -> SmartClipCategory.ALL
        }

        return SmartClipAnalysis(
            primaryCategory = primary,
            extractedOtp = otpMatch,
            extractedUrl = urlMatch,
            extractedEmail = emailMatch,
            extractedPhone = phoneMatch,
            smartTokens = tokens
        )
    }

    fun toTitleCase(input: String): String {
        if (input.isBlank()) return input
        return input.lowercase().split(Regex("(\\s+)")).joinToString(" ") { word ->
            word.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
            }
        }
    }

    fun cleanExtraSpaces(input: String): String {
        return input.trim().replace(Regex("\\s+"), " ")
    }
}
