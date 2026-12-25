package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import com.example.ime.SuggestionEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTopBar
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiveKeyboardHost

/** Screen 6: Full Interactive Keyboard Preview & Live Typing Playground */
@Composable
fun KeyboardPreviewScreen(
    theme: ThemeEntity,
    settings: TyporaSettings,
    suggestionEngine: SuggestionEngine,
    customWords: List<DictionaryWordEntity>,
    shortcuts: List<ShortcutEntity>,
    clipboardItems: List<ClipboardEntity>,
    onLanguageSwitch: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onAddClipboardSample: (String) -> Unit,
    onClipboardPin: (ClipboardEntity) -> Unit,
    onClipboardDelete: (ClipboardEntity) -> Unit,
    onClipboardClear: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    var typedText by remember { mutableStateOf("Typora feels like Liquid Glass ") }

    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(
                title = "Keyboard Preview",
                subtitle = "Interactive live engine • ${theme.name}",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = onOpenThemeStudio,
                        modifier = Modifier.testTag("preview_open_studio_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Customize theme")
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Live Output Buffer",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            AssistChip(
                                onClick = {
                                    if (typedText.isNotBlank()) {
                                        onAddClipboardSample(typedText.trim())
                                        onNotify("Saved snippet to Clipboard History")
                                    }
                                },
                                label = { Text("Save to Clip") }
                            )
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = { typedText = "" },
                                modifier = Modifier.testTag("preview_clear_text")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear buffer")
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (typedText.isEmpty()) "Tap keys below to test English, বাংলা, emojis, swipe, or shortcuts like \"omw\"…" else "$typedText|",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (typedText.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = onLanguageSwitch,
                        leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                when {
                                    settings.activeLanguage == KeyboardLanguage.BANGLA &&
                                        settings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC -> "অভ্র (Avro)"
                                    settings.activeLanguage == KeyboardLanguage.BANGLA -> "বাংলা (Probhat)"
                                    else -> "English Active"
                                }
                            )
                        },
                        modifier = Modifier.testTag("preview_lang_chip")
                    )
                    AssistChip(
                        onClick = { typedText = "omw" },
                        label = { Text("Try shortcut \"omw\"") }
                    )
                }
            }

            // Docked Real Liquid Glass Keyboard View
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(6.dp)
            ) {
                LiveKeyboardHost(
                    theme = theme,
                    settings = settings,
                    suggestionEngine = suggestionEngine,
                    customWords = customWords,
                    shortcuts = shortcuts,
                    clipboardItems = clipboardItems,
                    textValue = typedText,
                    onTextChange = { typedText = it },
                    onLanguageSwitch = onLanguageSwitch,
                    onOpenThemeStudio = onOpenThemeStudio,
                    onVoiceHint = { onNotify("Voice typing activates in system keyboard mode with microphone permission") },
                    onClipboardPin = onClipboardPin,
                    onClipboardDelete = onClipboardDelete,
                    onClipboardClear = onClipboardClear,
                    previewOnly = true
                )
            }
        }
    }
}
