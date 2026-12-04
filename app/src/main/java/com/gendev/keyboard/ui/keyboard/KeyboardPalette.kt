package com.gendev.keyboard.ui.keyboard

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.gendev.keyboard.model.KeyboardSettings
import com.gendev.keyboard.model.KeyboardThemePreset

@Immutable
data class KeyboardPalette(
    val isDark: Boolean,
    val background: Color,
    val toolbarBg: Color,
    val keyBg: Color,
    val keyPressedBg: Color,
    val specialKeyBg: Color,
    val specialKeyPressedBg: Color,
    val accentBg: Color,
    val accentPressedBg: Color,
    val accentContent: Color,
    val accentSoftBg: Color,
    val keyText: Color,
    val keySubText: Color,
    val keyShadow: Color,
    val keyBorder: Color,
    val popupBg: Color,
    val popupText: Color,
    val divider: Color
)

@Composable
fun rememberKeyboardPalette(settings: KeyboardSettings): KeyboardPalette {
    val systemDark = isSystemInDarkTheme()
    val alpha = settings.keyboardOpacity.coerceIn(0.60f, 1.0f)
    val accentPrimary = Color(settings.accentColor.primaryHex)

    val useDark = when (settings.themePreset) {
        KeyboardThemePreset.SYSTEM_AUTO -> systemDark
        KeyboardThemePreset.PURPLE_DARK -> true
        KeyboardThemePreset.PURPLE_LIGHT -> false
        KeyboardThemePreset.AMOLED_DARK -> true
        KeyboardThemePreset.COSMIC_BLUE -> true
        KeyboardThemePreset.MINIMAL_EMERALD -> false
    }

    return when (settings.themePreset) {
        KeyboardThemePreset.AMOLED_DARK -> KeyboardPalette(
            isDark = true,
            background = Color(0xFF050507).copy(alpha = alpha),
            toolbarBg = Color(0xFF0C0C10).copy(alpha = alpha),
            keyBg = Color(0xFF1A1A22),
            keyPressedBg = Color(0xFF2D2A3D),
            specialKeyBg = Color(0xFF121218),
            specialKeyPressedBg = Color(0xFF252334),
            accentBg = accentPrimary,
            accentPressedBg = accentPrimary.copy(alpha = 0.8f),
            accentContent = Color.White,
            accentSoftBg = Color(settings.accentColor.containerDarkHex),
            keyText = Color(0xFFF5F3FF),
            keySubText = Color(0xFF9A95B0),
            keyShadow = Color(0xFF000000),
            keyBorder = Color(0xFF282636),
            popupBg = accentPrimary,
            popupText = Color.White,
            divider = Color(0xFF1E1D28)
        )

        KeyboardThemePreset.COSMIC_BLUE -> KeyboardPalette(
            isDark = true,
            background = Color(0xFF0F1629).copy(alpha = alpha),
            toolbarBg = Color(0xFF141D35).copy(alpha = alpha),
            keyBg = Color(0xFF222E4D),
            keyPressedBg = Color(0xFF33436E),
            specialKeyBg = Color(0xFF18223C),
            specialKeyPressedBg = Color(0xFF2B3A60),
            accentBg = accentPrimary,
            accentPressedBg = accentPrimary.copy(alpha = 0.8f),
            accentContent = Color.White,
            accentSoftBg = Color(settings.accentColor.containerDarkHex),
            keyText = Color(0xFFEEF2FF),
            keySubText = Color(0xFF9FB0D9),
            keyShadow = Color(0xFF090E1C),
            keyBorder = Color(0xFF2D3C63),
            popupBg = Color(0xFF314473),
            popupText = Color.White,
            divider = Color(0xFF233052)
        )

        KeyboardThemePreset.MINIMAL_EMERALD -> KeyboardPalette(
            isDark = false,
            background = Color(0xFFEFF5F1).copy(alpha = alpha),
            toolbarBg = Color(0xFFE5EEE8).copy(alpha = alpha),
            keyBg = Color(0xFFFFFFFF),
            keyPressedBg = Color(0xFFD9EAE0),
            specialKeyBg = Color(0xFFD6E3DB),
            specialKeyPressedBg = Color(0xFFC2D6CA),
            accentBg = accentPrimary,
            accentPressedBg = accentPrimary.copy(alpha = 0.85f),
            accentContent = Color.White,
            accentSoftBg = Color(settings.accentColor.containerLightHex),
            keyText = Color(0xFF16241C),
            keySubText = Color(0xFF5D7064),
            keyShadow = Color(0xFFB8C9BE),
            keyBorder = Color(0xFFD9E5DD),
            popupBg = accentPrimary,
            popupText = Color.White,
            divider = Color(0xFFD2E0D7)
        )

        else -> if (useDark) {
            KeyboardPalette(
                isDark = true,
                background = Color(0xFF161322).copy(alpha = alpha),
                toolbarBg = Color(0xFF1D182D).copy(alpha = alpha),
                keyBg = Color(0xFF2B2540),
                keyPressedBg = Color(0xFF3F365E),
                specialKeyBg = Color(0xFF211C33),
                specialKeyPressedBg = Color(0xFF342C4F),
                accentBg = accentPrimary,
                accentPressedBg = accentPrimary.copy(alpha = 0.8f),
                accentContent = Color.White,
                accentSoftBg = Color(settings.accentColor.containerDarkHex),
                keyText = Color(0xFFF6F2FF),
                keySubText = Color(0xFFAFA5CC),
                keyShadow = Color(0xFF0C0A14),
                keyBorder = Color(0xFF383152),
                popupBg = accentPrimary,
                popupText = Color.White,
                divider = Color(0xFF2C2640)
            )
        } else {
            KeyboardPalette(
                isDark = false,
                background = Color(0xFFEEEAF6).copy(alpha = alpha),
                toolbarBg = Color(0xFFE5E0F0).copy(alpha = alpha),
                keyBg = Color(0xFFFFFFFF),
                keyPressedBg = Color(0xFFE3DBFA),
                specialKeyBg = Color(0xFFDAD3EC),
                specialKeyPressedBg = Color(0xFFC7BDE0),
                accentBg = accentPrimary,
                accentPressedBg = accentPrimary.copy(alpha = 0.85f),
                accentContent = Color.White,
                accentSoftBg = Color(settings.accentColor.containerLightHex),
                keyText = Color(0xFF1D172B),
                keySubText = Color(0xFF6B6282),
                keyShadow = Color(0xFFC4BBD9),
                keyBorder = Color(0xFFE2DCF0),
                popupBg = accentPrimary,
                popupText = Color.White,
                divider = Color(0xFFD7CFE8)
            )
        }
    }
}
