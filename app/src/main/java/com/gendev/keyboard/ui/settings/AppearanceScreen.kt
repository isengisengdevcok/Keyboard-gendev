package com.gendev.keyboard.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gendev.keyboard.model.KeySizePreset
import com.gendev.keyboard.model.KeyboardAccentColor
import com.gendev.keyboard.model.KeyboardHeightPreset
import com.gendev.keyboard.model.KeyboardThemePreset
import com.gendev.keyboard.model.NeonBorderSpeed
import com.gendev.keyboard.model.NeonBorderStyle
import com.gendev.keyboard.model.OneHandedMode
import com.gendev.keyboard.ui.components.LocalNeonBorderConfig
import com.gendev.keyboard.ui.components.appCardNeonBorder
import com.gendev.keyboard.ui.keyboard.GendevKeyboardView
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val previewUiState by viewModel.previewController.uiState.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.previewController.recentEmojis.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live Shared Keyboard Preview
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Preview Langsung",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 2.dp,
                    border = if (settings.neonBorderEnabled) null else BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .appCardNeonBorder(cornerRadius = 18.dp, strokeWidth = 2.2.dp)
                ) {
                    GendevKeyboardView(
                        uiState = previewUiState,
                        settings = settings,
                        clipboardEntries = clipboardEntries,
                        recentEmojis = recentEmojis,
                        isPreviewMode = true,
                        controller = viewModel.previewController
                    )
                }
            }
        }

        // Theme Presets
        item {
            SettingsSectionCard(
                title = "Tema Keyboard",
                subtitle = "Pilih gaya visual terang, gelap, atau ikuti tema sistem"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardThemePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.themePreset == preset,
                            onClick = { viewModel.setThemePreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Warna Aksen",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = settings.accentColor.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KeyboardAccentColor.entries.forEach { accent ->
                        val selected = settings.accentColor == accent
                        val swatchColor = Color(accent.primaryHex)
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = if (selected) {
                                BorderStroke(2.5.dp, swatchColor)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.setAccentColor(accent) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = accent.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Opasitas Latar Keyboard",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(settings.keyboardOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.keyboardOpacity,
                    onValueChange = { viewModel.setKeyboardOpacity(it) },
                    valueRange = 0.60f..1.0f
                )
            }
        }

        // Animated Running Rainbow Neon Border Settings
        item {
            SettingsSectionCard(
                title = "Border Neon Berjalan",
                subtitle = "Efek cahaya neon warna-warni yang mengalir di tepi kotak aplikasi & keyboard"
            ) {
                SettingSwitchRow(
                    title = "Aktifkan Border Neon Warna-warni",
                    subtitle = "Tampilkan garis cahaya berjalan halus di sekeliling tepi kartu & keyboard",
                    checked = settings.neonBorderEnabled,
                    onCheckedChange = { viewModel.setNeonBorderEnabled(it) }
                )

                if (settings.neonBorderEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("Palet Warna Neon", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonBorderStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.neonBorderStyle == style,
                                onClick = { viewModel.setNeonBorderStyle(style) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.sweepGradient(
                                                    style.colorHexes.map { Color(it) }
                                                )
                                            )
                                    )
                                },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Kecepatan Aliran Cahaya", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonBorderSpeed.entries.forEach { speed ->
                            FilterChip(
                                selected = settings.neonBorderSpeed == speed,
                                onClick = { viewModel.setNeonBorderSpeed(speed) },
                                label = { Text(speed.label) }
                            )
                        }
                    }
                }
            }
        }

        // Layout, Height & Key Size
        item {
            SettingsSectionCard(
                title = "Ukuran & Tata Letak",
                subtitle = "Sesuaikan kenyamanan jari dan mode satu tangan"
            ) {
                Text("Tinggi Keyboard", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardHeightPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.heightPreset == preset,
                            onClick = { viewModel.setHeightPreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Ukuran & Jarak Tombol", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeySizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.keySizePreset == preset,
                            onClick = { viewModel.setKeySizePreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Mode Satu Tangan", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OneHandedMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.oneHandedMode == mode,
                            onClick = { viewModel.setOneHandedMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                SettingSwitchRow(
                    title = "Tampilkan Baris Angka",
                    subtitle = "Tampilkan angka 1–0 permanen di baris paling atas",
                    checked = settings.showNumberRow,
                    onCheckedChange = { viewModel.setShowNumberRow(it) }
                )
                SettingSwitchRow(
                    title = "Pop-up Huruf Saat Ditekan",
                    subtitle = "Tampilkan pratinjau karakter di atas tombol",
                    checked = settings.showKeyPopup,
                    onCheckedChange = { viewModel.setShowKeyPopup(it) }
                )
            }
        }
    }
}

@Composable
fun SettingsSectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    val neonEnabled = LocalNeonBorderConfig.current.enabled
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .appCardNeonBorder(cornerRadius = 22.dp, strokeWidth = 2.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (neonEnabled) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}
