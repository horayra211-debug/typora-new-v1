package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.BanglaInputMode
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ShortcutEntity
import com.example.data.prefs.TyporaSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSettingSwitchRow
import com.example.ui.components.GlassTopBar
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.components.TyporaLogoMark
import com.example.ui.theme.GlassCoral
import com.example.ui.theme.GlassEmerald
import com.example.ui.theme.GlassIndigo
import com.example.ui.theme.GlassViolet
import kotlin.math.roundToInt

/** Screen 9: Language Settings + Custom Dictionary + Personal Shortcuts */
@Composable
fun LanguageSettingsScreen(
    settings: TyporaSettings,
    dictionaryWords: List<DictionaryWordEntity>,
    shortcuts: List<ShortcutEntity>,
    onUpdateSettings: ((TyporaSettings) -> TyporaSettings) -> Unit,
    onAddWord: (String, KeyboardLanguage) -> Unit,
    onDeleteWord: (Long) -> Unit,
    onAddShortcut: (String, String, KeyboardLanguage) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    onBack: () -> Unit
) {
    var newWord by remember { mutableStateOf("") }
    var newTrigger by remember { mutableStateOf("") }
    var newExpansion by remember { mutableStateOf("") }

    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(title = "Languages & Dictionary", subtitle = "English & বাংলা", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Default Typing Language", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KeyboardLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.activeLanguage == lang,
                                onClick = { onUpdateSettings { it.copy(activeLanguage = lang) } },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Bangla Layout Mode", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BanglaInputMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.banglaMode == mode,
                                onClick = { onUpdateSettings { it.copy(banglaMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tip: Tap the language key on Typora to cycle EN → অভ্র (Avro) → বাং (Probhat).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Avro Phonetic (অভ্র) Quick Guide
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("অভ্র ফোনেটিক (Avro) Quick Guide", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Type Banglish letters and press Space to auto-convert into Bangla Unicode:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "• ami → আমি    • kemon → কেমন    • bangla → বাংলা\n" +
                            "• dhonnobad → ধন্যবাদ    • avro → অভ্র    • bondhu → বন্ধু\n" +
                            "• proshno → প্রশ্ন    • bhalobasha → ভালোবাসা\n" +
                            "• T → ট  • D → ড  • N → ণ  • Sh → ষ  • ng → ং  • ^ → ঁ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Personal Shortcuts
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Personal Text Shortcuts", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Type a short trigger and press Space to expand it automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTrigger,
                            onValueChange = { newTrigger = it },
                            label = { Text("Trigger") },
                            singleLine = true,
                            modifier = Modifier.weight(0.4f).testTag("shortcut_trigger_input")
                        )
                        OutlinedTextField(
                            value = newExpansion,
                            onValueChange = { newExpansion = it },
                            label = { Text("Expansion") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f).testTag("shortcut_expansion_input")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (newTrigger.isNotBlank() && newExpansion.isNotBlank()) {
                                onAddShortcut(newTrigger, newExpansion, settings.activeLanguage)
                                newTrigger = ""
                                newExpansion = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("add_shortcut_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Add Shortcut") }

                    Spacer(Modifier.height(10.dp))
                    shortcuts.forEach { sc ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                sc.trigger,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("  →  ${sc.expansion}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteShortcut(sc.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete shortcut", modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }

                // Custom Dictionary
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Custom Local Dictionary", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newWord,
                            onValueChange = { newWord = it },
                            label = { Text("Add custom word") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("dictionary_word_input")
                        )
                        Button(
                            onClick = {
                                if (newWord.isNotBlank()) {
                                    onAddWord(newWord, settings.activeLanguage)
                                    newWord = ""
                                }
                            },
                            modifier = Modifier.height(52.dp).testTag("add_word_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Add") }
                    }
                    Spacer(Modifier.height(8.dp))
                    dictionaryWords.forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${w.word}  ", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(
                                w.language.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { onDeleteWord(w.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove word", modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(80.dp))
            }
        }
    }
}

/** Screen 10: Typing & Appearance Settings */
@Composable
fun TypingSettingsScreen(
    settings: TyporaSettings,
    onUpdateSettings: ((TyporaSettings) -> TyporaSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
    }

    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(title = "Typing Settings", subtitle = "Feel, prediction & sound", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Intelligence & Typing", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    GlassSettingSwitchRow(
                        title = "Auto-Correction",
                        subtitle = "Fix simple typos automatically on space",
                        icon = Icons.Rounded.AutoFixHigh,
                        checked = settings.autoCorrect,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoCorrect = v) } },
                        testTag = "switch_autocorrect"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Word Suggestions",
                        subtitle = "Show live candidate strip above keys",
                        icon = Icons.Rounded.Spellcheck,
                        checked = settings.suggestionsEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(suggestionsEnabled = v) } },
                        testTag = "switch_suggestions"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Next-Word Prediction",
                        subtitle = "Predict likely following words offline",
                        icon = Icons.Rounded.TextFields,
                        checked = settings.nextWordPrediction,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(nextWordPrediction = v) } },
                        testTag = "switch_next_word",
                        accentColor = GlassIndigo
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Auto-Capitalization",
                        subtitle = "Capitalize first letter after sentences",
                        icon = Icons.Rounded.TextFields,
                        checked = settings.autoCapitalization,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoCapitalization = v) } },
                        testTag = "switch_autocap"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Double-Space Period",
                        subtitle = "Tap space twice for . or Bangla ।",
                        icon = Icons.Rounded.SpaceBar,
                        checked = settings.doubleSpacePeriod,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(doubleSpacePeriod = v) } },
                        testTag = "switch_double_space"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Swipe Typing Trail",
                        subtitle = "Glide across keys with liquid glass trail",
                        icon = Icons.Rounded.Gesture,
                        checked = settings.swipeTypingEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(swipeTypingEnabled = v) } },
                        testTag = "switch_swipe",
                        accentColor = GlassViolet
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Dedicated Number Row",
                        subtitle = "Keep digits visible above top letters",
                        icon = Icons.Rounded.Numbers,
                        checked = settings.numberRowEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(numberRowEnabled = v) } },
                        testTag = "switch_number_row"
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Layout & Feedback", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Text("Keyboard Height (${(settings.keyHeightScale * 100).roundToInt()}%)", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.keyHeightScale,
                        onValueChange = { v -> onUpdateSettings { it.copy(keyHeightScale = v) } },
                        valueRange = 0.85f..1.25f
                    )
                    Text("Key Label Size (${(settings.keyFontScale * 100).roundToInt()}%)", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = settings.keyFontScale,
                        onValueChange = { v -> onUpdateSettings { it.copy(keyFontScale = v) } },
                        valueRange = 0.85f..1.20f
                    )
                    GlassSettingSwitchRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile tap on every keypress",
                        icon = Icons.Rounded.Vibration,
                        checked = settings.hapticEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticEnabled = v) } },
                        testTag = "switch_haptic"
                    )
                    if (settings.hapticEnabled) {
                        Text("Vibration Strength", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = settings.hapticStrength,
                            onValueChange = { v -> onUpdateSettings { it.copy(hapticStrength = v) } },
                            valueRange = 0.2f..1.0f
                        )
                    }
                    GlassSettingSwitchRow(
                        title = "Keypress Sound",
                        subtitle = "Play soft system click on tap",
                        icon = Icons.Rounded.GraphicEq,
                        checked = settings.keySoundEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(keySoundEnabled = v) } },
                        testTag = "switch_sound"
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("Voice Typing Permission", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(label = if (micGranted) "Granted" else "Optional", active = micGranted)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Uses Android's built-in SpeechRecognizer only when you tap the microphone key inside Typora.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!micGranted) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_mic_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Enable Microphone for Voice Typing") }
                    }
                }
                Spacer(Modifier.height(80.dp))
            }
        }
    }
}

/** Screen 11: Privacy Settings */
@Composable
fun PrivacySettingsScreen(
    settings: TyporaSettings,
    clipboardCount: Int,
    onUpdateSettings: ((TyporaSettings) -> TyporaSettings) -> Unit,
    onClearClipboard: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(title = "Privacy & Security", subtitle = "Zero tracking architecture", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = GlassEmerald, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Protected Locally", style = MaterialTheme.typography.titleLarge)
                            Text("No INTERNET permission requested", style = MaterialTheme.typography.labelMedium, color = GlassEmerald)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "• Typora does NOT include INTERNET permission in AndroidManifest.xml.\n• Keystrokes, suggestions, and themes remain 100% on your device.\n• Password and sensitive fields automatically pause clipboard recording and suggestions.\n• No analytics SDKs, ad trackers, or background telemetry services.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassSettingSwitchRow(
                        title = "Incognito Mode",
                        subtitle = "Pause clipboard capture across all apps",
                        icon = Icons.Rounded.VisibilityOff,
                        checked = settings.incognitoMode,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(incognitoMode = v) } },
                        testTag = "switch_incognito",
                        accentColor = GlassEmerald
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    GlassSettingSwitchRow(
                        title = "Clipboard History",
                        subtitle = "Keep copied snippets locally ($clipboardCount saved)",
                        icon = Icons.Rounded.ContentPaste,
                        checked = settings.clipboardEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(clipboardEnabled = v) } },
                        testTag = "switch_clipboard_enabled"
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onClearClipboard(true) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_clipboard_privacy_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GlassCoral),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clear All Local Clipboard Items")
                    }
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("Password Protection: Always ON", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Android password, PIN, and web password input fields automatically lock suggestions and clipboard capture.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(80.dp))
            }
        }
    }
}

/** Screen 12: About Screen */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(title = "About Typora", subtitle = "Liquid Glass Keyboard", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TyporaLogoMark(size = 82.dp)
                        Spacer(Modifier.height(14.dp))
                        Text("Typora", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Version 1.0.0 • Liquid Glass Edition",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = GlassEmerald)
                        Spacer(Modifier.width(10.dp))
                        Text("Architecture & Performance", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Built with Kotlin, Jetpack Compose, Material 3, Room Database, DataStore Preferences, and a custom hardware-accelerated Android InputMethodService with cached frosted glass blur for buttery smooth low-latency typing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Included Features", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "• 10 Premium Liquid Glass themes + JSON Import/Export\n• Real-time Theme Studio with Photo Picker wallpapers\n• English QWERTY + Bangla Probhat & Avro-style Phonetic\n• Swipe typing trail, spacebar trackpad, emoji grid\n• Offline auto-correction, shortcuts & local clipboard\n• Android SpeechRecognizer voice typing support",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Building a Release APK", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Run ./gradlew :app:assembleRelease with your release keystore environment variables (KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD), or use the included GitHub Actions workflow.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(60.dp))
            }
        }
    }
}
