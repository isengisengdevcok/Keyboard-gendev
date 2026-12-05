package com.gendev.keyboard.ui.settings

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gendev.keyboard.data.db.ClipboardEntry
import com.gendev.keyboard.data.db.UserWordEntry
import com.gendev.keyboard.data.repository.ClipboardRepository
import com.gendev.keyboard.data.repository.DictionaryRepository
import com.gendev.keyboard.data.repository.SettingsRepository
import com.gendev.keyboard.ime.KeyboardController
import com.gendev.keyboard.ime.PreviewInputTargetBridge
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ImeActivationStatus {
    NOT_ENABLED,
    ENABLED_NOT_DEFAULT,
    ACTIVE_DEFAULT
}

enum class PreviewInputMode(val label: String) {
    NORMAL_TEXT("Teks"),
    SEARCH("Cari"),
    PASSWORD("Sandi"),
    NUMERIC_PIN("PIN/Angka")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsRepository = SettingsRepository.getInstance(appContext)
    private val dictionaryRepository = DictionaryRepository.getInstance(appContext)
    private val clipboardRepository = ClipboardRepository.getInstance(appContext)

    val settings: StateFlow<KeyboardSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeyboardSettings()
    )

    val userWords: StateFlow<List<UserWordEntry>> = dictionaryRepository.allUserWords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val clipboardEntries: StateFlow<List<ClipboardEntry>> = clipboardRepository.entries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _imeStatus = MutableStateFlow(ImeActivationStatus.NOT_ENABLED)
    val imeStatus: StateFlow<ImeActivationStatus> = _imeStatus.asStateFlow()

    private val _previewMode = MutableStateFlow(PreviewInputMode.NORMAL_TEXT)
    val previewMode: StateFlow<PreviewInputMode> = _previewMode.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val isOppoOrColorOs: Boolean = Build.MANUFACTURER.lowercase() in setOf("oppo", "realme", "oneplus")

    val previewBridge = PreviewInputTargetBridge(
        context = appContext,
        onSwitchImeRequested = {
            val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        },
        onOpenSettingsRequested = {
            _snackbarMessage.value = "Anda sedang berada di pengaturan Gendev Keyboard"
        },
        onActionPerformed = { msg ->
            _snackbarMessage.value = msg
        }
    )

    val previewController = KeyboardController(
        context = appContext,
        bridge = previewBridge,
        settingsRepository = settingsRepository,
        dictionaryRepository = dictionaryRepository,
        clipboardRepository = clipboardRepository,
        scope = viewModelScope
    )

    val previewFieldValue: StateFlow<TextFieldValue> = previewBridge.fieldValue

    init {
        refreshImeStatus()
        applyPreviewMode(PreviewInputMode.NORMAL_TEXT)
    }

    fun refreshImeStatus() {
        val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val enabledList = runCatching { imm?.enabledInputMethodList.orEmpty() }.getOrDefault(emptyList())
        val isEnabled = enabledList.any { it.packageName == appContext.packageName }

        val defaultIme = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()

        val defaultPkg = defaultIme?.let { raw ->
            ComponentName.unflattenFromString(raw)?.packageName ?: raw.substringBefore("/")
        }
        val isDefault = defaultPkg == appContext.packageName

        _imeStatus.value = when {
            isEnabled && isDefault -> ImeActivationStatus.ACTIVE_DEFAULT
            isEnabled -> ImeActivationStatus.ENABLED_NOT_DEFAULT
            else -> ImeActivationStatus.NOT_ENABLED
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        previewController.setWindowVisible(inForeground)
        if (inForeground) {
            refreshImeStatus()
        }
    }

    fun setPreviewInputMode(mode: PreviewInputMode) {
        _previewMode.value = mode
        previewBridge.updateFromTextField(TextFieldValue(""))
        applyPreviewMode(mode)
    }

    fun onPreviewFieldChanged(value: TextFieldValue) {
        previewBridge.updateFromTextField(value)
        previewController.onUpdateSelection(!value.selection.collapsed)
    }

    private fun applyPreviewMode(mode: PreviewInputMode) {
        val info = EditorInfo().apply {
            when (mode) {
                PreviewInputMode.NORMAL_TEXT -> {
                    inputType = InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    imeOptions = EditorInfo.IME_ACTION_NONE
                }
                PreviewInputMode.SEARCH -> {
                    inputType = InputType.TYPE_CLASS_TEXT
                    imeOptions = EditorInfo.IME_ACTION_SEARCH
                }
                PreviewInputMode.PASSWORD -> {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    imeOptions = EditorInfo.IME_ACTION_DONE
                }
                PreviewInputMode.NUMERIC_PIN -> {
                    inputType = InputType.TYPE_CLASS_NUMBER
                    imeOptions = EditorInfo.IME_ACTION_DONE
                }
            }
        }
        previewController.onStartInput(info)
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun setPrimaryLanguage(lang: KeyboardLanguage) = viewModelScope.launch {
        settingsRepository.setPrimaryLanguage(lang)
    }

    fun setThemePreset(preset: KeyboardThemePreset) = viewModelScope.launch {
        settingsRepository.setThemePreset(preset)
    }

    fun setAccentColor(accent: KeyboardAccentColor) = viewModelScope.launch {
        settingsRepository.setAccentColor(accent)
    }

    fun setKeyboardOpacity(opacity: Float) = viewModelScope.launch {
        settingsRepository.setKeyboardOpacity(opacity)
    }

    fun setHeightPreset(preset: KeyboardHeightPreset) = viewModelScope.launch {
        settingsRepository.setHeightPreset(preset)
    }

    fun setKeySizePreset(preset: KeySizePreset) = viewModelScope.launch {
        settingsRepository.setKeySizePreset(preset)
    }

    fun setOneHandedMode(mode: OneHandedMode) = viewModelScope.launch {
        settingsRepository.setOneHandedMode(mode)
    }

    fun setShowNumberRow(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setShowNumberRow(enabled)
    }

    fun setShowKeyPopup(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setShowKeyPopup(enabled)
    }

    fun setNeonBorderEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setNeonBorderEnabled(enabled)
    }

    fun setNeonBorderStyle(style: NeonBorderStyle) = viewModelScope.launch {
        settingsRepository.setNeonBorderStyle(style)
    }

    fun setNeonBorderSpeed(speed: NeonBorderSpeed) = viewModelScope.launch {
        settingsRepository.setNeonBorderSpeed(speed)
    }

    fun setHapticEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setHapticEnabled(enabled)
    }

    fun setVibrationStrength(strength: VibrationStrength) = viewModelScope.launch {
        settingsRepository.setVibrationStrength(strength)
    }

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setSoundEnabled(enabled)
    }

    fun setPredictionsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setPredictionsEnabled(enabled)
    }

    fun setAutoCorrectEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setAutoCorrectEnabled(enabled)
    }

    fun setAutoCapitalize(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setAutoCapitalize(enabled)
    }

    fun setAutoSpaceAfterPunctuation(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setAutoSpaceAfterPunctuation(enabled)
    }

    fun setDoubleSpacePeriod(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setDoubleSpacePeriod(enabled)
    }

    fun setLearnUserWords(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setLearnUserWords(enabled)
    }

    fun setClipboardHistoryLimit(limit: Int) = viewModelScope.launch {
        settingsRepository.setClipboardHistoryLimit(limit)
        clipboardRepository.enforceLimit(limit)
    }

    fun setVoiceTypingEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setVoiceTypingEnabled(enabled)
    }

    fun addCustomWord(word: String, language: KeyboardLanguage) = viewModelScope.launch {
        dictionaryRepository.addCustomWord(word, language)
        _snackbarMessage.value = "Kata \"$word\" ditambahkan ke kamus lokal"
    }

    fun deleteUserWord(id: Long) = viewModelScope.launch {
        dictionaryRepository.deleteUserWord(id)
    }

    fun clearUserDictionary() = viewModelScope.launch {
        dictionaryRepository.clearUserDictionary()
        _snackbarMessage.value = "Kamus pengguna berhasil dikosongkan"
    }

    fun clearClipboardHistory() = viewModelScope.launch {
        clipboardRepository.clearAll()
        _snackbarMessage.value = "Riwayat clipboard dihapus"
    }

    fun addCustomClipTemplate(text: String) = viewModelScope.launch {
        val clean = text.trim()
        if (clean.isNotEmpty()) {
            clipboardRepository.saveClip(clean, settings.value.clipboardHistoryLimit)
            previewController.onSystemClipboardChanged(clean)
            _snackbarMessage.value = "Template disimpan ke Clipboard Pintar"
        }
    }

    fun toggleClipboardPin(entry: ClipboardEntry) = viewModelScope.launch {
        clipboardRepository.togglePin(entry)
    }

    fun deleteClipboardEntry(id: Long) = viewModelScope.launch {
        clipboardRepository.deleteEntry(id)
    }

    fun resetAllSettings() = viewModelScope.launch {
        settingsRepository.resetToDefaults()
        _snackbarMessage.value = "Pengaturan dikembalikan ke bawaan"
    }
}
