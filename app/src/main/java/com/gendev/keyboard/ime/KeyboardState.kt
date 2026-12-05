package com.gendev.keyboard.ime

import com.gendev.keyboard.data.repository.WordSuggestion
import com.gendev.keyboard.model.KeyboardLanguage

enum class KeyboardLayoutMode {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMERIC
}

enum class KeyboardPanel {
    NONE,
    EMOJI,
    CLIPBOARD,
    TEXT_EDIT
}

enum class ShiftState {
    OFF,
    SINGLE_SHIFT,
    CAPS_LOCK
}

enum class EnterActionType {
    RETURN,
    SEARCH,
    SEND,
    NEXT,
    DONE,
    GO
}

data class KeyboardUiState(
    val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.LETTERS,
    val activePanel: KeyboardPanel = KeyboardPanel.NONE,
    val shiftState: ShiftState = ShiftState.SINGLE_SHIFT,
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.INDONESIAN,
    val enterAction: EnterActionType = EnterActionType.RETURN,
    val isPasswordMode: Boolean = false,
    val isNoLearningMode: Boolean = false,
    val isEmailOrUrlField: Boolean = false,
    val isMultilineField: Boolean = true,
    val currentInputType: Int = 0,
    val suggestions: List<WordSuggestion> = emptyList(),
    val currentWord: String = "",
    val hasSelection: Boolean = false,
    val isSelectionMode: Boolean = false,
    val isVoiceListening: Boolean = false,
    val voiceAvailable: Boolean = false,
    val recentSystemClip: String? = null,
    val hasPendingQuickPaste: Boolean = false,
    val isWindowVisible: Boolean = true,
    val lastInteractionTimeMs: Long = System.currentTimeMillis()
)
