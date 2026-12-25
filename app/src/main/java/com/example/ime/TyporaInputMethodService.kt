package com.example.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.TyporaApplication
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Real Android InputMethodService powering Typora across all apps (messaging, browsers, search, notes).
 * Strictly privacy-first: detects password/sensitive fields and pauses clipboard capture, suggestions,
 * and learning immediately.
 */
class TyporaInputMethodService : InputMethodService(), KeyboardActionListener {

    private var keyboardView: LiquidGlassKeyboardView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var suggestionEngine: SuggestionEngine
    private var settings: TyporaSettings = TyporaSettings()
    private var activeTheme: ThemeEntity? = null
    private var customWords: List<DictionaryWordEntity> = emptyList()
    private var shortcuts: List<ShortcutEntity> = emptyList()
    private var clipboardItems: List<ClipboardEntity> = emptyList()

    private var isShifted: Boolean = false
    private var isCapsLock: Boolean = false
    private var isPasswordField: Boolean = false
    private var currentImeAction: Int = EditorInfo.IME_ACTION_NONE
    private var currentEnterLabel: String = "↵"
    private var lastSpaceMs: Long = 0L
    private var isVoiceListening: Boolean = false

    private var speechRecognizer: SpeechRecognizer? = null
    private var clipboardManager: ClipboardManager? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!settings.clipboardEnabled || settings.incognitoMode || isPasswordField) return@OnPrimaryClipChangedListener
        val clip = clipboardManager?.primaryClip ?: return@OnPrimaryClipChangedListener
        if (clip.itemCount <= 0) return@OnPrimaryClipChangedListener
        val text = clip.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
            val app = application as TyporaApplication
            serviceScope.launch(Dispatchers.IO) {
                app.container.repository.addClipboardItem(text)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val container = (application as TyporaApplication).container
        suggestionEngine = container.suggestionEngine

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipListener)

        serviceScope.launch {
            container.repository.settingsFlow.collectLatest { s ->
                settings = s
                keyboardView?.applySettings(s)
                refreshSuggestions()
            }
        }
        serviceScope.launch {
            container.repository.activeThemeFlow.collectLatest { t ->
                activeTheme = t
                keyboardView?.applyTheme(t)
            }
        }
        serviceScope.launch {
            container.repository.dictionaryFlow.collectLatest { words ->
                customWords = words
                refreshSuggestions()
            }
        }
        serviceScope.launch {
            container.repository.shortcutsFlow.collectLatest { list ->
                shortcuts = list
                refreshSuggestions()
            }
        }
        serviceScope.launch {
            container.repository.clipboardFlow.collectLatest { clips ->
                clipboardItems = clips
                pushViewState()
            }
        }
    }

    override fun onCreateInputView(): View {
        val view = LiquidGlassKeyboardView(this).apply {
            listener = this@TyporaInputMethodService
            activeTheme?.let { applyTheme(it) }
            applySettings(settings)
        }
        keyboardView = view
        pushViewState()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        isPasswordField = detectPasswordField(info)
        currentImeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        currentEnterLabel = when (currentImeAction) {
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            else -> "↵"
        }
        keyboardView?.resetToKeys()
        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopVoiceListening()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipListener)
        stopVoiceListening()
        speechRecognizer?.destroy()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun detectPasswordField(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (cls) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun getCurrentWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        return before.takeLastWhile { !it.isWhitespace() && it != '.' && it != ',' && it != '!' && it != '?' && it != '।' }
    }

    private fun getPreviousWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val trimmed = before.trimEnd()
        val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (parts.isNotEmpty()) parts.last() else ""
    }

    private fun updateAutoCapitalization() {
        if (!settings.autoCapitalization || isCapsLock || settings.activeLanguage != KeyboardLanguage.ENGLISH || isPasswordField) {
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        isShifted = before.isEmpty() || before.endsWith(". ") || before.endsWith("! ") ||
            before.endsWith("? ") || before.endsWith("\n")
    }

    private fun refreshSuggestions() {
        if (isPasswordField || !settings.suggestionsEnabled) {
            pushViewState(emptyList())
            return
        }
        val curr = getCurrentWord()
        val prev = getPreviousWord()
        val list = suggestionEngine.suggest(
            currentWord = curr,
            previousWord = prev,
            language = settings.activeLanguage,
            banglaMode = settings.banglaMode,
            customWords = customWords,
            shortcuts = shortcuts,
            enableNextWord = settings.nextWordPrediction,
            enableAutoCorrect = settings.autoCorrect
        )
        pushViewState(list)
    }

    private fun pushViewState(sug: List<String>? = null) {
        val view = keyboardView ?: return
        view.setState(
            language = settings.activeLanguage,
            isShifted = isShifted,
            isCapsLock = isCapsLock,
            enterLabel = currentEnterLabel,
            isPasswordField = isPasswordField,
            suggestions = sug ?: emptyList(),
            clipboardItems = if (settings.clipboardEnabled && !settings.incognitoMode && !isPasswordField) clipboardItems else emptyList(),
            isVoiceListening = isVoiceListening
        )
    }

    override fun onCommitText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        if (isShifted && !isCapsLock && text.length == 1 && text[0].isLetter()) {
            isShifted = false
        }
        lastSpaceMs = 0L
        refreshSuggestions()
    }

    override fun onCommitSuggestion(suggestion: String) {
        val ic = currentInputConnection ?: return
        val curr = getCurrentWord()
        if (curr.isNotEmpty()) {
            ic.deleteSurroundingText(curr.length, 0)
        }
        ic.commitText("$suggestion ", 1)
        if (isShifted && !isCapsLock) isShifted = false
        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        lastSpaceMs = 0L
        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        // Expand shortcut or convert Avro phonetic Banglish before Enter
        val curr = getCurrentWord()
        if (!isPasswordField && curr.isNotEmpty()) {
            val exp = suggestionEngine.findShortcutExpansion(curr, shortcuts)
            if (exp != null) {
                ic.deleteSurroundingText(curr.length, 0)
                ic.commitText(exp, 1)
            } else if (settings.activeLanguage == KeyboardLanguage.BANGLA &&
                settings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC &&
                curr.any { it in 'a'..'z' || it in 'A'..'Z' }
            ) {
                val bangla = suggestionEngine.avroConvert(curr)
                ic.deleteSurroundingText(curr.length, 0)
                ic.commitText(bangla, 1)
            }
        }

        if (currentImeAction != EditorInfo.IME_ACTION_NONE &&
            currentImeAction != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            val handled = ic.performEditorAction(currentImeAction)
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } else {
            ic.commitText("\n", 1)
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onSpace() {
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        val curr = getCurrentWord()

        // Double-space period
        if (settings.doubleSpacePeriod && curr.isEmpty() && (now - lastSpaceMs) in 80L..380L && !isPasswordField) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.endsWith(" ") && !before.endsWith(". ") && !before.endsWith("। ")) {
                ic.deleteSurroundingText(1, 0)
                val punctuation = if (settings.activeLanguage == KeyboardLanguage.BANGLA) "। " else ". "
                ic.commitText(punctuation, 1)
                lastSpaceMs = 0L
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
        }

        // Shortcut expansion
        if (!isPasswordField && curr.isNotEmpty()) {
            val exp = suggestionEngine.findShortcutExpansion(curr, shortcuts)
            if (exp != null) {
                ic.deleteSurroundingText(curr.length, 0)
                ic.commitText("$exp ", 1)
                lastSpaceMs = now
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
            // Avro Phonetic (অভ্র) automatic Banglish → Bangla conversion on Space
            if (settings.activeLanguage == KeyboardLanguage.BANGLA &&
                settings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC &&
                curr.any { it in 'a'..'z' || it in 'A'..'Z' }
            ) {
                val bangla = suggestionEngine.avroConvert(curr)
                ic.deleteSurroundingText(curr.length, 0)
                ic.commitText("$bangla ", 1)
                lastSpaceMs = now
                refreshSuggestions()
                return
            }
            // Auto-correction on space
            if (settings.autoCorrect && settings.activeLanguage == KeyboardLanguage.ENGLISH) {
                val fixed = suggestionEngine.bestAutoCorrection(curr, settings.activeLanguage, customWords)
                if (fixed != null && fixed != curr) {
                    ic.deleteSurroundingText(curr.length, 0)
                    ic.commitText("$fixed ", 1)
                    lastSpaceMs = now
                    updateAutoCapitalization()
                    refreshSuggestions()
                    return
                }
            }
        }

        ic.commitText(" ", 1)
        lastSpaceMs = now
        updateAutoCapitalization()
        refreshSuggestions()
    }

    override fun onShiftToggle(isDoubleTap: Boolean) {
        if (isDoubleTap) {
            isCapsLock = !isCapsLock
            isShifted = isCapsLock
        } else {
            if (isCapsLock) {
                isCapsLock = false
                isShifted = false
            } else {
                isShifted = !isShifted
            }
        }
        pushViewState()
    }

    override fun onLanguageSwitch() {
        val nextLang: KeyboardLanguage
        val nextBanglaMode: com.example.data.model.BanglaInputMode
        when {
            settings.activeLanguage == KeyboardLanguage.ENGLISH -> {
                nextLang = KeyboardLanguage.BANGLA
                nextBanglaMode = com.example.data.model.BanglaInputMode.PHONETIC // অভ্র
            }
            settings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC -> {
                nextLang = KeyboardLanguage.BANGLA
                nextBanglaMode = com.example.data.model.BanglaInputMode.PROBHAT // বাং
            }
            else -> {
                nextLang = KeyboardLanguage.ENGLISH
                nextBanglaMode = settings.banglaMode
            }
        }
        val app = application as TyporaApplication
        serviceScope.launch(Dispatchers.IO) {
            app.container.repository.updateSettings {
                it.copy(activeLanguage = nextLang, banglaMode = nextBanglaMode)
            }
        }
    }

    override fun onCursorMove(deltaChars: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (deltaChars > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(deltaChars)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    override fun onSwipeDecoded(visitedKeys: List<Char>) {
        if (isPasswordField) return
        val decoded = suggestionEngine.decodeSwipe(visitedKeys, settings.activeLanguage, customWords) ?: return
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val prefixSpace = if (before.isNotEmpty() && !before.endsWith(" ") && !before.endsWith("\n")) " " else ""
        val finalWord = if (isShifted || isCapsLock) decoded.replaceFirstChar { it.uppercase() } else decoded
        ic.commitText("$prefixSpace$finalWord", 1)
        if (isShifted && !isCapsLock) isShifted = false
        refreshSuggestions()
    }

    override fun onVoiceInputRequested() {
        if (isVoiceListening) {
            stopVoiceListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            Toast.makeText(this, "Grant Microphone access in Typora to use Voice Typing", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("navigate_to", "typing_settings")
            }
            startActivity(intent)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available on this device", Toast.LENGTH_SHORT).show()
            return
        }
        startVoiceListening()
    }

    private fun startVoiceListening() {
        runCatching {
            val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
                speechRecognizer = it
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isVoiceListening = true
                    pushViewState()
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isVoiceListening = false
                    pushViewState()
                }
                override fun onError(error: Int) {
                    isVoiceListening = false
                    pushViewState()
                }
                override fun onResults(results: Bundle?) {
                    isVoiceListening = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        currentInputConnection?.commitText("$spoken ", 1)
                    }
                    pushViewState()
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    if (settings.activeLanguage == KeyboardLanguage.BANGLA) "bn-BD" else "en-US"
                )
            }
            recognizer.startListening(intent)
            isVoiceListening = true
            pushViewState()
        }.onFailure {
            isVoiceListening = false
            Toast.makeText(this, "Voice typing could not start", Toast.LENGTH_SHORT).show()
            pushViewState()
        }
    }

    private fun stopVoiceListening() {
        if (!isVoiceListening) return
        runCatching { speechRecognizer?.stopListening() }
        isVoiceListening = false
        pushViewState()
    }

    override fun onOpenSettingsRequested() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra("navigate_to", "typing_settings")
        })
    }

    override fun onOpenThemeStudioRequested() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra("navigate_to", "theme_studio")
        })
    }

    override fun onCollapseRequested() {
        requestHideSelf(0)
    }

    override fun onClipboardItemSelected(item: ClipboardEntity) {
        currentInputConnection?.commitText(item.content, 1)
    }

    override fun onClipboardPinToggle(item: ClipboardEntity) {
        val app = application as TyporaApplication
        serviceScope.launch(Dispatchers.IO) {
            app.container.repository.togglePinClipboard(item.id, !item.isPinned)
        }
    }

    override fun onClipboardDelete(item: ClipboardEntity) {
        val app = application as TyporaApplication
        serviceScope.launch(Dispatchers.IO) {
            app.container.repository.deleteClipboard(item.id)
        }
    }

    override fun onClipboardClearAll() {
        val app = application as TyporaApplication
        serviceScope.launch(Dispatchers.IO) {
            app.container.repository.clearClipboardHistory(includePinned = false)
        }
    }
}
