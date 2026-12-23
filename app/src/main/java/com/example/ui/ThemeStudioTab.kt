package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.theme.KeyFontStyle
import com.example.theme.KeyShapeStyle
import com.example.theme.MathraThemeConfig

@Composable
fun ThemeStudioTab(
    state: StudioUiState,
    onSelectTheme: (MathraThemeConfig) -> Unit,
    onSaveTheme: (MathraThemeConfig) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onImportJson: (String) -> Unit,
) {
    var draftName by remember { mutableStateOf("My Studio Theme") }
    var draftBgStart by remember(state.activeTheme.id) { mutableIntStateOf(state.activeTheme.backgroundStartArgb) }
    var draftBgEnd by remember(state.activeTheme.id) { mutableIntStateOf(state.activeTheme.backgroundEndArgb) }
    var draftKeyFill by remember(state.activeTheme.id) { mutableIntStateOf(state.activeTheme.keyFillArgb) }
    var draftAccent by remember(state.activeTheme.id) { mutableIntStateOf(state.activeTheme.accentArgb) }
    var draftShape by remember(state.activeTheme.id) { mutableStateOf(state.activeTheme.keyShape) }
    var draftFont by remember(state.activeTheme.id) { mutableStateOf(state.activeTheme.keyFont) }
    var draftRadius by remember(state.activeTheme.id) { mutableFloatStateOf(state.activeTheme.cornerRadiusDp) }
    var draftDepth by remember(state.activeTheme.id) { mutableFloatStateOf(state.activeTheme.elevation3DDp) }

    var showExportDialog by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("theme_studio_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Independent Theme Engine", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Customize key shapes, fonts, 3D depth, colors & import/export JSON themes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f).testTag("import_theme_btn"),
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Import JSON")
                }
                OutlinedButton(
                    onClick = { showExportDialog = state.activeTheme.toJsonString() },
                    modifier = Modifier.weight(1f).testTag("export_theme_btn"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Export Active")
                }
            }
        }

        // Theme Creator / Customizer Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Custom Theme Builder", style = MaterialTheme.typography.titleLarge)

                    // Live swatch strip preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(Brush.verticalGradient(listOf(Color(draftBgStart), Color(draftBgEnd)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Q", "W", "අ", "ක", "↵").forEachIndexed { idx, glyph ->
                                Surface(
                                    shape = RoundedCornerShape(draftRadius.dp),
                                    color = if (idx == 4) Color(draftAccent) else Color(draftKeyFill),
                                    border = BorderStroke(1.dp, Color(draftAccent).copy(alpha = 0.6f)),
                                ) {
                                    Text(
                                        text = glyph,
                                        color = if (idx == 4) Color.Black else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Theme Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_theme_name_input"),
                    )

                    Text("Key Shape", style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        KeyShapeStyle.entries.forEachIndexed { index, shape ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index, KeyShapeStyle.entries.size),
                                selected = draftShape == shape,
                                onClick = { draftShape = shape },
                            ) {
                                Text(shape.label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Text("Key Font", style = MaterialTheme.typography.titleSmall)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        KeyFontStyle.entries.forEachIndexed { index, font ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index, KeyFontStyle.entries.size),
                                selected = draftFont == font,
                                onClick = { draftFont = font },
                            ) {
                                Text(font.label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    StudioSliderControl(
                        label = "Corner Radius",
                        value = (draftRadius / 20f).coerceIn(0f, 1f),
                        onValueChange = { draftRadius = (it * 20f).coerceIn(0f, 20f) },
                        testTag = "theme_radius_slider",
                    )
                    StudioSliderControl(
                        label = "3D Keycap Depth",
                        value = (draftDepth / 7f).coerceIn(0f, 1f),
                        onValueChange = { draftDepth = (it * 7f).coerceIn(0f, 7f) },
                        accentColor = MaterialTheme.colorScheme.secondary,
                        testTag = "theme_depth_slider",
                    )

                    ColorSwatchRow(
                        title = "Accent Color",
                        selectedArgb = draftAccent,
                        onSelectColor = { draftAccent = it },
                    )
                    ColorSwatchRow(
                        title = "Key Fill Color",
                        selectedArgb = draftKeyFill,
                        onSelectColor = { draftKeyFill = it },
                    )

                    Button(
                        onClick = {
                            onSaveTheme(
                                MathraThemeConfig(
                                    id = "custom_${System.currentTimeMillis()}",
                                    name = draftName.trim().ifEmpty { "Custom Theme" },
                                    backgroundStartArgb = draftBgStart,
                                    backgroundEndArgb = draftBgEnd,
                                    toolbarBgArgb = draftBgStart,
                                    keyFillArgb = draftKeyFill,
                                    specialKeyFillArgb = draftKeyFill,
                                    keyBorderArgb = draftAccent,
                                    keyTextArgb = if (draftKeyFill == 0xFFFFFFFF.toInt()) 0xFF111827.toInt() else 0xFFEDF2FA.toInt(),
                                    accentArgb = draftAccent,
                                    keyShape = draftShape,
                                    keyFont = draftFont,
                                    cornerRadiusDp = draftRadius,
                                    elevation3DDp = draftDepth,
                                    isBuiltIn = false,
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_custom_theme_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Save & Apply Custom Theme")
                    }
                }
            }
        }

        item {
            Text(
                text = "Available Themes (${state.allThemes.size})",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        items(state.allThemes, key = { it.id }) { theme ->
            val selected = state.activeTheme.id == theme.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_item_${theme.id}")
                    .clickable { onSelectTheme(theme) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(theme.backgroundStartArgb)))
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(theme.keyFillArgb)))
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(theme.accentArgb)))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${theme.keyShape.label} · ${theme.keyFont.label} · ${if (theme.isBuiltIn) "Built-in" else "Custom"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!theme.isBuiltIn) {
                        IconButton(onClick = { onDeleteTheme(theme.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete theme")
                        }
                    }
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    showExportDialog?.let { json ->
        AlertDialog(
            onDismissRequest = { showExportDialog = null },
            title = { Text("Export Theme JSON") },
            text = {
                OutlinedTextField(
                    value = json,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = null }) { Text("Done") }
            },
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
                    label = { Text("Paste MATHRA theme JSON") },
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth().testTag("import_theme_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJson(importText)
                        importText = ""
                        showImportDialog = false
                    },
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            },
        )
    }
}
