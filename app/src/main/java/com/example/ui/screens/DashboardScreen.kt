package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import com.example.ime.SuggestionEngine
import com.example.ui.ImeStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiveKeyboardHost
import com.example.ui.components.MiniKeyboardSwatch
import com.example.ui.components.StatusPill
import com.example.ui.components.TyporaLogoMark
import com.example.ui.theme.GlassBlue
import com.example.ui.theme.GlassEmerald
import com.example.ui.theme.GlassIndigo
import com.example.ui.theme.GlassViolet

/** Screen 5: Typora Home Dashboard */
@Composable
fun HomeDashboardScreen(
    imeStatus: ImeStatus,
    activeTheme: ThemeEntity,
    allThemes: List<ThemeEntity>,
    settings: TyporaSettings,
    suggestionEngine: SuggestionEngine,
    customWords: List<DictionaryWordEntity>,
    shortcuts: List<ShortcutEntity>,
    clipboardItems: List<ClipboardEntity>,
    onRefreshIme: () -> Unit,
    onOpenEnableFlow: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenThemeStudio: (ThemeEntity) -> Unit,
    onOpenThemesCollection: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenTypingSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshIme()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var previewText by remember { mutableStateOf("") }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp)
        ) {
            // Top Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TyporaLogoMark(size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Typora",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = activeTheme.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("dashboard_about_button")
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = "About Typora",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Live Keyboard Status Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Keyboard Status",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(
                                label = when {
                                    imeStatus.isSelected -> "Active"
                                    imeStatus.isEnabled -> "Enabled"
                                    else -> "Setup needed"
                                },
                                active = imeStatus.isSelected || imeStatus.isEnabled,
                                activeColor = if (imeStatus.isSelected) GlassEmerald else GlassBlue
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                imeStatus.isSelected -> "Typora is ready in every app on your device."
                                imeStatus.isEnabled -> "Enabled! Switch to Typora as your active keyboard."
                                else -> "Enable Typora in Android Settings to start typing everywhere."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!imeStatus.isSelected) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenEnableFlow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_setup_cta"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (imeStatus.isEnabled) "Switch to Typora" else "Enable Typora Keyboard")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Active Live Liquid Glass Keyboard Preview Card
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Preview", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Open Playground →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenPreview)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("dashboard_open_playground")
                    )
                }
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    if (previewText.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { previewText = "" }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    LiveKeyboardHost(
                        theme = activeTheme,
                        settings = settings,
                        suggestionEngine = suggestionEngine,
                        customWords = customWords,
                        shortcuts = shortcuts,
                        clipboardItems = clipboardItems,
                        textValue = previewText,
                        onTextChange = { previewText = it },
                        onLanguageSwitch = onToggleLanguage,
                        onOpenThemeStudio = { onOpenThemeStudio(activeTheme) },
                        previewOnly = true
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Quick Actions Grid
            Text(
                "Customize & Configure",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    title = "Theme Studio",
                    subtitle = "Glass, blur & keys",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = GlassBlue,
                    onClick = { onOpenThemeStudio(activeTheme) },
                    testTag = "tile_theme_studio",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    title = "Languages",
                    subtitle = when {
                        settings.activeLanguage == KeyboardLanguage.BANGLA &&
                            settings.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC -> "অভ্র Active"
                        settings.activeLanguage == KeyboardLanguage.BANGLA -> "বাংলা Active"
                        else -> "EN / অভ্র / বাং"
                    },
                    icon = Icons.Rounded.Language,
                    tint = GlassIndigo,
                    onClick = onOpenLanguages,
                    testTag = "tile_languages",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    title = "Typing Settings",
                    subtitle = "Swipe, haptic & size",
                    icon = Icons.Rounded.Tune,
                    tint = GlassViolet,
                    onClick = onOpenTypingSettings,
                    testTag = "tile_typing_settings",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    title = "Privacy Shield",
                    subtitle = if (settings.incognitoMode) "Incognito ON" else "Local only",
                    icon = Icons.Rounded.Lock,
                    tint = GlassEmerald,
                    onClick = onOpenPrivacy,
                    testTag = "tile_privacy",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(22.dp))

            // Premium Themes Carousel
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Premium Themes", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "See all (${allThemes.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenThemesCollection)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("dashboard_see_all_themes")
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allThemes, key = { it.id }) { theme ->
                    val isSelected = theme.id == activeTheme.id
                    GlassCard(
                        modifier = Modifier
                            .width(184.dp)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(22.dp)
                            ),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(10.dp),
                        onClick = { onSelectTheme(theme.id) }
                    ) {
                        MiniKeyboardSwatch(
                            theme = theme,
                            modifier = Modifier.fillMaxWidth().height(98.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = theme.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Active theme",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Theme Gallery quick card
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                cornerRadius = 22.dp,
                onClick = onOpenThemesCollection
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassIndigo.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = GlassIndigo)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Import, Export & Manage Themes", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Duplicate, rename, and share your custom Liquid Glass creations",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(testTag),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
