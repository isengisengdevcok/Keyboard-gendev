package com.gendev.keyboard.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Local InputTargetBridge used by the interactive keyboard preview & test pad inside MainActivity.
 * Allows testing every keyboard feature (typing, delete, suggestions, selection, copy/cut/paste)
 * directly on the live preview before or after switching system IME.
 */
class PreviewInputTargetBridge(
    private val context: Context,
    private val onSwitchImeRequested: () -> Unit = {},
    private val onOpenSettingsRequested: () -> Unit = {},
    private val onActionPerformed: (String) -> Unit = {}
) : InputTargetBridge {

    private val _fieldValue = MutableStateFlow(TextFieldValue(""))
    val fieldValue: StateFlow<TextFieldValue> = _fieldValue.asStateFlow()

    fun updateFromTextField(newValue: TextFieldValue) {
        _fieldValue.value = newValue
    }

    override fun getTextBeforeCursor(maxChars: Int): String {
        val value = _fieldValue.value
        val start = value.selection.min.coerceIn(0, value.text.length)
        val from = (start - maxChars).coerceAtLeast(0)
        return value.text.substring(from, start)
    }

    override fun getTextAfterCursor(maxChars: Int): String {
        val value = _fieldValue.value
        val end = value.selection.max.coerceIn(0, value.text.length)
        val to = (end + maxChars).coerceAtMost(value.text.length)
        return value.text.substring(end, to)
    }

    override fun getSelectedText(): String {
        val value = _fieldValue.value
        if (value.selection.collapsed) return ""
        return value.text.substring(value.selection.min, value.selection.max)
    }

    override fun commitText(text: String) {
        _fieldValue.update { current ->
            val min = current.selection.min.coerceIn(0, current.text.length)
            val max = current.selection.max.coerceIn(0, current.text.length)
            val newText = current.text.replaceRange(min, max, text)
            val newCursor = min + text.length
            TextFieldValue(newText, TextRange(newCursor))
        }
    }

    override fun replaceTrailingWord(oldLength: Int, newText: String) {
        _fieldValue.update { current ->
            val min = current.selection.min.coerceIn(0, current.text.length)
            val max = current.selection.max.coerceIn(0, current.text.length)
            val replaceStart = (min - oldLength).coerceAtLeast(0)
            val updated = current.text.replaceRange(replaceStart, max, newText)
            val newCursor = replaceStart + newText.length
            TextFieldValue(updated, TextRange(newCursor))
        }
    }

    override fun deleteCharsBeforeCursor(count: Int) {
        _fieldValue.update { current ->
            val min = current.selection.min.coerceIn(0, current.text.length)
            val max = current.selection.max.coerceIn(0, current.text.length)
            if (min != max) {
                val updated = current.text.removeRange(min, max)
                TextFieldValue(updated, TextRange(min))
            } else if (min > 0) {
                val deleteStart = (min - count).coerceAtLeast(0)
                val updated = current.text.removeRange(deleteStart, min)
                TextFieldValue(updated, TextRange(deleteStart))
            } else {
                current
            }
        }
    }

    override fun deleteSelectionIfAny(): Boolean {
        val current = _fieldValue.value
        if (current.selection.collapsed) return false
        val min = current.selection.min.coerceIn(0, current.text.length)
        val max = current.selection.max.coerceIn(0, current.text.length)
        _fieldValue.value = TextFieldValue(
            text = current.text.removeRange(min, max),
            selection = TextRange(min)
        )
        return true
    }

    override fun sendEnterActionOrNewline(action: EnterActionType, isMultiline: Boolean) {
        if (action != EnterActionType.RETURN && !isMultiline) {
            onActionPerformed("Aksi tombol: ${action.name}")
        } else {
            commitText("\n")
        }
    }

    override fun moveCursor(direction: CursorDirection, extendSelection: Boolean) {
        _fieldValue.update { current ->
            val text = current.text
            val anchor = current.selection.start
            val active = current.selection.end
            val target = when (direction) {
                CursorDirection.LEFT -> (active - 1).coerceAtLeast(0)
                CursorDirection.RIGHT -> (active + 1).coerceAtMost(text.length)
                CursorDirection.UP -> 0
                CursorDirection.DOWN -> text.length
            }
            val newSel = if (extendSelection) TextRange(anchor, target) else TextRange(target)
            current.copy(selection = newSel)
        }
    }

    override fun selectAll() {
        _fieldValue.update { current ->
            current.copy(selection = TextRange(0, current.text.length))
        }
    }

    override fun copySelection() {
        val selected = getSelectedText()
        if (selected.isNotEmpty()) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Gendev Preview", selected))
            onActionPerformed("Teks disalin ke clipboard")
        }
    }

    override fun cutSelection() {
        val selected = getSelectedText()
        if (selected.isNotEmpty()) {
            copySelection()
            deleteSelectionIfAny()
            onActionPerformed("Teks dipotong")
        }
    }

    override fun pasteFromSystem() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        if (!text.isNullOrEmpty()) {
            commitText(text)
        }
    }

    override fun getCursorCapsMode(inputType: Int): Int {
        val before = getTextBeforeCursor(32)
        if (before.isEmpty()) return android.text.TextUtils.CAP_MODE_SENTENCES
        val trimmed = before.trimEnd()
        if (trimmed.isEmpty()) return android.text.TextUtils.CAP_MODE_SENTENCES
        val last = trimmed.last()
        return if (last == '.' || last == '!' || last == '?' || before.endsWith("\n")) {
            android.text.TextUtils.CAP_MODE_SENTENCES
        } else {
            0
        }
    }

    override fun switchToNextInputMethod() = onSwitchImeRequested()
    override fun openInputMethodPicker() = onSwitchImeRequested()
    override fun openSettingsApp() = onOpenSettingsRequested()
}
