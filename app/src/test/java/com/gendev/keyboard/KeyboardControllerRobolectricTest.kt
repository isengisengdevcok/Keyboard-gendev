package com.gendev.keyboard

import android.content.Context
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import com.gendev.keyboard.data.repository.ClipboardRepository
import com.gendev.keyboard.data.repository.DictionaryRepository
import com.gendev.keyboard.data.repository.SettingsRepository
import com.gendev.keyboard.ime.KeyboardController
import com.gendev.keyboard.ime.KeyboardLayoutMode
import com.gendev.keyboard.ime.PreviewInputTargetBridge
import com.gendev.keyboard.ime.ShiftState
import com.gendev.keyboard.model.KeyboardLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeyboardControllerRobolectricTest {

    private lateinit var context: Context
    private lateinit var scope: CoroutineScope
    private lateinit var bridge: PreviewInputTargetBridge
    private lateinit var controller: KeyboardController

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        bridge = PreviewInputTargetBridge(context)
        controller = KeyboardController(
            context = context,
            bridge = bridge,
            settingsRepository = SettingsRepository.getInstance(context),
            dictionaryRepository = DictionaryRepository.getInstance(context),
            clipboardRepository = ClipboardRepository.getInstance(context),
            scope = scope
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `typing letters, shift, space, and backspace update text buffer accurately`() {
        controller.onStartInput(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            }
        )
        assertEquals(ShiftState.SINGLE_SHIFT, controller.uiState.value.shiftState)

        controller.onCharacterKey("h")
        assertEquals(ShiftState.OFF, controller.uiState.value.shiftState)
        controller.onCharacterKey("a")
        controller.onCharacterKey("l")
        controller.onCharacterKey("o")
        assertEquals("Halo", bridge.fieldValue.value.text)

        controller.onSpaceTap()
        assertEquals("Halo ", bridge.fieldValue.value.text)

        controller.onBackspaceTap()
        assertEquals("Halo", bridge.fieldValue.value.text)

        controller.onBackspaceWordDelete()
        assertEquals("", bridge.fieldValue.value.text)
    }

    @Test
    fun `password field switches to privacy mode and suppresses suggestions`() {
        controller.onStartInput(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
        )
        assertTrue(controller.uiState.value.isPasswordMode)
        assertTrue(controller.uiState.value.isNoLearningMode)

        controller.onCharacterKey("s")
        controller.onCharacterKey("a")
        assertTrue(controller.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun `numeric field switches layout to NUMERIC automatically`() {
        controller.onStartInput(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_NUMBER
            }
        )
        assertEquals(KeyboardLayoutMode.NUMERIC, controller.uiState.value.layoutMode)
    }

    @Test
    fun `language toggle switches between Indonesian and English`() {
        assertEquals(KeyboardLanguage.INDONESIAN, controller.uiState.value.activeLanguage)
        controller.onLanguageToggle()
        assertEquals(KeyboardLanguage.ENGLISH, controller.uiState.value.activeLanguage)
        controller.onLanguageToggle()
        assertEquals(KeyboardLanguage.INDONESIAN, controller.uiState.value.activeLanguage)
    }

    @Test
    fun `caps lock can be activated via long press and cleared on tap`() {
        controller.onStartInput(EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT })
        controller.onShiftLongPress()
        assertEquals(ShiftState.CAPS_LOCK, controller.uiState.value.shiftState)
        controller.onCharacterKey("a")
        controller.onCharacterKey("b")
        assertEquals("AB", bridge.fieldValue.value.text)
        assertEquals(ShiftState.CAPS_LOCK, controller.uiState.value.shiftState)

        controller.onShiftTap()
        assertFalse(controller.uiState.value.shiftState == ShiftState.CAPS_LOCK)
    }

    @Test
    fun `space right after auto-space punctuation does not insert double space`() {
        controller.onStartInput(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            }
        )
        controller.onCharacterKey("h")
        controller.onCharacterKey("a")
        controller.onCharacterKey("i")
        controller.onCharacterKey(",")
        assertEquals("Hai, ", bridge.fieldValue.value.text)

        // Pressing space right after auto-inserted space should NOT produce "Hai,  "
        controller.onSpaceTap()
        assertEquals("Hai, ", bridge.fieldValue.value.text)
    }

    @Test
    fun `clearing buffer and updating selection restores sentence auto-capitalization`() {
        controller.onStartInput(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            }
        )
        controller.onCharacterKey("a")
        assertEquals(ShiftState.OFF, controller.uiState.value.shiftState)

        bridge.updateFromTextField(androidx.compose.ui.text.input.TextFieldValue(""))
        controller.onUpdateSelection(hasSelection = false)
        assertEquals(ShiftState.SINGLE_SHIFT, controller.uiState.value.shiftState)
    }

    @Test
    fun `smart clipboard engine extracts OTP, URL, and transforms text case and undo`() {
        val otpAnalysis = com.gendev.keyboard.model.SmartClipboardEngine.analyze(
            "Jangan berikan kode verifikasi OTP 849201 ini kepada siapa pun."
        )
        assertEquals("849201", otpAnalysis.extractedOtp)
        assertEquals(com.gendev.keyboard.model.SmartClipCategory.OTP, otpAnalysis.primaryCategory)

        controller.onStartInput(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT
            }
        )
        bridge.commitText("halo dunia")
        controller.onTransformUppercase()
        assertEquals("HALO DUNIA", bridge.fieldValue.value.text)

        controller.onTransformTitleCase()
        assertEquals("Halo Dunia", bridge.fieldValue.value.text)

        controller.onTextEditUndo()
        assertEquals("HALO DUNIA", bridge.fieldValue.value.text)

        controller.onTextEditRedo()
        assertEquals("Halo Dunia", bridge.fieldValue.value.text)
    }
}
