package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTopBar
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.MiniKeyboardSwatch

/** Screen 8: Theme Collection — all 10 premium presets + custom theme CRUD & JSON import/export */
@Composable
fun ThemeCollectionScreen(
    themes: List<ThemeEntity>,
    activeThemeId: String,
    onSelectTheme: (String) -> Unit,
    onCustomizeTheme: (ThemeEntity) -> Unit,
    onDuplicateTheme: (ThemeEntity) -> Unit,
    onRenameTheme: (String, String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onImportJson: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var renameTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    LiquidGlassBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            GlassTopBar(
                title = "Theme Collection",
                subtitle = "${themes.size} Liquid Glass themes",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = {
                            importText = ""
                            showImportDialog = true
                        },
                        modifier = Modifier.testTag("themes_import_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Import theme JSON")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(themes, key = { it.id }) { theme ->
                    val isActive = theme.id == activeThemeId
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isActive) 2.dp else 0.dp,
                                color = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(24.dp)
                            ),
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onSelectTheme(theme.id) }
                    ) {
                        MiniKeyboardSwatch(
                            theme = theme,
                            modifier = Modifier.fillMaxWidth().height(112.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = theme.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    if (isActive) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Active",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (theme.isBuiltIn) "Built-in • ${theme.bgType.name.lowercase().replaceFirstChar { it.uppercase() }}"
                                    else "Custom • ${theme.shape.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onDuplicateTheme(theme) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate theme", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Typora Theme: ${theme.name}")
                                        putExtra(Intent.EXTRA_TEXT, theme.toJson())
                                    }
                                    context.startActivity(Intent.createChooser(share, "Export Typora Theme"))
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Export theme JSON", modifier = Modifier.size(20.dp))
                                }
                                if (!theme.isBuiltIn) {
                                    IconButton(onClick = {
                                        renameTarget = theme
                                        renameText = theme.name
                                    }) {
                                        Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteTheme(theme.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete custom theme",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onCustomizeTheme(theme) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Customize")
                            }
                            Button(
                                onClick = { onSelectTheme(theme.id) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                enabled = !isActive
                            ) {
                                Text(if (isActive) "Applied" else "Apply")
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Theme") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Theme name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameTheme(target.id, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Theme JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Paste exported Typora theme JSON here…") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("import_theme_json_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJson(importText)
                        showImportDialog = false
                    },
                    modifier = Modifier.testTag("confirm_import_theme_button")
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}
