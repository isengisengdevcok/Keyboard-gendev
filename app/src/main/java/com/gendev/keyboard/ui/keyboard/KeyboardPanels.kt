package com.gendev.keyboard.ui.keyboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.gendev.keyboard.data.db.ClipboardEntry
import com.gendev.keyboard.data.repository.WordSuggestion
import com.gendev.keyboard.ime.CursorDirection
import com.gendev.keyboard.ime.KeyboardController
import com.gendev.keyboard.ime.KeyboardLayoutMode
import com.gendev.keyboard.ime.KeyboardPanel
import com.gendev.keyboard.ime.KeyboardUiState
import com.gendev.keyboard.model.EmojiCatalog
import com.gendev.keyboard.model.OneHandedMode

@Composable
fun SuggestionAndToolbarStrip(
    uiState: KeyboardUiState,
    oneHandedMode: OneHandedMode,
    palette: KeyboardPalette,
    controller: KeyboardController
) {
    var forceShowToolbar by remember(uiState.currentWord, uiState.suggestions) {
        mutableStateOf(false)
    }

    Surface(
        color = palette.toolbarBg,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        when {
            uiState.isPasswordMode || uiState.isNoLearningMode -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.accentBg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Mode Privat • Prediksi nonaktif",
                            color = palette.keySubText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        ToolbarIconButton(
                            icon = Icons.Rounded.OpenWith,
                            contentDescription = stringResource(R.string.cd_text_edit),
                            isActive = uiState.activePanel == KeyboardPanel.TEXT_EDIT,
                            palette = palette,
                            onClick = { controller.onTogglePanel(KeyboardPanel.TEXT_EDIT) }
                        )
                        ToolbarIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            isActive = false,
                            palette = palette,
                            onClick = { controller.onOpenSettings() }
                        )
                    }
                }
            }

            uiState.suggestions.isNotEmpty() && !forceShowToolbar && uiState.activePanel == KeyboardPanel.NONE -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { forceShowToolbar = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Tampilkan toolbar",
                            tint = palette.keySubText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    uiState.suggestions.forEachIndexed { index, suggestion ->
                        SuggestionChip(
                            suggestion = suggestion,
                            isPrimary = index == 0,
                            palette = palette,
                            onClick = { controller.onSuggestionTap(suggestion) },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 3.dp)
                        )
                    }
                }
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (forceShowToolbar && uiState.suggestions.isNotEmpty() && uiState.activePanel == KeyboardPanel.NONE) {
                        ToolbarIconButton(
                            icon = Icons.Rounded.AutoAwesome,
                            contentDescription = "Kembali ke saran kata",
                            isActive = true,
                            palette = palette,
                            onClick = { forceShowToolbar = false }
                        )
                    }
                    ToolbarIconButton(
                        icon = Icons.Rounded.EmojiEmotions,
                        contentDescription = stringResource(R.string.cd_emoji),
                        isActive = uiState.activePanel == KeyboardPanel.EMOJI,
                        palette = palette,
                        testTag = "toolbar_emoji",
                        onClick = { controller.onTogglePanel(KeyboardPanel.EMOJI) }
                    )
                    ToolbarIconButton(
                        icon = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.cd_clipboard),
                        isActive = uiState.activePanel == KeyboardPanel.CLIPBOARD,
                        palette = palette,
                        testTag = "toolbar_clipboard",
                        onClick = { controller.onTogglePanel(KeyboardPanel.CLIPBOARD) }
                    )
                    ToolbarIconButton(
                        icon = Icons.Rounded.OpenWith,
                        contentDescription = stringResource(R.string.cd_text_edit),
                        isActive = uiState.activePanel == KeyboardPanel.TEXT_EDIT,
                        palette = palette,
                        testTag = "toolbar_edit",
                        onClick = { controller.onTogglePanel(KeyboardPanel.TEXT_EDIT) }
                    )
                    ToolbarIconButton(
                        icon = Icons.Rounded.Dialpad,
                        contentDescription = "Mode Numerik",
                        isActive = uiState.layoutMode == KeyboardLayoutMode.NUMERIC,
                        palette = palette,
                        testTag = "toolbar_numeric",
                        onClick = {
                            val next = if (uiState.layoutMode == KeyboardLayoutMode.NUMERIC) {
                                KeyboardLayoutMode.LETTERS
                            } else {
                                KeyboardLayoutMode.NUMERIC
                            }
                            controller.onLayoutModeChange(next)
                        }
                    )
                    ToolbarIconButton(
                        icon = Icons.Rounded.Smartphone,
                        contentDescription = stringResource(R.string.cd_one_handed),
                        isActive = oneHandedMode != OneHandedMode.OFF,
                        palette = palette,
                        testTag = "toolbar_one_handed",
                        onClick = { controller.onToggleOneHandedMode() }
                    )
                    if (uiState.voiceAvailable) {
                        ToolbarIconButton(
                            icon = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice),
                            isActive = uiState.isVoiceListening,
                            palette = palette,
                            testTag = "toolbar_voice",
                            onClick = { controller.onVoiceButtonTap() }
                        )
                    }
                    Surface(
                        onClick = { controller.onLanguageToggle() },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.keyBg,
                        border = BorderStroke(0.5.dp, palette.keyBorder),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("toolbar_lang_badge")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.activeLanguage.shortLabel,
                                color = palette.accentBg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    ToolbarIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        isActive = false,
                        palette = palette,
                        testTag = "toolbar_settings",
                        onClick = { controller.onOpenSettings() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionChip(
    suggestion: WordSuggestion,
    isPrimary: Boolean,
    palette: KeyboardPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(32.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (isPrimary) palette.accentSoftBg else palette.keyBg.copy(alpha = 0.7f),
        border = if (isPrimary) BorderStroke(0.7.dp, palette.accentBg.copy(alpha = 0.5f)) else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = suggestion.text,
                color = if (isPrimary) palette.accentBg else palette.keyText,
                fontSize = 13.5.sp,
                fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    palette: KeyboardPalette,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) palette.accentSoftBg else palette.toolbarBg,
        modifier = Modifier
            .size(36.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) palette.accentBg else palette.keySubText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun EmojiPickerPanel(
    recentEmojis: List<String>,
    panelHeight: Dp,
    palette: KeyboardPalette,
    onEmojiTap: (String) -> Unit,
    onBackspaceTap: () -> Unit,
    onBackToLetters: () -> Unit
) {
    val allTabs = remember(recentEmojis) {
        val recentCat = if (recentEmojis.isNotEmpty()) {
            listOf(
                com.gendev.keyboard.model.EmojiCategory(
                    id = "recent",
                    label = "Terbaru",
                    iconEmoji = "🕒",
                    emojis = recentEmojis
                )
            )
        } else {
            emptyList()
        }
        recentCat + EmojiCatalog.categories
    }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedTabIndex.coerceIn(0, (allTabs.size - 1).coerceAtLeast(0))
    val currentCategory = allTabs.getOrNull(safeIndex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(palette.toolbarBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            allTabs.forEachIndexed { idx, cat ->
                val selected = idx == safeIndex
                Surface(
                    onClick = { selectedTabIndex = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.accentSoftBg else palette.toolbarBg,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = cat.iconEmoji, fontSize = 16.sp)
                    }
                }
            }
        }

        if (currentCategory != null) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 44.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(6.dp)
            ) {
                items(currentCategory.emojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEmojiTap(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 23.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackToLetters,
                shape = RoundedCornerShape(10.dp),
                color = palette.specialKeyBg,
                modifier = Modifier.height(36.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ABC",
                        color = palette.keyText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text(
                text = currentCategory?.label.orEmpty(),
                color = palette.keySubText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = onBackspaceTap,
                shape = RoundedCornerShape(10.dp),
                color = palette.specialKeyBg,
                modifier = Modifier.size(width = 52.dp, height = 36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ClipboardPanel(
    entries: List<ClipboardEntry>,
    panelHeight: Dp,
    palette: KeyboardPalette,
    onPasteEntry: (ClipboardEntry) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onClearUnpinned: () -> Unit,
    onBackToLetters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = palette.accentBg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Clipboard (${entries.size})",
                    color = palette.keyText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entries.any { !it.isPinned }) {
                    Surface(
                        onClick = onClearUnpinned,
                        shape = RoundedCornerShape(8.dp),
                        color = palette.specialKeyBg
                    ) {
                        Text(
                            text = "Bersihkan",
                            color = palette.keySubText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                Surface(
                    onClick = onBackToLetters,
                    shape = RoundedCornerShape(8.dp),
                    color = palette.accentSoftBg
                ) {
                    Text(
                        text = "ABC",
                        color = palette.accentBg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada teks disalin.\nTeks yang disalin (selain sandi) tersimpan otomatis di perangkat ini.",
                    color = palette.keySubText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    Surface(
                        onClick = { onPasteEntry(entry) },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.keyBg,
                        border = BorderStroke(
                            width = if (entry.isPinned) 1.dp else 0.5.dp,
                            color = if (entry.isPinned) palette.accentBg.copy(alpha = 0.6f) else palette.keyBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.text,
                                color = palette.keyText,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onTogglePin(entry) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (entry.isPinned) "Lepas sematan" else "Sematkan",
                                    tint = if (entry.isPinned) palette.accentBg else palette.keySubText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteEntry(entry.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus item",
                                    tint = palette.keySubText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TextEditPanel(
    isSelectionMode: Boolean,
    panelHeight: Dp,
    palette: KeyboardPalette,
    controller: KeyboardController,
    onBackToLetters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Navigasi & Edit Teks",
                color = palette.keyText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onBackToLetters,
                shape = RoundedCornerShape(8.dp),
                color = palette.accentSoftBg
            ) {
                Text(
                    text = "ABC",
                    color = palette.accentBg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Directional Pad + Selection Toggle (flexible height so it never clips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditActionTile(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = "Kiri",
                palette = palette,
                stacked = true,
                onClick = { controller.onCursorSwipeStep(CursorDirection.LEFT) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditActionTile(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    label = "Atas",
                    palette = palette,
                    stacked = false,
                    onClick = { controller.onCursorSwipeStep(CursorDirection.UP) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                EditActionTile(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    label = "Bawah",
                    palette = palette,
                    stacked = false,
                    onClick = { controller.onCursorSwipeStep(CursorDirection.DOWN) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
            EditActionTile(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                label = "Kanan",
                palette = palette,
                stacked = true,
                onClick = { controller.onCursorSwipeStep(CursorDirection.RIGHT) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            EditActionTile(
                icon = Icons.Rounded.TextFields,
                label = if (isSelectionMode) "Aktif" else "Pilih",
                isActive = isSelectionMode,
                palette = palette,
                stacked = true,
                onClick = { controller.onToggleSelectionMode() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        HorizontalDivider(color = palette.divider)

        // Clipboard / Selection Operations
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditActionTile(
                icon = Icons.Rounded.SelectAll,
                label = "Semua",
                palette = palette,
                stacked = true,
                onClick = { controller.onTextEditSelectAll() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            EditActionTile(
                icon = Icons.Rounded.ContentCopy,
                label = "Salin",
                palette = palette,
                stacked = true,
                onClick = { controller.onTextEditCopy() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            EditActionTile(
                icon = Icons.Rounded.ContentCut,
                label = "Potong",
                palette = palette,
                stacked = true,
                onClick = { controller.onTextEditCut() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            EditActionTile(
                icon = Icons.Rounded.ContentPaste,
                label = "Tempel",
                palette = palette,
                stacked = true,
                onClick = { controller.onTextEditPaste() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun EditActionTile(
    icon: ImageVector,
    label: String,
    palette: KeyboardPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = true,
    isActive: Boolean = false
) {
    val contentColor = if (isActive) palette.accentContent else palette.keyText
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) palette.accentBg else palette.keyBg,
        border = BorderStroke(0.5.dp, if (isActive) palette.accentBg else palette.keyBorder)
    ) {
        if (stacked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    color = contentColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = label,
                    color = contentColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
