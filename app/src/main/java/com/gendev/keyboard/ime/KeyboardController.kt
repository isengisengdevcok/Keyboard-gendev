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
import com.gendev.keyboard.model.KeyboardSettings
import com.gendev.keyboard.model.SmartClipboardEngine
import com.gendev.keyboard.model.VibrationStrength
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Ultra-fast, zero-lag IME controller engineered for instantaneous keystroke dispatch
 * and zero background battery drain when the IME window is hidden.
 */
class KeyboardController(
    private val context: Context,
    private val bridge: InputTargetBridge,
    private val settingsRepository: SettingsRepository,
    @Suppress("UNUSED_PARAMETER")
    private val dictionaryRepository: DictionaryRepository? = null,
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
    private var lastInteractionUpdateMs = 0L
    private var justInsertedAutoSpace = false
    private var dataCollectionJob: Job? = null

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val hasHardwareVibrator: Boolean by lazy {
        runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
    }

    // Pre-cached VibrationEffects eliminate per-keystroke allocations
    private val normalWaveEffects: Map<VibrationStrength, VibrationEffect> by lazy {
        VibrationStrength.entries.associateWith { s ->
            VibrationEffect.createOneShot(s.durationMs, s.amplitude)
        }
    }

    private val specialWaveEffects: Map<VibrationStrength, VibrationEffect> by lazy {
        VibrationStrength.entries.associateWith { s ->
            VibrationEffect.createOneShot(s.durationMs + 4L, s.amplitude)
        }
    }

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    init {
        startDataCollectors()
    }

    private fun startDataCollectors() {
        if (dataCollectionJob?.isActive == true) return
        dataCollectionJob = scope.launch {
            launch {
                settingsRepository.settings.collect { latest ->
                    val prevLang = _settings.value.primaryLanguage
                    _settings.value = latest
                    if (prevLang != latest.primaryLanguage) {
                        _uiState.update { it.copy(activeLanguage = latest.primaryLanguage) }
                    }
                }
            }
            launch {
                clipboardRepository.entries.collect { entries ->
                    _clipboardEntries.value = entries
                }
            }
            launch {
                settingsRepository.recentEmojis.collect { emojis ->
                    _recentEmojis.value = emojis
                }
            }
        }
    }

    fun setWindowVisible(visible: Boolean) {
        if (visible) {
            startDataCollectors()
            val now = System.currentTimeMillis()
            lastInteractionUpdateMs = now
            _uiState.update {
                it.copy(
                    isWindowVisible = true,
                    lastInteractionTimeMs = now
                )
            }
        } else {
            dataCollectionJob?.cancel()
            dataCollectionJob = null
            _uiState.update {
                it.copy(
                    isWindowVisible = false,
                    isVoiceListening = false,
                    activePanel = KeyboardPanel.NONE
                )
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
        val now = System.currentTimeMillis()
        lastInteractionUpdateMs = now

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
                isSelectionMode = false,
                isWindowVisible = true,
                lastInteractionTimeMs = now
            )
        }
    }

    fun onUpdateSelection(hasSelection: Boolean) {
        _uiState.update { it.copy(hasSelection = hasSelection) }
        updateAutoCapIfNeeded()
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

        val isSentencePunctuation = charToCommit.length == 1 && charToCommit[0] in SENTENCE_PUNCTUATION
        if (isSentencePunctuation &&
            _settings.value.autoSpaceAfterPunctuation &&
            !state.isPasswordMode &&
            !state.isEmailOrUrlField &&
            state.layoutMode != KeyboardLayoutMode.NUMERIC
        ) {
            val before = bridge.getTextBeforeCursor(2)
            if (before.isNotEmpty() && !before.last().isWhitespace() && before.last() !in SENTENCE_PUNCTUATION) {
                bridge.commitText("$charToCommit ")
                justInsertedAutoSpace = true
            } else {
                bridge.commitText(charToCommit)
            }
        } else {
            bridge.commitText(charToCommit)
        }

        if (charToCommit.length == 1 && charToCommit[0].isLetter()) {
            if (state.shiftState == ShiftState.SINGLE_SHIFT) {
                _uiState.update { it.copy(shiftState = ShiftState.OFF) }
            }
        } else {
            updateAutoCapIfNeeded()
        }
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
    }

    fun onBackspaceWordDelete() {
        performKeyFeedback(isSpecial = true)
        justInsertedAutoSpace = false
        if (bridge.deleteSelectionIfAny()) {
            updateAutoCapIfNeeded()
            return
        }
        val before = bridge.getTextBeforeCursor(32)
        if (before.isEmpty()) {
            bridge.deleteCharsBeforeCursor(1)
            updateAutoCapIfNeeded()
            return
        }
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = (before.length - idx).coerceAtLeast(1)
        bridge.deleteCharsBeforeCursor(deleteCount)
        updateAutoCapIfNeeded()
    }

    fun onSpaceTap() {
        performKeyFeedback(isSpecial = true)
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val before = bridge.getTextBeforeCursor(4)

        // Prevent duplicate space immediately after auto-space punctuation
        if (justInsertedAutoSpace && before.endsWith(" ")) {
            justInsertedAutoSpace = false
            lastSpaceTapTime = now
            updateAutoCapIfNeeded()
            return
        }
        justInsertedAutoSpace = false

        // Double-space period shortcut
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
            return
        }
        lastSpaceTapTime = now

        bridge.commitText(" ")
        updateAutoCapIfNeeded()
    }

    fun onCursorSwipeStep(direction: CursorDirection) {
        justInsertedAutoSpace = false
        bridge.moveCursor(direction = direction, extendSelection = _uiState.value.isSelectionMode)
    }

    fun onEnterTap() {
        performKeyFeedback(isSpecial = true)
        justInsertedAutoSpace = false
        lastSpaceTapTime = 0L
        val state = _uiState.value
        bridge.sendEnterActionOrNewline(state.enterAction, state.isMultilineField)
        updateAutoCapIfNeeded()
    }

    fun onSuggestionTap(suggestion: WordSuggestion) {
        performKeyFeedback(isSpecial = false)
        justInsertedAutoSpace = false
        bridge.commitText("${suggestion.text} ")
        updateAutoCapIfNeeded()
    }

    fun onQuickSnippetTap(snippet: String) {
        performKeyFeedback(isSpecial = false)
        justInsertedAutoSpace = false
        bridge.commitText(snippet)
        updateAutoCapIfNeeded()
    }

    fun onLanguageToggle() {
        performKeyFeedback(isSpecial = true)
        val next = _uiState.value.activeLanguage.next()
        _uiState.update { it.copy(activeLanguage = next) }
        scope.launch {
            settingsRepository.setPrimaryLanguage(next)
        }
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
        _uiState.update {
            it.copy(
                activePanel = KeyboardPanel.NONE,
                hasPendingQuickPaste = false
            )
        }
    }

    fun onPasteQuickClip(text: String) {
        performKeyFeedback(isSpecial = false)
        bridge.commitText(text)
        _uiState.update { it.copy(hasPendingQuickPaste = false) }
        updateAutoCapIfNeeded()
    }

    fun onDismissQuickPaste() {
        performKeyFeedback(isSpecial = true)
        _uiState.update { it.copy(hasPendingQuickPaste = false) }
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
        val snapshot = bridge.getFullOrSurroundingText(2048)
        val copied = bridge.copySelection()
        if (copied && snapshot.isNotBlank() && !_uiState.value.isPasswordMode) {
            onSystemClipboardChanged(snapshot)
        }
    }

    fun onTextEditCut() {
        performKeyFeedback(isSpecial = true)
        val snapshot = bridge.getFullOrSurroundingText(2048)
        val cut = bridge.cutSelection()
        if (cut && snapshot.isNotBlank() && !_uiState.value.isPasswordMode) {
            onSystemClipboardChanged(snapshot)
        }
        updateAutoCapIfNeeded()
    }

    fun onTextEditPaste() {
        performKeyFeedback(isSpecial = true)
        val recent = _uiState.value.recentSystemClip ?: _clipboardEntries.value.firstOrNull()?.text
        if (!recent.isNullOrEmpty() && bridge is PreviewInputTargetBridge) {
            bridge.commitText(recent)
        } else {
            bridge.pasteFromSystem()
        }
        _uiState.update { it.copy(hasPendingQuickPaste = false) }
        updateAutoCapIfNeeded()
    }

    fun onTextEditUndo() {
        performKeyFeedback(isSpecial = true)
        bridge.undo()
        updateAutoCapIfNeeded()
    }

    fun onTextEditRedo() {
        performKeyFeedback(isSpecial = true)
        bridge.redo()
        updateAutoCapIfNeeded()
    }

    fun onTransformUppercase() {
        performKeyFeedback(isSpecial = true)
        bridge.replaceSelectionOrAll { it.uppercase() }
    }

    fun onTransformLowercase() {
        performKeyFeedback(isSpecial = true)
        bridge.replaceSelectionOrAll { it.lowercase() }
    }

    fun onTransformTitleCase() {
        performKeyFeedback(isSpecial = true)
        bridge.replaceSelectionOrAll { SmartClipboardEngine.toTitleCase(it) }
    }

    fun onTransformCleanSpaces() {
        performKeyFeedback(isSpecial = true)
        bridge.replaceSelectionOrAll { SmartClipboardEngine.cleanExtraSpaces(it) }
    }

    fun onSaveCustomClip(text: String, pinned: Boolean = true) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        performKeyFeedback(isSpecial = true)
        _uiState.update {
            it.copy(
                recentSystemClip = clean,
                hasPendingQuickPaste = true
            )
        }
        scope.launch {
            clipboardRepository.saveClip(clean, _settings.value.clipboardHistoryLimit)
            if (pinned) {
                val latest = _clipboardEntries.value.firstOrNull { it.text == clean }
                if (latest != null && !latest.isPinned) {
                    clipboardRepository.togglePin(latest)
                }
            }
        }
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
    }

    fun onSystemClipboardChanged(text: String?) {
        if (text.isNullOrBlank()) return
        _uiState.update {
            it.copy(
                recentSystemClip = text,
                hasPendingQuickPaste = true
            )
        }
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
        val target = if (shouldCap) ShiftState.SINGLE_SHIFT else ShiftState.OFF
        if (state.shiftState != target) {
            _uiState.update { it.copy(shiftState = target) }
        }
    }

    private fun performKeyFeedback(isSpecial: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastInteractionUpdateMs > 1500L) {
            lastInteractionUpdateMs = now
            _uiState.update { it.copy(lastInteractionTimeMs = now) }
        }
        val currentSettings = _settings.value
        if (currentSettings.hapticEnabled && hasHardwareVibrator) {
            val effect = if (isSpecial) {
                specialWaveEffects[currentSettings.vibrationStrength]
            } else {
                normalWaveEffects[currentSettings.vibrationStrength]
            }
            if (effect != null) {
                runCatching { vibrator?.vibrate(effect) }
            }
        }
        if (currentSettings.soundEnabled) {
            val sound = if (isSpecial) {
                AudioManager.FX_KEYPRESS_STANDARD
            } else {
                AudioManager.FX_KEY_CLICK
            }
            runCatching { audioManager?.playSoundEffect(sound, -1f) }
        }
    }

    companion object {
        private val SENTENCE_PUNCTUATION = charArrayOf(',', '.', '!', '?', ';', ':')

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
