package com.gendev.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.gendev.keyboard.data.repository.SpellEngine
import com.gendev.keyboard.ime.EnterActionType
import com.gendev.keyboard.ime.KeyboardController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellEngineAndImePolicyTest {

    private val engine = SpellEngine()
    private val sampleIdDict = mapOf(
        "selamat" to 500,
        "selalu" to 450,
        "tidak" to 890,
        "terimakasih" to 400,
        "belajar" to 320,
        "pagi" to 410
    )

    @Test
    fun `prefix suggestions return Indonesian matches sorted by weight and preserve capitalization`() {
        val results = engine.suggest(
            rawPrefix = "Sel",
            baseWords = sampleIdDict,
            userWords = emptyMap(),
            includeCorrections = true
        )
        assertTrue(results.isNotEmpty())
        assertEquals("Selamat", results.first().text)
        assertTrue(results.any { it.text == "Selalu" })
    }

    @Test
    fun `user dictionary words receive priority boost over base words`() {
        val results = engine.suggest(
            rawPrefix = "bel",
            baseWords = sampleIdDict,
            userWords = mapOf("belanja" to 5),
            includeCorrections = true
        )
        assertEquals("belanja", results.first().text)
        assertTrue(results.first().isUserWord)
    }

    @Test
    fun `spell correction repairs common Indonesian typo`() {
        val correction = engine.findAutoCorrection(
            rawWord = "tidk",
            baseWords = sampleIdDict,
            userWords = emptyMap()
        )
        assertEquals("tidak", correction)
    }

    @Test
    fun `known valid word is not altered by autocorrection`() {
        val correction = engine.findAutoCorrection(
            rawWord = "pagi",
            baseWords = sampleIdDict,
            userWords = emptyMap()
        )
        assertNull(correction)
    }

    @Test
    fun `password input types are strictly detected`() {
        assertTrue(
            KeyboardController.isPasswordInputType(
                InputType.TYPE_CLASS_TEXT,
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            )
        )
        assertTrue(
            KeyboardController.isPasswordInputType(
                InputType.TYPE_CLASS_TEXT,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        )
        assertTrue(
            KeyboardController.isPasswordInputType(
                InputType.TYPE_CLASS_NUMBER,
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
            )
        )
        assertFalse(
            KeyboardController.isPasswordInputType(
                InputType.TYPE_CLASS_TEXT,
                InputType.TYPE_TEXT_VARIATION_NORMAL
            )
        )
    }

    @Test
    fun `enter action resolves search send next done and go`() {
        assertEquals(EnterActionType.SEARCH, KeyboardController.resolveEnterAction(EditorInfo.IME_ACTION_SEARCH))
        assertEquals(EnterActionType.SEND, KeyboardController.resolveEnterAction(EditorInfo.IME_ACTION_SEND))
        assertEquals(EnterActionType.NEXT, KeyboardController.resolveEnterAction(EditorInfo.IME_ACTION_NEXT))
        assertEquals(EnterActionType.DONE, KeyboardController.resolveEnterAction(EditorInfo.IME_ACTION_DONE))
        assertEquals(EnterActionType.GO, KeyboardController.resolveEnterAction(EditorInfo.IME_ACTION_GO))
        assertEquals(
            EnterActionType.RETURN,
            KeyboardController.resolveEnterAction(EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_ENTER_ACTION)
        )
    }
}
