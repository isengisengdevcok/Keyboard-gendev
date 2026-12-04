package com.gendev.keyboard.model

enum class KeyboardLanguage(
    val code: String,
    val displayName: String,
    val shortLabel: String
) {
    INDONESIAN(code = "id", displayName = "Bahasa Indonesia", shortLabel = "ID"),
    ENGLISH(code = "en", displayName = "English (US)", shortLabel = "EN");

    fun next(): KeyboardLanguage = when (this) {
        INDONESIAN -> ENGLISH
        ENGLISH -> INDONESIAN
    }

    companion object {
        fun fromCode(code: String?): KeyboardLanguage =
            entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

enum class KeyboardThemePreset(
    val id: String,
    val label: String
) {
    SYSTEM_AUTO("system_auto", "Ikuti Sistem"),
    PURPLE_DARK("purple_dark", "Ungu Malam"),
    PURPLE_LIGHT("purple_light", "Ungu Cerah"),
    AMOLED_DARK("amoled_dark", "AMOLED Hitam"),
    COSMIC_BLUE("cosmic_blue", "Biru Kosmik"),
    MINIMAL_EMERALD("minimal_emerald", "Zamrud Minimal");

    companion object {
        fun fromId(id: String?): KeyboardThemePreset =
            entries.firstOrNull { it.id == id } ?: SYSTEM_AUTO
    }
}

enum class KeyboardAccentColor(
    val id: String,
    val label: String,
    val primaryHex: Long,
    val containerDarkHex: Long,
    val containerLightHex: Long
) {
    GENDEV_VIOLET("violet", "Ungu Gendev", 0xFF7C4DFF, 0xFF3E2478, 0xFFEDE7FF),
    INDIGO("indigo", "Indigo", 0xFF536DFE, 0xFF253278, 0xFFE6EAFF),
    CYAN("cyan", "Sian Modern", 0xFF00B8D4, 0xFF0E4959, 0xFFDDF7FB),
    ROSE("rose", "Mawar", 0xFFE91E63, 0xFF661835, 0xFFFCE4EC),
    AMBER("amber", "Kuning Emas", 0xFFFFAB00, 0xFF5E4307, 0xFFFFF4D6),
    EMERALD("emerald", "Zamrud", 0xFF00C853, 0xFF12522B, 0xFFDFF9E8);

    companion object {
        fun fromId(id: String?): KeyboardAccentColor =
            entries.firstOrNull { it.id == id } ?: GENDEV_VIOLET
    }
}

enum class OneHandedMode(val id: String, val label: String) {
    OFF("off", "Penuh"),
    LEFT("left", "Tangan Kiri"),
    RIGHT("right", "Tangan Kanan");

    companion object {
        fun fromId(id: String?): OneHandedMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

enum class KeyboardHeightPreset(
    val id: String,
    val label: String,
    val keyHeightDp: Int
) {
    COMPACT("compact", "Pendek", 42),
    NORMAL("normal", "Normal", 48),
    TALL("tall", "Tinggi", 54),
    EXTRA_TALL("extra_tall", "Ekstra Tinggi", 60);

    companion object {
        fun fromId(id: String?): KeyboardHeightPreset =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class KeySizePreset(
    val id: String,
    val label: String,
    val horizontalGapDp: Float,
    val verticalGapDp: Float,
    val cornerRadiusDp: Int,
    val fontSizeSp: Int
) {
    COMPACT("compact", "Kompak", 3.5f, 5.5f, 6, 19),
    BALANCED("balanced", "Seimbang", 2.5f, 4.5f, 8, 21),
    SPACIOUS("spacious", "Lega", 1.5f, 3.5f, 10, 23);

    companion object {
        fun fromId(id: String?): KeySizePreset =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class VibrationStrength(
    val id: String,
    val label: String,
    val durationMs: Long,
    val amplitude: Int
) {
    LIGHT("light", "Ringan", 10L, 60),
    MEDIUM("medium", "Sedang", 18L, 120),
    STRONG("strong", "Kuat", 28L, 200);

    companion object {
        fun fromId(id: String?): VibrationStrength =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class NeonBorderStyle(
    val id: String,
    val label: String,
    val colorHexes: List<Long>
) {
    GOOGLE_AI(
        id = "google_ai",
        label = "Aurora AI",
        colorHexes = listOf(
            0xFF4285F4,
            0xFF7B61FF,
            0xFFC850C0,
            0xFFFF5E7E,
            0xFFFBBC05,
            0xFF00E5FF,
            0xFF4285F4
        )
    ),
    CYBER_RAINBOW(
        id = "cyber_rainbow",
        label = "Pelangi RGB",
        colorHexes = listOf(
            0xFF00F5FF,
            0xFF6C5CE7,
            0xFFFF0080,
            0xFFFF8C00,
            0xFF39FF14,
            0xFF00F5FF
        )
    ),
    PURPLE_AURORA(
        id = "purple_aurora",
        label = "Aurora Ungu",
        colorHexes = listOf(
            0xFF7C4DFF,
            0xFFE040FB,
            0xFF18FFFF,
            0xFF536DFE,
            0xFFB388FF,
            0xFF7C4DFF
        )
    ),
    SUNSET_GLOW(
        id = "sunset_glow",
        label = "Senja Neon",
        colorHexes = listOf(
            0xFFFF2E93,
            0xFFFF6B35,
            0xFFFFD600,
            0xFF9D4EDD,
            0xFFFF2E93
        )
    );

    companion object {
        fun fromId(id: String?): NeonBorderStyle =
            entries.firstOrNull { it.id == id } ?: GOOGLE_AI
    }
}

enum class NeonBorderSpeed(
    val id: String,
    val label: String,
    val durationMs: Int
) {
    SLOW("slow", "Pelan", 5600),
    NORMAL("normal", "Normal", 3400),
    FAST("fast", "Cepat", 1900);

    companion object {
        fun fromId(id: String?): NeonBorderSpeed =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

data class KeyboardSettings(
    val primaryLanguage: KeyboardLanguage = KeyboardLanguage.INDONESIAN,
    val themePreset: KeyboardThemePreset = KeyboardThemePreset.SYSTEM_AUTO,
    val accentColor: KeyboardAccentColor = KeyboardAccentColor.GENDEV_VIOLET,
    val keyboardOpacity: Float = 1.0f,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val keySizePreset: KeySizePreset = KeySizePreset.BALANCED,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val showNumberRow: Boolean = true,
    val showKeyPopup: Boolean = true,
    val neonBorderEnabled: Boolean = true,
    val neonBorderStyle: NeonBorderStyle = NeonBorderStyle.GOOGLE_AI,
    val neonBorderSpeed: NeonBorderSpeed = NeonBorderSpeed.NORMAL,
    val hapticEnabled: Boolean = true,
    val vibrationStrength: VibrationStrength = VibrationStrength.MEDIUM,
    val soundEnabled: Boolean = false,
    val predictionsEnabled: Boolean = true,
    val autoCorrectEnabled: Boolean = true,
    val autoCapitalize: Boolean = true,
    val autoSpaceAfterPunctuation: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val learnUserWords: Boolean = true,
    val clipboardHistoryLimit: Int = 20,
    val voiceTypingEnabled: Boolean = false
)
