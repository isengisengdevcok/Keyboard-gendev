package com.gendev.keyboard.ime

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager

interface InputTargetBridge {
    fun getTextBeforeCursor(maxChars: Int): String
    fun getTextAfterCursor(maxChars: Int): String
    fun getSelectedText(): String
    fun commitText(text: String)
    fun replaceTrailingWord(oldLength: Int, newText: String)
    fun deleteCharsBeforeCursor(count: Int)
    fun deleteSelectionIfAny(): Boolean
    fun sendEnterActionOrNewline(action: EnterActionType, isMultiline: Boolean)
    fun moveCursor(direction: CursorDirection, extendSelection: Boolean)
    fun selectAll()
    fun copySelection(): Boolean
    fun cutSelection(): Boolean
    fun pasteFromSystem()
    fun undo()
    fun redo()
    fun getFullOrSurroundingText(maxChars: Int = 2048): String
    fun replaceSelectionOrAll(transform: (String) -> String): Boolean
    fun getCursorCapsMode(inputType: Int): Int
    fun switchToNextInputMethod()
    fun openInputMethodPicker()
    fun openSettingsApp()
}

enum class CursorDirection {
    LEFT,
    RIGHT,
    UP,
    DOWN
}

class ImeInputTargetBridge(
    private val service: InputMethodService,
    private val onOpenSettings: () -> Unit
) : InputTargetBridge {

    private val ic: InputConnection?
        get() = service.currentInputConnection

    override fun getTextBeforeCursor(maxChars: Int): String {
        return ic?.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()
    }

    override fun getTextAfterCursor(maxChars: Int): String {
        return ic?.getTextAfterCursor(maxChars, 0)?.toString().orEmpty()
    }

    override fun getSelectedText(): String {
        return ic?.getSelectedText(0)?.toString().orEmpty()
    }

    override fun commitText(text: String) {
        val conn = ic ?: return
        conn.finishComposingText()
        conn.commitText(text, 1)
    }

    override fun replaceTrailingWord(oldLength: Int, newText: String) {
        val conn = ic ?: return
        conn.beginBatchEdit()
        try {
            conn.finishComposingText()
            if (oldLength > 0) {
                conn.deleteSurroundingTextInCodePoints(oldLength, 0)
            }
            conn.commitText(newText, 1)
        } finally {
            conn.endBatchEdit()
        }
    }

    override fun deleteCharsBeforeCursor(count: Int) {
        val conn = ic ?: return
        if (count <= 0) return
        val deleted = conn.deleteSurroundingTextInCodePoints(count, 0)
        if (!deleted && count == 1) {
            service.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    override fun deleteSelectionIfAny(): Boolean {
        val conn = ic ?: return false
        val selected = conn.getSelectedText(0)
        return if (!selected.isNullOrEmpty()) {
            conn.commitText("", 1)
            true
        } else {
            false
        }
    }

    override fun sendEnterActionOrNewline(action: EnterActionType, isMultiline: Boolean) {
        val conn = ic ?: return
        val editorAction = when (action) {
            EnterActionType.SEARCH -> android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            EnterActionType.SEND -> android.view.inputmethod.EditorInfo.IME_ACTION_SEND
            EnterActionType.NEXT -> android.view.inputmethod.EditorInfo.IME_ACTION_NEXT
            EnterActionType.DONE -> android.view.inputmethod.EditorInfo.IME_ACTION_DONE
            EnterActionType.GO -> android.view.inputmethod.EditorInfo.IME_ACTION_GO
            EnterActionType.RETURN -> android.view.inputmethod.EditorInfo.IME_ACTION_NONE
        }
        if (editorAction != android.view.inputmethod.EditorInfo.IME_ACTION_NONE) {
            val handled = conn.performEditorAction(editorAction)
            if (handled) return
        }
        if (isMultiline || action == EnterActionType.RETURN) {
            service.sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        } else {
            conn.commitText("\n", 1)
        }
    }

    override fun moveCursor(direction: CursorDirection, extendSelection: Boolean) {
        val conn = ic ?: return
        val keyCode = when (direction) {
            CursorDirection.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            CursorDirection.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
            CursorDirection.UP -> KeyEvent.KEYCODE_DPAD_UP
            CursorDirection.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        }
        val now = SystemClock.uptimeMillis()
        if (extendSelection) {
            conn.sendKeyEvent(
                KeyEvent(
                    now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT,
                    0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                    KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
                )
            )
        }
        conn.sendKeyEvent(
            KeyEvent(
                now, now, KeyEvent.ACTION_DOWN, keyCode,
                0, if (extendSelection) KeyEvent.META_SHIFT_ON else 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
        conn.sendKeyEvent(
            KeyEvent(
                now, now, KeyEvent.ACTION_UP, keyCode,
                0, if (extendSelection) KeyEvent.META_SHIFT_ON else 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
            )
        )
        if (extendSelection) {
            conn.sendKeyEvent(
                KeyEvent(
                    now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT,
                    0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                    KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
                )
            )
        }
    }

    override fun selectAll() {
        ic?.performContextMenuAction(android.R.id.selectAll)
    }

    override fun copySelection(): Boolean {
        val conn = ic ?: return false
        val selected = conn.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            conn.performContextMenuAction(android.R.id.copy)
            return true
        }
        // Smart Copy All fallback when no selection is active
        val full = getFullOrSurroundingText()
        if (full.isNotEmpty()) {
            val cm = service.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Gendev Smart Copy", full))
            return true
        }
        return false
    }

    override fun cutSelection(): Boolean {
        val conn = ic ?: return false
        val selected = conn.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            conn.performContextMenuAction(android.R.id.cut)
            return true
        }
        val before = conn.getTextBeforeCursor(2048, 0)?.toString().orEmpty()
        val after = conn.getTextAfterCursor(2048, 0)?.toString().orEmpty()
        val full = before + after
        if (full.isNotEmpty()) {
            val cm = service.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Gendev Smart Cut", full))
            conn.beginBatchEdit()
            try {
                conn.deleteSurroundingText(before.length, after.length)
            } finally {
                conn.endBatchEdit()
            }
            return true
        }
        return false
    }

    override fun pasteFromSystem() {
        val conn = ic ?: return
        val cm = service.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(service)?.toString()
        if (!clipText.isNullOrEmpty()) {
            conn.finishComposingText()
            conn.commitText(clipText, 1)
        } else {
            conn.performContextMenuAction(android.R.id.paste)
        }
    }

    override fun undo() {
        val conn = ic ?: return
        val handled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            conn.performContextMenuAction(android.R.id.undo)
        } else false
        if (!handled) {
            sendCtrlKeyCombo(conn, KeyEvent.KEYCODE_Z, shift = false)
        }
    }

    override fun redo() {
        val conn = ic ?: return
        val handled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            conn.performContextMenuAction(android.R.id.redo)
        } else false
        if (!handled) {
            sendCtrlKeyCombo(conn, KeyEvent.KEYCODE_Z, shift = true)
        }
    }

    override fun getFullOrSurroundingText(maxChars: Int): String {
        val conn = ic ?: return ""
        val selected = conn.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) return selected
        val before = conn.getTextBeforeCursor(maxChars, 0)?.toString().orEmpty()
        val after = conn.getTextAfterCursor(maxChars, 0)?.toString().orEmpty()
        return before + after
    }

    override fun replaceSelectionOrAll(transform: (String) -> String): Boolean {
        val conn = ic ?: return false
        val selected = conn.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            val transformed = transform(selected)
            conn.commitText(transformed, 1)
            return true
        }
        val before = conn.getTextBeforeCursor(1024, 0)?.toString().orEmpty()
        val after = conn.getTextAfterCursor(1024, 0)?.toString().orEmpty()
        val full = before + after
        if (full.isEmpty()) return false
        val transformed = transform(full)
        conn.beginBatchEdit()
        try {
            conn.deleteSurroundingText(before.length, after.length)
            conn.commitText(transformed, 1)
        } finally {
            conn.endBatchEdit()
        }
        return true
    }

    private fun sendCtrlKeyCombo(conn: InputConnection, keyCode: Int, shift: Boolean) {
        val now = SystemClock.uptimeMillis()
        val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or
            (if (shift) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0)
        conn.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        conn.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    override fun getCursorCapsMode(inputType: Int): Int {
        return ic?.getCursorCapsMode(inputType) ?: 0
    }

    override fun switchToNextInputMethod() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            service.switchToNextInputMethod(false)
        } else {
            @Suppress("DEPRECATION")
            val imm = service.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            @Suppress("DEPRECATION")
            imm?.switchToNextInputMethod(service.window?.window?.attributes?.token, false)
        }
    }

    override fun openInputMethodPicker() {
        val imm = service.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun openSettingsApp() {
        onOpenSettings()
    }
}
