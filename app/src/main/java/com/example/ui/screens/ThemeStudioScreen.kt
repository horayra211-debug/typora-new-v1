package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BackgroundType
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyShape
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import com.example.ime.SuggestionEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTopBar
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiveKeyboardHost
import kotlin.math.roundToInt

private val StudioColorPalette = listOf(
    0xFFFFFFFFL, 0xFFF2F6FFL, 0xFFD8E8FFL, 0xFF0A84FFL, 0xFF00D4FFL,
    0xFF5E5CE6L, 0xFFBF5AF2L, 0xFFFF66C4L, 0xFFFF6B6BL, 0xFFFF9F0AL,
    0xFF30D158L, 0xFF00F5D4L, 0xFF0E6487L, 0xFF3E224AL, 0xFF1F1638L,
    0xFF161D2BL, 0xFF04060AL, 0xFF14213DL
)

private val BuiltInWallpapers = listOf(
    "Liquid" to "drawable:img_liquid_glass_bg",
    "Ocean" to "drawable:img_ocean_glass_bg",
    "Sunset" to "drawable:img_sunset_glass_bg",
    "Purple" to "drawable:img_purple_glass_bg"
)

/** Screen 7: Complete real-time Theme Studio */
@Composable
fun ThemeStudioScreen(
    draft: ThemeEntity,
    settings: TyporaSettings,
    suggestionEngine: SuggestionEngine,
    customWords: List<DictionaryWordEntity>,
    shortcuts: List<ShortcutEntity>,
    clipboardItems: List<ClipboardEntity>,
    onEnsureDraft: () -> Unit,
    onUpdateDraft: ((ThemeEntity) -> ThemeEntity) -> Unit,
    onSaveAndApply: () -> Unit,
    onSaveAsNew: (String) -> Unit,
    onResetDraft: () -> Unit,
    onPickBackgroundUri: (android.net.Uri) -> Unit,
    onLanguageSwitch: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onEnsureDraft() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var previewText by remember { mutableStateOf("") }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var newThemeName by remember { mutableStateOf("${draft.name} Custom") }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickBackgroundUri(uri)
    }

    val tabs = listOf("Background", "Keys", "Glass", "Shape")

    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(
                title = "Theme Studio",
                subtitle = draft.name,
                onBack = onBack,
                trailing = {
                    Row {
                        IconButton(
                            onClick = onResetDraft,
                            modifier = Modifier.testTag("studio_reset_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset theme")
                        }
                        IconButton(
                            onClick = {
                                newThemeName = "${draft.name} Copy"
                                showSaveAsDialog = true
                            },
                            modifier = Modifier.testTag("studio_save_as_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Save as new theme")
                        }
                    }
                }
            )

            // Always-visible Live Interactive Keyboard Preview
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(6.dp)
            ) {
                LiveKeyboardHost(
                    theme = draft,
                    settings = settings,
                    suggestionEngine = suggestionEngine,
                    customWords = customWords,
                    shortcuts = shortcuts,
                    clipboardItems = clipboardItems,
                    textValue = previewText,
                    onTextChange = { previewText = it },
                    onLanguageSwitch = onLanguageSwitch,
                    previewOnly = true
                )
            }

            Spacer(Modifier.height(10.dp))

            // Tab Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tabs[idx]) },
                        modifier = Modifier.testTag("studio_tab_${tabs[idx].lowercase()}")
                    )
                }
            }

            // Customization Controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    when (selectedTab) {
                        0 -> BackgroundTabControls(
                            draft = draft,
                            onUpdate = onUpdateDraft,
                            onLaunchPhotoPicker = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        1 -> KeysTabControls(draft = draft, onUpdate = onUpdateDraft)
                        2 -> GlassEffectsTabControls(draft = draft, onUpdate = onUpdateDraft)
                        3 -> ShapeTabControls(draft = draft, onUpdate = onUpdateDraft)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Sticky Bottom Save & Apply Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        newThemeName = "${draft.name} Custom"
                        showSaveAsDialog = true
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("studio_duplicate_save"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Save As New")
                }
                Button(
                    onClick = onSaveAndApply,
                    modifier = Modifier.weight(1.3f).height(50.dp).testTag("studio_apply_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save & Apply")
                }
            }
        }
    }

    if (showSaveAsDialog) {
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            title = { Text("Save Custom Theme") },
            text = {
                OutlinedTextField(
                    value = newThemeName,
                    onValueChange = { newThemeName = it },
                    label = { Text("Theme name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("studio_new_theme_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsNew(newThemeName)
                        showSaveAsDialog = false
                    },
                    modifier = Modifier.testTag("studio_confirm_save_as")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BackgroundTabControls(
    draft: ThemeEntity,
    onUpdate: ((ThemeEntity) -> ThemeEntity) -> Unit,
    onLaunchPhotoPicker: () -> Unit
) {
    Text("Background Style", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(BackgroundType.entries) { type ->
            FilterChip(
                selected = draft.bgType == type,
                onClick = { onUpdate { it.copy(backgroundType = type.name) } },
                label = { Text(type.name.lowercase().replaceFirstChar { c -> c.uppercase() }) }
            )
        }
    }
    Spacer(Modifier.height(14.dp))

    when (draft.bgType) {
        BackgroundType.SOLID -> {
            ColorSwatchRow("Solid Color", draft.backgroundColorHex) { hex ->
                onUpdate { it.copy(backgroundColorHex = hex) }
            }
        }
        BackgroundType.GRADIENT -> {
            ColorSwatchRow("Gradient Start", draft.gradientStartHex) { hex ->
                onUpdate { it.copy(gradientStartHex = hex) }
            }
            Spacer(Modifier.height(12.dp))
            ColorSwatchRow("Gradient End", draft.gradientEndHex) { hex ->
                onUpdate { it.copy(gradientEndHex = hex) }
            }
            Spacer(Modifier.height(12.dp))
            LabeledSlider("Gradient Angle", draft.gradientAngleDeg, 0f..360f, "${draft.gradientAngleDeg.roundToInt()}°") { v ->
                onUpdate { it.copy(gradientAngleDeg = v) }
            }
        }
        BackgroundType.IMAGE -> {
            Text("Glass Wallpapers", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BuiltInWallpapers) { (label, key) ->
                    FilterChip(
                        selected = draft.backgroundImageKey == key,
                        onClick = { onUpdate { it.copy(backgroundImageKey = key) } },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onLaunchPhotoPicker,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_photo_picker_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pick Photo from Gallery")
            }
        }
        BackgroundType.TRANSPARENT -> {
            Text(
                "Transparent glass lets underlying app colors peek subtly beneath your keys.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(14.dp))
    LabeledSlider("Background Opacity", draft.backgroundOpacity, 0.1f..1f, "${(draft.backgroundOpacity * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(backgroundOpacity = v) }
    }
    LabeledSlider("Background Brightness", draft.backgroundBrightness, 0.5f..1.4f, "${(draft.backgroundBrightness * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(backgroundBrightness = v) }
    }
}

@Composable
private fun KeysTabControls(
    draft: ThemeEntity,
    onUpdate: ((ThemeEntity) -> ThemeEntity) -> Unit
) {
    ColorSwatchRow("Key Surface Color", draft.keyColorHex) { hex ->
        onUpdate { it.copy(keyColorHex = hex) }
    }
    Spacer(Modifier.height(12.dp))
    ColorSwatchRow("Special Keys (Shift / 123 / Del)", draft.specialKeyColorHex) { hex ->
        onUpdate { it.copy(specialKeyColorHex = hex) }
    }
    Spacer(Modifier.height(12.dp))
    ColorSwatchRow("Accent Key (Enter / Active Shift)", draft.accentKeyColorHex) { hex ->
        onUpdate { it.copy(accentKeyColorHex = hex) }
    }
    Spacer(Modifier.height(12.dp))
    ColorSwatchRow("Key Text Color", draft.keyTextColorHex) { hex ->
        onUpdate { it.copy(keyTextColorHex = hex, specialKeyTextColorHex = hex) }
    }
    Spacer(Modifier.height(12.dp))
    ColorSwatchRow("Key Border Color", draft.keyBorderColorHex) { hex ->
        onUpdate { it.copy(keyBorderColorHex = hex) }
    }
    Spacer(Modifier.height(14.dp))
    LabeledSlider("Key Transparency", draft.keyTransparency, 0f..0.88f, "${(draft.keyTransparency * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(keyTransparency = v) }
    }
    LabeledSlider("Key Shadow Intensity", draft.keyShadowIntensity, 0f..1f, "${(draft.keyShadowIntensity * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(keyShadowIntensity = v) }
    }
}

@Composable
private fun GlassEffectsTabControls(
    draft: ThemeEntity,
    onUpdate: ((ThemeEntity) -> ThemeEntity) -> Unit
) {
    LabeledSlider("Blur Intensity (Cached)", draft.blurIntensity, 0f..1f, "${(draft.blurIntensity * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(blurIntensity = v) }
    }
    LabeledSlider("Frosted Glass Veil", draft.frostedIntensity, 0f..1f, "${(draft.frostedIntensity * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(frostedIntensity = v) }
    }
    LabeledSlider("Refractive Border Glow", draft.borderGlow, 0f..1f, "${(draft.borderGlow * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(borderGlow = v) }
    }
    LabeledSlider("Key Glass Transparency", draft.keyTransparency, 0f..0.88f, "${(draft.keyTransparency * 100).roundToInt()}%") { v ->
        onUpdate { it.copy(keyTransparency = v) }
    }
}

@Composable
private fun ShapeTabControls(
    draft: ThemeEntity,
    onUpdate: ((ThemeEntity) -> ThemeEntity) -> Unit
) {
    Text("Key Shape", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(KeyShape.entries) { shape ->
            FilterChip(
                selected = draft.shape == shape,
                onClick = { onUpdate { it.copy(keyShape = shape.name) } },
                label = { Text(shape.name.replace("_", " ").lowercase().replaceFirstChar { c -> c.uppercase() }) }
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    LabeledSlider("Key Corner Radius", draft.keyCornerRadiusDp, 4f..22f, "${draft.keyCornerRadiusDp.roundToInt()} dp") { v ->
        onUpdate { it.copy(keyCornerRadiusDp = v) }
    }
    LabeledSlider("Key Spacing", draft.keySpacingDp, 2.5f..9.5f, "${"%.1f".format(draft.keySpacingDp)} dp") { v ->
        onUpdate { it.copy(keySpacingDp = v) }
    }
    LabeledSlider("Keyboard Height", draft.keyboardHeightDp, 220f..320f, "${draft.keyboardHeightDp.roundToInt()} dp") { v ->
        onUpdate { it.copy(keyboardHeightDp = v) }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(StudioColorPalette) { hex ->
            val selected = (hex and 0xFFFFFFL) == (selectedHex and 0xFFFFFFL)
            val color = Color((0xFF000000L or hex).toInt())
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(0xFF000000L or hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    val isLight = (color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f) > 0.65f
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = if (isLight) Color(0xFF14213D) else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
