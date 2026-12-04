package com.gendev.keyboard.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gendev.keyboard.model.KeySizePreset
import com.gendev.keyboard.model.KeyboardAccentColor
import com.gendev.keyboard.model.KeyboardHeightPreset
import com.gendev.keyboard.model.KeyboardLanguage
import com.gendev.keyboard.model.KeyboardSettings
import com.gendev.keyboard.model.KeyboardThemePreset
import com.gendev.keyboard.model.NeonBorderSpeed
import com.gendev.keyboard.model.NeonBorderStyle
import com.gendev.keyboard.model.OneHandedMode
import com.gendev.keyboard.model.VibrationStrength
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gendevDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gendev_keyboard_settings"
)

class SettingsRepository private constructor(context: Context) {
    private val dataStore = context.applicationContext.gendevDataStore

    private object Keys {
        val PRIMARY_LANGUAGE = stringPreferencesKey("primary_language")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEYBOARD_OPACITY = floatPreferencesKey("keyboard_opacity")
        val HEIGHT_PRESET = stringPreferencesKey("height_preset")
        val KEY_SIZE_PRESET = stringPreferencesKey("key_size_preset")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val SHOW_KEY_POPUP = booleanPreferencesKey("show_key_popup")
        val NEON_BORDER_ENABLED = booleanPreferencesKey("neon_border_enabled")
        val NEON_BORDER_STYLE = stringPreferencesKey("neon_border_style")
        val NEON_BORDER_SPEED = stringPreferencesKey("neon_border_speed")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val VIBRATION_STRENGTH = stringPreferencesKey("vibration_strength")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val PREDICTIONS_ENABLED = booleanPreferencesKey("predictions_enabled")
        val AUTO_CORRECT_ENABLED = booleanPreferencesKey("auto_correct_enabled")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val AUTO_SPACE_PUNCTUATION = booleanPreferencesKey("auto_space_punctuation")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val LEARN_USER_WORDS = booleanPreferencesKey("learn_user_words")
        val CLIPBOARD_LIMIT = intPreferencesKey("clipboard_limit")
        val VOICE_TYPING_ENABLED = booleanPreferencesKey("voice_typing_enabled")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
    }

    val settings: Flow<KeyboardSettings> = dataStore.data.map { prefs ->
        KeyboardSettings(
            primaryLanguage = KeyboardLanguage.fromCode(prefs[Keys.PRIMARY_LANGUAGE]),
            themePreset = KeyboardThemePreset.fromId(prefs[Keys.THEME_PRESET]),
            accentColor = KeyboardAccentColor.fromId(prefs[Keys.ACCENT_COLOR]),
            keyboardOpacity = (prefs[Keys.KEYBOARD_OPACITY] ?: 1.0f).coerceIn(0.60f, 1.0f),
            heightPreset = KeyboardHeightPreset.fromId(prefs[Keys.HEIGHT_PRESET]),
            keySizePreset = KeySizePreset.fromId(prefs[Keys.KEY_SIZE_PRESET]),
            oneHandedMode = OneHandedMode.fromId(prefs[Keys.ONE_HANDED_MODE]),
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            showKeyPopup = prefs[Keys.SHOW_KEY_POPUP] ?: true,
            neonBorderEnabled = prefs[Keys.NEON_BORDER_ENABLED] ?: true,
            neonBorderStyle = NeonBorderStyle.fromId(prefs[Keys.NEON_BORDER_STYLE]),
            neonBorderSpeed = NeonBorderSpeed.fromId(prefs[Keys.NEON_BORDER_SPEED]),
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            vibrationStrength = VibrationStrength.fromId(prefs[Keys.VIBRATION_STRENGTH]),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            predictionsEnabled = prefs[Keys.PREDICTIONS_ENABLED] ?: true,
            autoCorrectEnabled = prefs[Keys.AUTO_CORRECT_ENABLED] ?: true,
            autoCapitalize = prefs[Keys.AUTO_CAPITALIZE] ?: true,
            autoSpaceAfterPunctuation = prefs[Keys.AUTO_SPACE_PUNCTUATION] ?: true,
            doubleSpacePeriod = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
            learnUserWords = prefs[Keys.LEARN_USER_WORDS] ?: true,
            clipboardHistoryLimit = (prefs[Keys.CLIPBOARD_LIMIT] ?: 20).coerceIn(5, 50),
            voiceTypingEnabled = prefs[Keys.VOICE_TYPING_ENABLED] ?: false
        )
    }

    val recentEmojis: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_EMOJIS].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }
    }

    suspend fun setPrimaryLanguage(language: KeyboardLanguage) {
        dataStore.edit { it[Keys.PRIMARY_LANGUAGE] = language.code }
    }

    suspend fun setThemePreset(preset: KeyboardThemePreset) {
        dataStore.edit { it[Keys.THEME_PRESET] = preset.id }
    }

    suspend fun setAccentColor(accent: KeyboardAccentColor) {
        dataStore.edit { it[Keys.ACCENT_COLOR] = accent.id }
    }

    suspend fun setKeyboardOpacity(opacity: Float) {
        dataStore.edit { it[Keys.KEYBOARD_OPACITY] = opacity.coerceIn(0.60f, 1.0f) }
    }

    suspend fun setHeightPreset(preset: KeyboardHeightPreset) {
        dataStore.edit { it[Keys.HEIGHT_PRESET] = preset.id }
    }

    suspend fun setKeySizePreset(preset: KeySizePreset) {
        dataStore.edit { it[Keys.KEY_SIZE_PRESET] = preset.id }
    }

    suspend fun setOneHandedMode(mode: OneHandedMode) {
        dataStore.edit { it[Keys.ONE_HANDED_MODE] = mode.id }
    }

    suspend fun setShowNumberRow(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_NUMBER_ROW] = enabled }
    }

    suspend fun setShowKeyPopup(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_KEY_POPUP] = enabled }
    }

    suspend fun setNeonBorderEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NEON_BORDER_ENABLED] = enabled }
    }

    suspend fun setNeonBorderStyle(style: NeonBorderStyle) {
        dataStore.edit { it[Keys.NEON_BORDER_STYLE] = style.id }
    }

    suspend fun setNeonBorderSpeed(speed: NeonBorderSpeed) {
        dataStore.edit { it[Keys.NEON_BORDER_SPEED] = speed.id }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setVibrationStrength(strength: VibrationStrength) {
        dataStore.edit { it[Keys.VIBRATION_STRENGTH] = strength.id }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setPredictionsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PREDICTIONS_ENABLED] = enabled }
    }

    suspend fun setAutoCorrectEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_CORRECT_ENABLED] = enabled }
    }

    suspend fun setAutoCapitalize(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_CAPITALIZE] = enabled }
    }

    suspend fun setAutoSpaceAfterPunctuation(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SPACE_PUNCTUATION] = enabled }
    }

    suspend fun setDoubleSpacePeriod(enabled: Boolean) {
        dataStore.edit { it[Keys.DOUBLE_SPACE_PERIOD] = enabled }
    }

    suspend fun setLearnUserWords(enabled: Boolean) {
        dataStore.edit { it[Keys.LEARN_USER_WORDS] = enabled }
    }

    suspend fun setClipboardHistoryLimit(limit: Int) {
        dataStore.edit { it[Keys.CLIPBOARD_LIMIT] = limit.coerceIn(5, 50) }
    }

    suspend fun setVoiceTypingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VOICE_TYPING_ENABLED] = enabled }
    }

    suspend fun addRecentEmoji(emoji: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJIS]
                ?.split("|")
                ?.filter { it.isNotBlank() && it != emoji }
                ?: emptyList()
            val updated = (listOf(emoji) + current).take(24)
            prefs[Keys.RECENT_EMOJIS] = updated.joinToString("|")
        }
    }

    suspend fun resetToDefaults() {
        dataStore.edit { it.clear() }
    }

    companion object {
        @Volatile
        private var INSTANCE: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(context).also { INSTANCE = it }
            }
        }
    }
}
