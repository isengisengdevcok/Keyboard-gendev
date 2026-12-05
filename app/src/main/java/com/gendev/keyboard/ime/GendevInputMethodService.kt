package com.gendev.keyboard.ime

import android.Manifest
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.gendev.keyboard.data.repository.ClipboardRepository
import com.gendev.keyboard.data.repository.SettingsRepository
import com.gendev.keyboard.ui.keyboard.GendevKeyboardView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GendevInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    private lateinit var controller: KeyboardController
    private var clipboardManager: ClipboardManager? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isClipListenerRegistered = false
    private var lastCapturedClipText: String? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        readSafePrimaryClip()
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        val settingsRepo = SettingsRepository.getInstance(this)
        val clipboardRepo = ClipboardRepository.getInstance(this)

        val bridge = ImeInputTargetBridge(
            service = this,
            onOpenSettings = { openSettingsActivity() }
        )

        controller = KeyboardController(
            context = this,
            bridge = bridge,
            settingsRepository = settingsRepo,
            dictionaryRepository = null,
            clipboardRepository = clipboardRepo,
            scope = serviceScope,
            onStartVoiceInput = { startVoiceRecognition() },
            onStopVoiceInput = { stopVoiceRecognition() }
        )
        // Start in idle/hidden mode so zero background flows run while keyboard is closed
        controller.setWindowVisible(false)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        // Attach Lifecycle / ViewModelStore / SavedState owners to the IME window decorView
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setViewTreeLifecycleOwner(this@GendevInputMethodService)
            setViewTreeViewModelStoreOwner(this@GendevInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@GendevInputMethodService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

            setContent {
                val uiState by controller.uiState.collectAsStateWithLifecycle()
                val settings by controller.settings.collectAsStateWithLifecycle()
                val clipboardItems by controller.clipboardEntries.collectAsStateWithLifecycle()
                val recentEmojis by controller.recentEmojis.collectAsStateWithLifecycle()

                GendevKeyboardView(
                    uiState = uiState,
                    settings = settings,
                    clipboardEntries = clipboardItems,
                    recentEmojis = recentEmojis,
                    isPreviewMode = false,
                    controller = controller
                )
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        onKeyboardBecameVisible()
        controller.onStartInput(info)
        readSafePrimaryClip()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        onKeyboardBecameVisible()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        onKeyboardBecameHidden()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        onKeyboardBecameHidden()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd
        )
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            controller.onUpdateSelection(hasSelection = newSelStart != newSelEnd)
        }
    }

    override fun onDestroy() {
        unregisterClipListener()
        stopVoiceRecognition()
        speechRecognizer?.destroy()
        speechRecognizer = null
        controller.setWindowVisible(false)
        moveLifecycleState(Lifecycle.State.DESTROYED)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun onKeyboardBecameVisible() {
        controller.setWindowVisible(true)
        moveLifecycleState(Lifecycle.State.RESUMED)
        registerClipListener()
        refreshVoiceAvailability()
    }

    private fun onKeyboardBecameHidden() {
        unregisterClipListener()
        stopVoiceRecognition()
        speechRecognizer?.destroy()
        speechRecognizer = null
        controller.setWindowVisible(false)
        moveLifecycleState(Lifecycle.State.CREATED)
    }

    private fun registerClipListener() {
        if (!isClipListenerRegistered) {
            clipboardManager?.addPrimaryClipChangedListener(clipListener)
            isClipListenerRegistered = true
        }
    }

    private fun unregisterClipListener() {
        if (isClipListenerRegistered) {
            runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
            isClipListenerRegistered = false
        }
    }

    private fun moveLifecycleState(target: Lifecycle.State) {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED &&
            lifecycleRegistry.currentState != target
        ) {
            lifecycleRegistry.currentState = target
        }
    }

    private fun readSafePrimaryClip() {
        val cm = clipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return

        // Respect Android 13+ sensitive content flag (passwords, OTPs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = clip.description.extras?.getBoolean(
                ClipDescription.EXTRA_IS_SENSITIVE, false
            ) ?: false
            if (isSensitive) return
        }

        // Do not capture clips while focused on a password field
        if (controller.uiState.value.isPasswordMode) return

        val text = clip.getItemAt(0).coerceToText(this)?.toString()
        if (!text.isNullOrBlank() && text != lastCapturedClipText) {
            lastCapturedClipText = text
            controller.onSystemClipboardChanged(text)
        }
    }

    private fun refreshVoiceAvailability(
        enabledInSettings: Boolean = controller.settings.value.voiceTypingEnabled
    ) {
        val hasPerm = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val recognizerAvailable = SpeechRecognizer.isRecognitionAvailable(this)
        controller.setVoiceAvailability(hasPerm && recognizerAvailable && enabledInSettings)
    }

    private fun startVoiceRecognition() {
        val hasPerm = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm || !SpeechRecognizer.isRecognitionAvailable(this)) {
            controller.setVoiceListening(false)
            return
        }

        serviceScope.launch {
            runCatching {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this@GendevInputMethodService).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            controller.setVoiceListening(true)
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            controller.setVoiceListening(false)
                        }
                        override fun onError(error: Int) {
                            controller.setVoiceListening(false)
                        }
                        override fun onResults(results: Bundle?) {
                            controller.setVoiceListening(false)
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val best = matches?.firstOrNull()
                            if (!best.isNullOrBlank()) {
                                controller.commitVoiceResult(best)
                            }
                        }
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                    val langTag = if (controller.uiState.value.activeLanguage.code == "id") {
                        "id-ID"
                    } else {
                        "en-US"
                    }
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    }
                    startListening(intent)
                }
            }.onFailure {
                controller.setVoiceListening(false)
            }
        }
    }

    private fun stopVoiceRecognition() {
        runCatching { speechRecognizer?.stopListening() }
        controller.setVoiceListening(false)
    }

    private fun openSettingsActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }
}
