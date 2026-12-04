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
    fun copySelection()
    fun cutSelection()
    fun pasteFromSystem()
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
        val before = conn.getTextBeforeCursor(1, 0)
        if (before.isNullOrEmpty()) {
            // Some WebViews/terminal fields respond better to KEYCODE_DEL at boundaries
            service.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        } else {
            conn.deleteSurroundingTextInCodePoints(count, 0)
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

    override fun copySelection() {
        ic?.performContextMenuAction(android.R.id.copy)
    }

    override fun cutSelection() {
        ic?.performContextMenuAction(android.R.id.cut)
    }

    override fun pasteFromSystem() {
        ic?.performContextMenuAction(android.R.id.paste)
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
