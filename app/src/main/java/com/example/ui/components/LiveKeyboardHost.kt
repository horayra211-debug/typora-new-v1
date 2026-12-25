package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import com.example.ime.KeyboardActionListener
import com.example.ime.LiquidGlassKeyboardView
import com.example.ime.SuggestionEngine

/**
 * Embeds the EXACT real LiquidGlassKeyboardView inside Compose screens (Home Preview, Playground,
 * and Theme Studio) so previews match the actual Android InputMethodService pixel-for-pixel.
 */
@Composable
fun LiveKeyboardHost(
    theme: ThemeEntity,
    settings: TyporaSettings,
    suggestionEngine: SuggestionEngine,
    customWords: List<DictionaryWordEntity>,
    shortcuts: List<ShortcutEntity>,
    clipboardItems: List<ClipboardEntity>,
    textValue: String,
    onTextChange: (String) -> Unit,
    onLanguageSwitch: () -> Unit,
    onOpenThemeStudio: () -> Unit = {},
    onVoiceHint: () -> Unit = {},
    onClipboardPin: (ClipboardEntity) -> Unit = {},
    onClipboardDelete: (ClipboardEntity) -> Unit = {},
    onClipboardClear: () -> Unit = {},
    previewOnly: Boolean = true,
    modifier: Modifier = Modifier
) {
    val latestText by rememberUpdatedState(textValue)
    val latestOnText by rememberUpdatedState(onTextChange)
    val latestSettings by rememberUpdatedState(settings)
    val latestWords by rememberUpdatedState(customWords)
    val latestShortcuts by rememberUpdatedState(shortcuts)
    val latestOnLang by rememberUpdatedState(onLanguageSwitch)
    val latestOnStudio by rememberUpdatedState(onOpenThemeStudio)
    val latestOnVoice by rememberUpdatedState(onVoiceHint)
    val latestOnPin by rememberUpdatedState(onClipboardPin)
    val latestOnDel by rememberUpdatedState(onClipboardDelete)
    val latestOnClear by rememberUpdatedState(onClipboardClear)

    var isShifted by remember { mutableStateOf(false) }
    var isCapsLock by remember { mutableStateOf(false) }
    var lastSpaceMs by remember { mutableStateOf(0L) }

    val currentWord = remember(textValue) {
        textValue.takeLastWhile { !it.isWhitespace() && it !in listOf('.', ',', '!', '?', '।') }
    }
    val previousWord = remember(textValue) {
        textValue.trimEnd().split(Regex("\\s+")).filter { it.isNotBlank() }.lastOrNull().orEmpty()
    }
    val suggestions = remember(currentWord, previousWord, settings, customWords, shortcuts) {
        if (!settings.suggestionsEnabled) emptyList()
        else suggestionEngine.suggest(
            currentWord = currentWord,
            previousWord = previousWord,
            language = settings.activeLanguage,
            banglaMode = settings.banglaMode,
            customWords = customWords,
            shortcuts = shortcuts,
            enableNextWord = settings.nextWordPrediction,
            enableAutoCorrect = settings.autoCorrect
        )
    }

    var viewRef by remember { mutableStateOf<LiquidGlassKeyboardView?>(null) }

    DisposableEffect(Unit) {
        onDispose { viewRef = null }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        factory = { ctx ->
            LiquidGlassKeyboardView(ctx).apply {
                this.previewOnly = previewOnly
                applyTheme(theme)
                applySettings(settings)
                setState(
                    language = settings.activeLanguage,
                    isShifted = isShifted,
                    isCapsLock = isCapsLock,
                    suggestions = suggestions,
                    clipboardItems = clipboardItems
                )
                listener = object : KeyboardActionListener {
                    override fun onCommitText(text: String) {
                        latestOnText(latestText + text)
                        if (isShifted && !isCapsLock && text.length == 1 && text[0].isLetter()) {
                            isShifted = false
                        }
                    }

                    override fun onCommitSuggestion(suggestion: String) {
                        val curr = latestText.takeLastWhile { !it.isWhitespace() && it !in listOf('.', ',', '!', '?', '।') }
                        val base = if (curr.isNotEmpty()) latestText.dropLast(curr.length) else latestText
                        latestOnText("$base$suggestion ")
                        if (isShifted && !isCapsLock) isShifted = false
                    }

                    override fun onBackspace() {
                        if (latestText.isNotEmpty()) latestOnText(latestText.dropLast(1))
                    }

                    override fun onEnter() {
                        val curr = latestText.takeLastWhile { !it.isWhitespace() && it !in listOf('.', ',', '!', '?', '।') }
                        val base = if (latestSettings.activeLanguage == KeyboardLanguage.BANGLA &&
                            latestSettings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC &&
                            curr.any { it in 'a'..'z' || it in 'A'..'Z' }
                        ) {
                            latestText.dropLast(curr.length) + suggestionEngine.avroConvert(curr)
                        } else latestText
                        latestOnText(base + "\n")
                    }

                    override fun onSpace() {
                        val now = System.currentTimeMillis()
                        val curr = latestText.takeLastWhile { !it.isWhitespace() && it !in listOf('.', ',', '!', '?', '।') }
                        if (latestSettings.doubleSpacePeriod && curr.isEmpty() && (now - lastSpaceMs) in 80L..380L) {
                            if (latestText.endsWith(" ") && !latestText.endsWith(". ") && !latestText.endsWith("। ")) {
                                val punct = if (latestSettings.activeLanguage == KeyboardLanguage.BANGLA) "। " else ". "
                                latestOnText(latestText.dropLast(1) + punct)
                                lastSpaceMs = 0L
                                return
                            }
                        }
                        val exp = suggestionEngine.findShortcutExpansion(curr, latestShortcuts)
                        if (exp != null && curr.isNotEmpty()) {
                            latestOnText(latestText.dropLast(curr.length) + "$exp ")
                            lastSpaceMs = now
                            return
                        }
                        if (latestSettings.activeLanguage == KeyboardLanguage.BANGLA &&
                            latestSettings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC &&
                            curr.any { it in 'a'..'z' || it in 'A'..'Z' }
                        ) {
                            latestOnText(latestText.dropLast(curr.length) + "${suggestionEngine.avroConvert(curr)} ")
                            lastSpaceMs = now
                            return
                        }
                        latestOnText(latestText + " ")
                        lastSpaceMs = now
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
                    }

                    override fun onLanguageSwitch() {
                        latestOnLang()
                    }

                    override fun onCursorMove(deltaChars: Int) {
                        // Preview buffer appends; full cursor movement runs in InputMethodService
                    }

                    override fun onSwipeDecoded(visitedKeys: List<Char>) {
                        val word = suggestionEngine.decodeSwipe(
                            visitedKeys,
                            latestSettings.activeLanguage,
                            latestWords
                        ) ?: return
                        val prefix = if (latestText.isNotEmpty() && !latestText.endsWith(" ") && !latestText.endsWith("\n")) " " else ""
                        latestOnText("$latestText$prefix$word")
                    }

                    override fun onVoiceInputRequested() = latestOnVoice()
                    override fun onOpenSettingsRequested() {}
                    override fun onOpenThemeStudioRequested() = latestOnStudio()
                    override fun onCollapseRequested() {}
                    override fun onClipboardItemSelected(item: ClipboardEntity) {
                        latestOnText(latestText + item.content)
                    }
                    override fun onClipboardPinToggle(item: ClipboardEntity) = latestOnPin(item)
                    override fun onClipboardDelete(item: ClipboardEntity) = latestOnDel(item)
                    override fun onClipboardClearAll() = latestOnClear()
                }
                viewRef = this
            }
        },
        update = { view ->
            view.previewOnly = previewOnly
            view.applyTheme(theme)
            view.applySettings(settings)
            view.setState(
                language = settings.activeLanguage,
                isShifted = isShifted,
                isCapsLock = isCapsLock,
                suggestions = suggestions,
                clipboardItems = clipboardItems
            )
        }
    )
}
