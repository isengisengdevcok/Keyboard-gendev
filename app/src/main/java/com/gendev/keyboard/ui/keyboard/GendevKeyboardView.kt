package com.gendev.keyboard.ui.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.gendev.keyboard.data.db.ClipboardEntry
import com.gendev.keyboard.ime.KeyboardController
import com.gendev.keyboard.ime.KeyboardLayoutMode
import com.gendev.keyboard.ime.KeyboardPanel
import com.gendev.keyboard.ime.KeyboardUiState
import com.gendev.keyboard.ime.ShiftState
import com.gendev.keyboard.model.KeySizePreset
import com.gendev.keyboard.model.KeyboardSettings
import com.gendev.keyboard.model.OneHandedMode

private val NUMBER_ROW = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val QWERTY_ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val QWERTY_ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val QWERTY_ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

private val SYMBOLS_1_ROW_2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
private val SYMBOLS_1_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

private val SYMBOLS_2_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "∆")
private val SYMBOLS_2_ROW_2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
private val SYMBOLS_2_ROW_3 = listOf("%", "©", "®", "™", "✓", "[", "]")

private val QUICK_PUNCTUATION = listOf(",", "?", "!", "@", "#", "-", "_", "/", ":")

@Composable
fun GendevKeyboardView(
    uiState: KeyboardUiState,
    settings: KeyboardSettings,
    clipboardEntries: List<ClipboardEntry>,
    recentEmojis: List<String>,
    isPreviewMode: Boolean,
    controller: KeyboardController,
    modifier: Modifier = Modifier
) {
    val palette = rememberKeyboardPalette(settings)
    val keyHeight = settings.heightPreset.keyHeightDp.dp
    val showNumberRow = settings.showNumberRow && uiState.layoutMode == KeyboardLayoutMode.LETTERS
    val totalRows = if (showNumberRow) 5 else 4
    val panelHeight = keyHeight * totalRows + 8.dp

    var showQuickPunctuation by remember { mutableStateOf(false) }

    val baseModifier = modifier
        .fillMaxWidth()
        .background(palette.background)
        .then(if (!isPreviewMode) Modifier.navigationBarsPadding() else Modifier)

    Column(modifier = baseModifier) {
        SuggestionAndToolbarStrip(
            uiState = uiState,
            oneHandedMode = settings.oneHandedMode,
            palette = palette,
            controller = controller
        )

        AnimatedVisibility(visible = showQuickPunctuation) {
            QuickPunctuationStrip(
                palette = palette,
                onSelect = { punct ->
                    showQuickPunctuation = false
                    controller.onCharacterKey(punct)
                },
                onDismiss = { showQuickPunctuation = false }
            )
        }

        when (uiState.activePanel) {
            KeyboardPanel.EMOJI -> {
                EmojiPickerPanel(
                    recentEmojis = recentEmojis,
                    panelHeight = panelHeight,
                    palette = palette,
                    onEmojiTap = { controller.onEmojiSelected(it) },
                    onBackspaceTap = { controller.onBackspaceTap() },
                    onBackToLetters = { controller.onTogglePanel(KeyboardPanel.EMOJI) }
                )
            }

            KeyboardPanel.CLIPBOARD -> {
                ClipboardPanel(
                    entries = clipboardEntries,
                    panelHeight = panelHeight,
                    palette = palette,
                    onPasteEntry = { controller.onClipboardItemSelected(it) },
                    onTogglePin = { controller.onToggleClipboardPin(it) },
                    onDeleteEntry = { controller.onDeleteClipboardItem(it) },
                    onClearUnpinned = { controller.onClearUnpinnedClipboard() },
                    onBackToLetters = { controller.onTogglePanel(KeyboardPanel.CLIPBOARD) }
                )
            }

            KeyboardPanel.TEXT_EDIT -> {
                TextEditPanel(
                    isSelectionMode = uiState.isSelectionMode,
                    panelHeight = panelHeight,
                    palette = palette,
                    controller = controller,
                    onBackToLetters = { controller.onTogglePanel(KeyboardPanel.TEXT_EDIT) }
                )
            }

            KeyboardPanel.NONE -> {
                val keyboardContent: @Composable (Modifier) -> Unit = { kbMod ->
                    Column(
                        modifier = kbMod.padding(horizontal = 3.dp, vertical = 4.dp)
                    ) {
                        when (uiState.layoutMode) {
                            KeyboardLayoutMode.LETTERS -> LettersKeyboardGrid(
                                uiState = uiState,
                                settings = settings,
                                palette = palette,
                                keyHeight = keyHeight,
                                showNumberRow = showNumberRow,
                                controller = controller,
                                onLongPressPeriod = { showQuickPunctuation = !showQuickPunctuation }
                            )

                            KeyboardLayoutMode.SYMBOLS_1 -> SymbolsKeyboardGrid(
                                page = 1,
                                uiState = uiState,
                                settings = settings,
                                palette = palette,
                                keyHeight = keyHeight,
                                controller = controller
                            )

                            KeyboardLayoutMode.SYMBOLS_2 -> SymbolsKeyboardGrid(
                                page = 2,
                                uiState = uiState,
                                settings = settings,
                                palette = palette,
                                keyHeight = keyHeight,
                                controller = controller
                            )

                            KeyboardLayoutMode.NUMERIC -> NumericKeyboardGrid(
                                uiState = uiState,
                                settings = settings,
                                palette = palette,
                                keyHeight = keyHeight,
                                controller = controller
                            )
                        }
                    }
                }

                when (settings.oneHandedMode) {
                    OneHandedMode.OFF -> {
                        keyboardContent(Modifier.fillMaxWidth())
                    }

                    OneHandedMode.LEFT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            keyboardContent(Modifier.weight(0.84f))
                            OneHandedSideDock(
                                isKeyboardOnLeft = true,
                                palette = palette,
                                height = panelHeight,
                                onFlipSide = { controller.onFlipOneHandedSide() },
                                onExpandFull = { controller.onExitOneHandedMode() },
                                modifier = Modifier.weight(0.16f)
                            )
                        }
                    }

                    OneHandedMode.RIGHT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OneHandedSideDock(
                                isKeyboardOnLeft = false,
                                palette = palette,
                                height = panelHeight,
                                onFlipSide = { controller.onFlipOneHandedSide() },
                                onExpandFull = { controller.onExitOneHandedMode() },
                                modifier = Modifier.weight(0.16f)
                            )
                            keyboardContent(Modifier.weight(0.84f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LettersKeyboardGrid(
    uiState: KeyboardUiState,
    settings: KeyboardSettings,
    palette: KeyboardPalette,
    keyHeight: Dp,
    showNumberRow: Boolean,
    controller: KeyboardController,
    onLongPressPeriod: () -> Unit
) {
    val sizePreset = settings.keySizePreset
    val isUpper = uiState.shiftState != ShiftState.OFF

    if (showNumberRow) {
        Row(modifier = Modifier.fillMaxWidth()) {
            NUMBER_ROW.forEach { digit ->
                CharacterKeyButton(
                    label = digit,
                    palette = palette,
                    keyHeight = keyHeight * 0.88f,
                    sizePreset = sizePreset,
                    showPopup = settings.showKeyPopup,
                    onTap = { controller.onCharacterKey(digit) },
                    modifier = Modifier.weight(1f),
                    testTag = "key_num_$digit"
                )
            }
        }
    }

    // Row 1: Q W E R T Y U I O P
    Row(modifier = Modifier.fillMaxWidth()) {
        QWERTY_ROW_1.forEachIndexed { idx, ch ->
            val label = if (isUpper) ch.uppercase() else ch
            val hint = if (!showNumberRow) NUMBER_ROW[idx] else null
            CharacterKeyButton(
                label = label,
                secondaryHint = hint,
                palette = palette,
                keyHeight = keyHeight,
                sizePreset = sizePreset,
                showPopup = settings.showKeyPopup,
                onTap = { controller.onCharacterKey(label) },
                onLongPress = if (!showNumberRow) {
                    { controller.onCharacterKey(NUMBER_ROW[idx]) }
                } else null,
                modifier = Modifier.weight(1f),
                testTag = "key_$ch"
            )
        }
    }

    // Row 2: A S D F G H J K L (slightly indented for ergonomic Gboard balance)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        QWERTY_ROW_2.forEach { ch ->
            val label = if (isUpper) ch.uppercase() else ch
            CharacterKeyButton(
                label = label,
                palette = palette,
                keyHeight = keyHeight,
                sizePreset = sizePreset,
                showPopup = settings.showKeyPopup,
                onTap = { controller.onCharacterKey(label) },
                modifier = Modifier.weight(1f),
                testTag = "key_$ch"
            )
        }
    }

    // Row 3: Shift + Z X C V B N M + Backspace
    Row(modifier = Modifier.fillMaxWidth()) {
        ShiftKeyButton(
            shiftState = uiState.shiftState,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onShiftTap() },
            onLongPress = { controller.onShiftLongPress() },
            modifier = Modifier.weight(1.45f)
        )
        QWERTY_ROW_3.forEach { ch ->
            val label = if (isUpper) ch.uppercase() else ch
            CharacterKeyButton(
                label = label,
                palette = palette,
                keyHeight = keyHeight,
                sizePreset = sizePreset,
                showPopup = settings.showKeyPopup,
                onTap = { controller.onCharacterKey(label) },
                modifier = Modifier.weight(1f),
                testTag = "key_$ch"
            )
        }
        BackspaceKeyButton(
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onBackspaceTap() },
            onRepeatWordDelete = { controller.onBackspaceWordDelete() },
            modifier = Modifier.weight(1.45f)
        )
    }

    // Row 4: ?123 | , | Globe | Space | Emoji/. | Enter
    BottomUtilityRow(
        leftSwitchLabel = "?123",
        onLeftSwitch = { controller.onLayoutModeChange(KeyboardLayoutMode.SYMBOLS_1) },
        leftCommaOrAlt = if (uiState.isEmailOrUrlField) "@" else ",",
        uiState = uiState,
        palette = palette,
        keyHeight = keyHeight,
        sizePreset = sizePreset,
        showPopup = settings.showKeyPopup,
        controller = controller,
        onLongPressPeriod = onLongPressPeriod
    )
}

@Composable
private fun SymbolsKeyboardGrid(
    page: Int,
    uiState: KeyboardUiState,
    settings: KeyboardSettings,
    palette: KeyboardPalette,
    keyHeight: Dp,
    controller: KeyboardController
) {
    val sizePreset = settings.keySizePreset
    val row1 = if (page == 1) NUMBER_ROW else SYMBOLS_2_ROW_1
    val row2 = if (page == 1) SYMBOLS_1_ROW_2 else SYMBOLS_2_ROW_2
    val row3 = if (page == 1) SYMBOLS_1_ROW_3 else SYMBOLS_2_ROW_3

    Row(modifier = Modifier.fillMaxWidth()) {
        row1.forEach { sym ->
            CharacterKeyButton(
                label = sym,
                palette = palette,
                keyHeight = keyHeight,
                sizePreset = sizePreset,
                showPopup = settings.showKeyPopup,
                onTap = { controller.onCharacterKey(sym) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        row2.forEach { sym ->
            CharacterKeyButton(
                label = sym,
                palette = palette,
                keyHeight = keyHeight,
                sizePreset = sizePreset,
                showPopup = settings.showKeyPopup,
                onTap = { controller.onCharacterKey(sym) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        SpecialKeyButton(
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            contentDescriptionText = if (page == 1) "Simbol lainnya" else "Simbol halaman 1",
            onTap = {
                controller.onLayoutModeChange(
                    if (page == 1) KeyboardLayoutMode.SYMBOLS_2 else KeyboardLayoutMode.SYMBOLS_1
                )
            },
            modifier = Modifier.weight(1.45f)
        ) { tint ->
            Text(
                text = if (page == 1) "=\\<" else "?123",
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        row3.forEach { sym ->
            CharacterKeyButton(
                label = sym,
                palette = palette,
                keyHeight = keyHeight,
                sizePreset = sizePreset,
                showPopup = settings.showKeyPopup,
                onTap = { controller.onCharacterKey(sym) },
                modifier = Modifier.weight(1f)
            )
        }
        BackspaceKeyButton(
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onBackspaceTap() },
            onRepeatWordDelete = { controller.onBackspaceWordDelete() },
            modifier = Modifier.weight(1.45f)
        )
    }

    BottomUtilityRow(
        leftSwitchLabel = "ABC",
        onLeftSwitch = { controller.onLayoutModeChange(KeyboardLayoutMode.LETTERS) },
        leftCommaOrAlt = if (page == 1) "," else "<",
        rightPeriodOrAlt = if (page == 1) "." else ">",
        uiState = uiState,
        palette = palette,
        keyHeight = keyHeight,
        sizePreset = sizePreset,
        showPopup = settings.showKeyPopup,
        controller = controller,
        onLongPressPeriod = {}
    )
}

@Composable
private fun BottomUtilityRow(
    leftSwitchLabel: String,
    onLeftSwitch: () -> Unit,
    leftCommaOrAlt: String,
    rightPeriodOrAlt: String = ".",
    uiState: KeyboardUiState,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    showPopup: Boolean,
    controller: KeyboardController,
    onLongPressPeriod: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        SpecialKeyButton(
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            contentDescriptionText = leftSwitchLabel,
            onTap = onLeftSwitch,
            modifier = Modifier.weight(1.35f),
            testTag = "key_layout_switch"
        ) { tint ->
            Text(
                text = leftSwitchLabel,
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        CharacterKeyButton(
            label = leftCommaOrAlt,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            showPopup = showPopup,
            onTap = { controller.onCharacterKey(leftCommaOrAlt) },
            modifier = Modifier.weight(0.95f),
            testTag = "key_comma"
        )

        LanguageSwitchKeyButton(
            languageCode = uiState.activeLanguage.shortLabel,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onLanguageToggle() },
            onLongPress = { controller.onLanguageLongPress() },
            modifier = Modifier.weight(0.95f)
        )

        SpacebarKeyButton(
            languageLabel = uiState.activeLanguage.displayName,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onSpaceTap() },
            onSwipeStep = { dir -> controller.onCursorSwipeStep(dir) },
            onLongPress = { controller.onLanguageLongPress() },
            modifier = Modifier.weight(3.9f)
        )

        SpecialKeyButton(
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            contentDescriptionText = stringResource(R.string.cd_emoji),
            onTap = { controller.onTogglePanel(KeyboardPanel.EMOJI) },
            modifier = Modifier.weight(0.95f),
            testTag = "key_emoji_bottom"
        ) { tint ->
            Icon(
                imageVector = Icons.Rounded.EmojiEmotions,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }

        CharacterKeyButton(
            label = rightPeriodOrAlt,
            secondaryHint = if (rightPeriodOrAlt == ".") "?" else null,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            showPopup = showPopup,
            onTap = { controller.onCharacterKey(rightPeriodOrAlt) },
            onLongPress = onLongPressPeriod,
            modifier = Modifier.weight(0.95f),
            testTag = "key_period"
        )

        EnterActionKeyButton(
            enterAction = uiState.enterAction,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onEnterTap() },
            modifier = Modifier.weight(1.45f)
        )
    }
}

@Composable
private fun NumericKeyboardGrid(
    uiState: KeyboardUiState,
    settings: KeyboardSettings,
    palette: KeyboardPalette,
    keyHeight: Dp,
    controller: KeyboardController
) {
    val sizePreset = settings.keySizePreset
    val rows = listOf(
        listOf("+", "1", "2", "3", "-"),
        listOf("(", "4", "5", "6", ")"),
        listOf("*", "7", "8", "9", "#")
    )

    rows.forEachIndexed { rowIdx, keys ->
        Row(modifier = Modifier.fillMaxWidth()) {
            keys.forEachIndexed { colIdx, key ->
                val isDigit = colIdx in 1..3
                if (isDigit) {
                    CharacterKeyButton(
                        label = key,
                        palette = palette,
                        keyHeight = keyHeight,
                        sizePreset = sizePreset,
                        showPopup = false,
                        onTap = { controller.onCharacterKey(key) },
                        modifier = Modifier.weight(1.3f),
                        testTag = "key_pad_$key"
                    )
                } else if (rowIdx == 2 && colIdx == 4) {
                    BackspaceKeyButton(
                        palette = palette,
                        keyHeight = keyHeight,
                        sizePreset = sizePreset,
                        onTap = { controller.onBackspaceTap() },
                        onRepeatWordDelete = { controller.onBackspaceWordDelete() },
                        modifier = Modifier.weight(0.9f)
                    )
                } else {
                    SpecialKeyButton(
                        palette = palette,
                        keyHeight = keyHeight,
                        sizePreset = sizePreset,
                        contentDescriptionText = key,
                        onTap = { controller.onCharacterKey(key) },
                        modifier = Modifier.weight(0.9f)
                    ) { tint ->
                        Text(
                            text = key,
                            color = tint,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Bottom numeric row: ABC | , | 0 | . | Enter
    Row(modifier = Modifier.fillMaxWidth()) {
        SpecialKeyButton(
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            contentDescriptionText = "Huruf ABC",
            onTap = { controller.onLayoutModeChange(KeyboardLayoutMode.LETTERS) },
            modifier = Modifier.weight(0.9f)
        ) { tint ->
            Text(
                text = "ABC",
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        CharacterKeyButton(
            label = ",",
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            showPopup = false,
            onTap = { controller.onCharacterKey(",") },
            modifier = Modifier.weight(1.3f)
        )
        CharacterKeyButton(
            label = "0",
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            showPopup = false,
            onTap = { controller.onCharacterKey("0") },
            modifier = Modifier.weight(1.3f),
            testTag = "key_pad_0"
        )
        CharacterKeyButton(
            label = ".",
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            showPopup = false,
            onTap = { controller.onCharacterKey(".") },
            modifier = Modifier.weight(1.3f)
        )
        EnterActionKeyButton(
            enterAction = uiState.enterAction,
            palette = palette,
            keyHeight = keyHeight,
            sizePreset = sizePreset,
            onTap = { controller.onEnterTap() },
            modifier = Modifier.weight(0.9f)
        )
    }
}

@Composable
private fun QuickPunctuationStrip(
    palette: KeyboardPalette,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = palette.toolbarBg,
        border = BorderStroke(0.5.dp, palette.divider),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            QUICK_PUNCTUATION.forEach { p ->
                Surface(
                    onClick = { onSelect(p) },
                    shape = RoundedCornerShape(8.dp),
                    color = palette.keyBg,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = p,
                            color = palette.keyText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                color = palette.specialKeyBg,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = "✕", color = palette.keySubText, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun OneHandedSideDock(
    isKeyboardOnLeft: Boolean,
    palette: KeyboardPalette,
    height: Dp,
    onFlipSide: () -> Unit,
    onExpandFull: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(height)
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = onExpandFull, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = Icons.Rounded.CloseFullscreen,
                contentDescription = "Perlebar penuh",
                tint = palette.keySubText
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        IconButton(onClick = onFlipSide, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (isKeyboardOnLeft) {
                    Icons.AutoMirrored.Rounded.ArrowForward
                } else {
                    Icons.AutoMirrored.Rounded.ArrowBack
                },
                contentDescription = "Pindah sisi satu tangan",
                tint = palette.accentBg
            )
        }
    }
}
