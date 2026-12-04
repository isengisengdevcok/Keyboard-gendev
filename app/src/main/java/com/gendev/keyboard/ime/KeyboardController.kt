package com.gendev.keyboard.ime

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.gendev.keyboard.data.db.ClipboardEntry
import com.gendev.keyboard.data.repository.ClipboardRepository
import com.gendev.keyboard.data.repository.DictionaryRepository
import com.gendev.keyboard.data.repository.SettingsRepository
import com.gendev.keyboard.data.repository.WordSuggestion
import com.gendev.keyboard.model.KeyboardLanguage
import com.gendev.keyboard.model.KeyboardSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KeyboardController(
    private val context: Context,
    private val bridge: InputTargetBridge,
    private val settingsRepository: SettingsRepository,
    private val dictionaryRepository: DictionaryRepository,
    private val clipboardRepository: ClipboardRepository,
    private val scope: CoroutineScope,
    private val onStartVoiceInput: (() -> Unit)? = null,
    private val onStopVoiceInput: (() -> Unit)? = null
) {
    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(KeyboardSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val _clipboardEntries = MutableStateFlow<List<ClipboardEntry>>(emptyList())
    val clipboardEntries: StateFlow<List<ClipboardEntry>> = _clipboardEntries.asStateFlow()

    private val _recentEmojis = MutableStateFlow<List<String>>(emptyList())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L
    private var justInsertedAutoSpace = false

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    init {
        dictionaryRepository.ensureLoaded()
        scope.launch {
            settingsRepository.settings.collect { latest ->
                val prevLang = _settings.value.primaryLanguage
                _settings.value = latest
                if (prevLang != latest.primaryLanguage) {
                    _uiState.update { it.copy(activeLanguage = latest.primaryLanguage) }
                    refreshSuggestions()
                }
            }
        }
        scope.launch {
            clipboardRepository.entries.collect { entries ->
                _clipboardEntries.value = entries
            }
        }
        scope.launch {
            settingsRepository.recentEmojis.collect { emojis ->
                _recentEmojis.value = emojis
            }
        }
    }

    fun setVoiceAvailability(available: Boolean) {
        _uiState.update { it.copy(voiceAvailable = available) }
    }

    fun setVoiceListening(listening: Boolean) {
        _uiState.update { it.copy(isVoiceListening = listening) }
    }

    fun onStartInput(info: EditorInfo?) {
        val inputType = info?.inputType ?: (InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val imeOptions = info?.imeOptions ?: 0

        val isPassword = isPasswordInputType(inputClass, variation)
        val noPersonalizedLearning = (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0 ||
            (inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0

        val isEmailOrUrl = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )

        val isNumeric = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME

        val isMultiline = (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 ||
            (inputType and InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE) != 0

        val enterAction = resolveEnterAction(imeOptions)

        val initialShift = if (!isPassword && !isNumeric && !isEmailOrUrl && _settings.value.autoCapitalize) {
            if (bridge.getCursorCapsMode(inputType) != 0) ShiftState.SINGLE_SHIFT else ShiftState.OFF
        } else {
            ShiftState.OFF
        }

        justInsertedAutoSpace = false

        _uiState.update {
            it.copy(
                layoutMode = if (isNumeric) KeyboardLayoutMode.NUMERIC else KeyboardLayoutMode.LETTERS,
                activePanel = KeyboardPanel.NONE,
                shiftState = initialShift,
                activeLanguage = _settings.value.primaryLanguage,
                enterAction = enterAction,
                isPasswordMode = isPassword,
                isNoLearningMode = isPassword || noPersonalizedLearning,
                isEmailOrUrlField = isEmailOrUrl,
                isMultilineField = isMultiline,
                currentInputType = inputType,
                suggestions = emptyList(),
                currentWord = "",
                hasSelection = bridge.getSelectedText().isNotEmpty(),
                isSelectionMode = false
            )
        }
        refreshSuggestions()
    }

    fun onUpdateSelection(hasSelection: Boolean) {
        _uiState.update { it.copy(hasSelection = hasSelection) }
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onCharacterKey(rawChar: String) {
        performKeyFeedback(isSpecial = false)
        justInsertedAutoSpace = false
        val state = _uiState.value

        val charToCommit = if (rawChar.length == 1 && rawChar[0].isLetter()) {
            when (state.shiftState) {
                ShiftState.OFF -> rawChar.lowercase()
                ShiftState.SINGLE_SHIFT, ShiftState.CAPS_LOCK -> rawChar.uppercase()
            }
        } else {
            rawChar
        }

        // Auto-space handling after sentence-ending punctuation
        val isSentencePunctuation = charToCommit in setOf(",", ".", "!", "?", ";", ":")
        if (isSentencePunctuation &&
            _settings.value.autoSpaceAfterPunctuation &&
            !state.isPasswordMode &&
            !state.isEmailOrUrlField &&
            state.layoutMode != KeyboardLayoutMode.NUMERIC
        ) {
            val before = bridge.getTextBeforeCursor(40)
            // If user just typed a letter/digit before punctuation, insert punctuation + space
            if (before.isNotEmpty() && !before.last().isWhitespace() && before.last() !in setOf('.', ',', '!', '?', ':', ';')) {
                // Also learn the completed full word before punctuation if permitted
                val wordBefore = extractTrailingWord(before)
                if (wordBefore.isNotEmpty()) {
                    maybeLearnWord(wordBefore)
                }
                bridge.commitText("$charToCommit ")
                justInsertedAutoSpace = true
            } else {
                bridge.commitText(charToCommit)
            }
        } else {
            bridge.commitText(charToCommit)
        }

        // Update Shift state after letter or punctuation
        if (charToCommit.length == 1 && charToCommit[0].isLetter()) {
            if (state.shiftState == ShiftState.SINGLE_SHIFT) {
                _uiState.update { it.copy(shiftState = ShiftState.OFF) }
            }
        } else {
            updateAutoCapIfNeeded()
        }

        refreshSuggestions()
    }

    fun onShiftTap() {
        performKeyFeedback(isSpecial = true)
        val now = System.currentTimeMillis()
        val current = _uiState.value.shiftState
        val next = if (now - lastShiftTapTime < 350L && current != ShiftState.CAPS_LOCK) {
            ShiftState.CAPS_LOCK
        } else {
            when (current) {
                ShiftState.OFF -> ShiftState.SINGLE_SHIFT
                ShiftState.SINGLE_SHIFT -> ShiftState.OFF
                ShiftState.CAPS_LOCK -> ShiftState.OFF
            }
        }
        lastShiftTapTime = now
        _uiState.update { it.copy(shiftState = next) }
    }

    fun onShiftLongPress() {
        performKeyFeedback(isSpecial = true)
        val next = if (_uiState.value.shiftState == ShiftState.CAPS_LOCK) {
            ShiftState.OFF
        } else {
            ShiftState.CAPS_LOCK
        }
        _uiState.update { it.copy(shiftState = next) }
    }

    fun onBackspaceTap() {
        performKeyFeedback(isSpecial = true)
        justInsertedAutoSpace = false
        if (!bridge.deleteSelectionIfAny()) {
            bridge.deleteCharsBeforeCursor(1)
        }
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onBackspaceWordDelete() {
        performKeyFeedback(isSpecial = true)
        justInsertedAutoSpace = false
        if (bridge.deleteSelectionIfAny()) {
            refreshSuggestions()
            return
        }
        val before = bridge.getTextBeforeCursor(48)
        if (before.isEmpty()) {
            bridge.deleteCharsBeforeCursor(1)
            refreshSuggestions()
            return
        }
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = (before.length - idx).coerceAtLeast(1)
        bridge.deleteCharsBeforeCursor(deleteCount)
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onSpaceTap() {
        performKeyFeedback(isSpecial = true)
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val before = bridge.getTextBeforeCursor(48)

        // Avoid inserting a duplicate space immediately after punctuation auto-space
        if (justInsertedAutoSpace && before.endsWith(" ")) {
            justInsertedAutoSpace = false
            lastSpaceTapTime = now
            updateAutoCapIfNeeded()
            refreshSuggestions()
            return
        }
        justInsertedAutoSpace = false

        // Double-space period shortcut (when not password/numeric/URL)
        if (_settings.value.doubleSpacePeriod &&
            !state.isPasswordMode &&
            !state.isEmailOrUrlField &&
            state.layoutMode != KeyboardLayoutMode.NUMERIC &&
            now - lastSpaceTapTime < 400L &&
            before.endsWith(" ") &&
            before.length >= 2 &&
            before[before.length - 2].isLetterOrDigit()
        ) {
            bridge.replaceTrailingWord(1, ". ")
            lastSpaceTapTime = 0L
            updateAutoCapIfNeeded()
            refreshSuggestions()
            return
        }
        lastSpaceTapTime = now

        val trailingWord = extractTrailingWord(before)
        if (trailingWord.isNotEmpty()) {
            // Auto-correct if enabled and safe
            if (_settings.value.autoCorrectEnabled &&
                _settings.value.predictionsEnabled &&
                !state.isPasswordMode &&
                !state.isNoLearningMode &&
                !state.isEmailOrUrlField
            ) {
                val correction = dictionaryRepository.getAutoCorrection(
                    word = trailingWord,
                    language = state.activeLanguage
                )
                if (correction != null && !correction.equals(trailingWord, ignoreCase = false)) {
                    bridge.replaceTrailingWord(trailingWord.length, "$correction ")
                    maybeLearnWord(correction)
                    updateAutoCapIfNeeded()
                    refreshSuggestions()
                    return
                }
            }
            maybeLearnWord(trailingWord)
        }

        bridge.commitText(" ")
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onCursorSwipeStep(direction: CursorDirection) {
        justInsertedAutoSpace = false
        bridge.moveCursor(direction = direction, extendSelection = _uiState.value.isSelectionMode)
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onEnterTap() {
        performKeyFeedback(isSpecial = true)
        justInsertedAutoSpace = false
        lastSpaceTapTime = 0L
        val state = _uiState.value
        val trailingWord = extractTrailingWord(bridge.getTextBeforeCursor(40))
        if (trailingWord.isNotEmpty()) {
            maybeLearnWord(trailingWord)
        }
        bridge.sendEnterActionOrNewline(state.enterAction, state.isMultilineField)
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onSuggestionTap(suggestion: WordSuggestion) {
        performKeyFeedback(isSpecial = false)
        justInsertedAutoSpace = false
        val currentWord = _uiState.value.currentWord
        if (currentWord.isNotEmpty()) {
            bridge.replaceTrailingWord(currentWord.length, "${suggestion.text} ")
        } else {
            bridge.commitText("${suggestion.text} ")
        }
        maybeLearnWord(suggestion.text)
        updateAutoCapIfNeeded()
        refreshSuggestions()
    }

    fun onLanguageToggle() {
        performKeyFeedback(isSpecial = true)
        val next = _uiState.value.activeLanguage.next()
        _uiState.update { it.copy(activeLanguage = next) }
        scope.launch {
            settingsRepository.setPrimaryLanguage(next)
        }
        refreshSuggestions()
    }

    fun onLanguageLongPress() {
        performKeyFeedback(isSpecial = true)
        bridge.openInputMethodPicker()
    }

    fun onLayoutModeChange(mode: KeyboardLayoutMode) {
        performKeyFeedback(isSpecial = true)
        _uiState.update { it.copy(layoutMode = mode, activePanel = KeyboardPanel.NONE) }
    }

    fun onTogglePanel(panel: KeyboardPanel) {
        performKeyFeedback(isSpecial = true)
        _uiState.update { current ->
            val next = if (current.activePanel == panel) KeyboardPanel.NONE else panel
            current.copy(activePanel = next)
        }
    }

    fun onEmojiSelected(emoji: String) {
        performKeyFeedback(isSpecial = false)
        bridge.commitText(emoji)
        scope.launch {
            settingsRepository.addRecentEmoji(emoji)
        }
    }

    fun onClipboardItemSelected(entry: ClipboardEntry) {
        performKeyFeedback(isSpecial = false)
        bridge.commitText(entry.text)
        _uiState.update { it.copy(activePanel = KeyboardPanel.NONE) }
    }

    fun onToggleClipboardPin(entry: ClipboardEntry) {
        scope.launch { clipboardRepository.togglePin(entry) }
    }

    fun onDeleteClipboardItem(id: Long) {
        scope.launch { clipboardRepository.deleteEntry(id) }
    }

    fun onClearUnpinnedClipboard() {
        scope.launch { clipboardRepository.clearUnpinned() }
    }

    fun onToggleOneHandedMode() {
        performKeyFeedback(isSpecial = true)
        val next = when (_settings.value.oneHandedMode) {
            com.gendev.keyboard.model.OneHandedMode.OFF -> com.gendev.keyboard.model.OneHandedMode.RIGHT
            com.gendev.keyboard.model.OneHandedMode.RIGHT -> com.gendev.keyboard.model.OneHandedMode.LEFT
            com.gendev.keyboard.model.OneHandedMode.LEFT -> com.gendev.keyboard.model.OneHandedMode.OFF
        }
        scope.launch { settingsRepository.setOneHandedMode(next) }
    }

    fun onFlipOneHandedSide() {
        performKeyFeedback(isSpecial = true)
        val next = when (_settings.value.oneHandedMode) {
            com.gendev.keyboard.model.OneHandedMode.LEFT -> com.gendev.keyboard.model.OneHandedMode.RIGHT
            com.gendev.keyboard.model.OneHandedMode.RIGHT -> com.gendev.keyboard.model.OneHandedMode.LEFT
            com.gendev.keyboard.model.OneHandedMode.OFF -> com.gendev.keyboard.model.OneHandedMode.RIGHT
        }
        scope.launch { settingsRepository.setOneHandedMode(next) }
    }

    fun onExitOneHandedMode() {
        performKeyFeedback(isSpecial = true)
        scope.launch {
            settingsRepository.setOneHandedMode(com.gendev.keyboard.model.OneHandedMode.OFF)
        }
    }

    fun onToggleSelectionMode() {
        performKeyFeedback(isSpecial = true)
        _uiState.update { it.copy(isSelectionMode = !it.isSelectionMode) }
    }

    fun onTextEditSelectAll() {
        performKeyFeedback(isSpecial = true)
        bridge.selectAll()
    }

    fun onTextEditCopy() {
        performKeyFeedback(isSpecial = true)
        bridge.copySelection()
    }

    fun onTextEditCut() {
        performKeyFeedback(isSpecial = true)
        bridge.cutSelection()
        refreshSuggestions()
    }

    fun onTextEditPaste() {
        performKeyFeedback(isSpecial = true)
        bridge.pasteFromSystem()
        refreshSuggestions()
    }

    fun onOpenSettings() {
        performKeyFeedback(isSpecial = true)
        bridge.openSettingsApp()
    }

    fun onVoiceButtonTap() {
        performKeyFeedback(isSpecial = true)
        if (_uiState.value.isVoiceListening) {
            onStopVoiceInput?.invoke()
        } else {
            onStartVoiceInput?.invoke()
        }
    }

    fun commitVoiceResult(text: String) {
        if (text.isBlank()) return
        val before = bridge.getTextBeforeCursor(2)
        val prefix = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        bridge.commitText("$prefix${text.trim()} ")
        refreshSuggestions()
    }

    fun onSystemClipboardChanged(text: String?) {
        if (text.isNullOrBlank()) return
        _uiState.update { it.copy(recentSystemClip = text) }
        scope.launch {
            clipboardRepository.saveClip(text, _settings.value.clipboardHistoryLimit)
        }
    }

    private fun updateAutoCapIfNeeded() {
        val state = _uiState.value
        if (state.shiftState == ShiftState.CAPS_LOCK) return
        if (!_settings.value.autoCapitalize || state.isPasswordMode || state.isEmailOrUrlField ||
            state.layoutMode != KeyboardLayoutMode.LETTERS
        ) {
            return
        }
        val shouldCap = bridge.getCursorCapsMode(state.currentInputType) != 0
        _uiState.update {
            it.copy(shiftState = if (shouldCap) ShiftState.SINGLE_SHIFT else ShiftState.OFF)
        }
    }

    private fun refreshSuggestions() {
        val state = _uiState.value
        if (state.isPasswordMode || state.isNoLearningMode || !_settings.value.predictionsEnabled ||
            state.layoutMode != KeyboardLayoutMode.LETTERS
        ) {
            _uiState.update { it.copy(suggestions = emptyList(), currentWord = "") }
            return
        }

        val before = bridge.getTextBeforeCursor(40)
        val word = extractTrailingWord(before)
        if (word.isEmpty()) {
            _uiState.update { it.copy(suggestions = emptyList(), currentWord = "") }
            return
        }

        val list = dictionaryRepository.getSuggestions(
            prefix = word,
            language = state.activeLanguage,
            includeCorrections = _settings.value.autoCorrectEnabled
        )
        _uiState.update { it.copy(suggestions = list, currentWord = word) }
    }

    private fun maybeLearnWord(word: String) {
        val state = _uiState.value
        if (state.isPasswordMode || state.isNoLearningMode) return
        if (!_settings.value.learnUserWords || !_settings.value.predictionsEnabled) return
        scope.launch {
            dictionaryRepository.learnWord(word, state.activeLanguage)
        }
    }

    private fun extractTrailingWord(before: String): String {
        if (before.isEmpty()) return ""
        var i = before.length - 1
        while (i >= 0 && (before[i].isLetter() || before[i] == '\'' || before[i] == '-')) {
            i--
        }
        return before.substring(i + 1)
    }

    private fun performKeyFeedback(isSpecial: Boolean) {
        val currentSettings = _settings.value
        if (currentSettings.hapticEnabled) {
            val v = vibrator
            if (v?.hasVibrator() == true) {
                val duration = if (isSpecial) {
                    currentSettings.vibrationStrength.durationMs + 4L
                } else {
                    currentSettings.vibrationStrength.durationMs
                }
                v.vibrate(
                    VibrationEffect.createOneShot(
                        duration,
                        currentSettings.vibrationStrength.amplitude
                    )
                )
            }
        }
        if (currentSettings.soundEnabled) {
            val effect = if (isSpecial) {
                AudioManager.FX_KEYPRESS_STANDARD
            } else {
                AudioManager.FX_KEY_CLICK
            }
            audioManager?.playSoundEffect(effect, -1f)
        }
    }

    companion object {
        fun isPasswordInputType(inputClass: Int, variation: Int): Boolean {
            if (inputClass == InputType.TYPE_CLASS_TEXT) {
                return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            }
            if (inputClass == InputType.TYPE_CLASS_NUMBER) {
                return variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            return false
        }

        fun resolveEnterAction(imeOptions: Int): EnterActionType {
            if ((imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
                return EnterActionType.RETURN
            }
            return when (imeOptions and EditorInfo.IME_MASK_ACTION) {
                EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
                EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
                EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
                EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
                EditorInfo.IME_ACTION_GO -> EnterActionType.GO
                else -> EnterActionType.RETURN
            }
        }
    }
}
