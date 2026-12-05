package com.gendev.keyboard.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gendev.keyboard.model.KeyboardLanguage
import com.gendev.keyboard.model.SmartClipboardEngine
import com.gendev.keyboard.model.VibrationStrength

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypingSettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()

    var newClipTemplate by remember { mutableStateOf("") }
    var showMicRationaleDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setVoiceTypingEnabled(granted)
    }

    if (showMicRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showMicRationaleDialog = false },
            title = { Text("Izin Mikrofon untuk Dikte Suara") },
            text = {
                Text(
                    "Gendev Keyboard hanya menggunakan izin mikrofon saat Anda menekan tombol mikrofon di keyboard untuk mengubah ucapan menjadi teks melalui layanan SpeechRecognizer Android."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showMicRationaleDialog = false
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text("Izinkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationaleDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Language Selection
        item {
            SettingsSectionCard(
                title = "Bahasa & Label Spasi",
                subtitle = "Pilih bahasa aktif untuk label spasi dan pengenalan suara"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.primaryLanguage == lang,
                            onClick = { viewModel.setPrimaryLanguage(lang) },
                            label = { Text(lang.displayName) }
                        )
                    }
                }
            }
        }

        // Ultra-Fast Typing Engine Settings (No Dictionary Overhead)
        item {
            SettingsSectionCard(
                title = "Mesin Ketik Cepat (Zero-Lag)",
                subtitle = "Dioptimalkan untuk respons sentuhan instan tanpa beban kamus berat"
            ) {
                SettingSwitchRow(
                    title = "Kapitalisasi Otomatis",
                    subtitle = "Huruf besar otomatis di awal kalimat baru",
                    checked = settings.autoCapitalize,
                    onCheckedChange = { viewModel.setAutoCapitalize(it) }
                )
                SettingSwitchRow(
                    title = "Spasi Otomatis Setelah Tanda Baca",
                    subtitle = "Tambahkan spasi setelah koma, titik, atau tanda tanya",
                    checked = settings.autoSpaceAfterPunctuation,
                    onCheckedChange = { viewModel.setAutoSpaceAfterPunctuation(it) }
                )
                SettingSwitchRow(
                    title = "Ketuk Spasi 2x untuk Titik",
                    subtitle = "Mengetuk spasi dua kali menyisipkan titik dan spasi",
                    checked = settings.doubleSpacePeriod,
                    onCheckedChange = { viewModel.setDoubleSpacePeriod(it) }
                )
            }
        }

        // Advanced Copy & Paste / Smart Clipboard Manager
        item {
            SettingsSectionCard(
                title = "Teknologi Salin & Tempel Pintar (${clipboardEntries.size})",
                subtitle = "Deteksi otomatis kode OTP, Link, Nomor/Email, Pin template, serta Undo/Redo & Format Teks"
            ) {
                Text(
                    text = "Batas Riwayat Clipboard Otomatis",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10, 20, 35, 50).forEach { limit ->
                        FilterChip(
                            selected = settings.clipboardHistoryLimit == limit,
                            onClick = { viewModel.setClipboardHistoryLimit(limit) },
                            label = { Text("$limit item") }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Tambah Template Teks Cepat (Alamat, Email, Rekening, Sapaan)",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newClipTemplate,
                        onValueChange = { newClipTemplate = it },
                        label = { Text("Tulis template untuk ditempel 1-ketuk...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newClipTemplate.isNotBlank()) {
                                viewModel.addCustomClipTemplate(newClipTemplate)
                                newClipTemplate = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Simpan template")
                    }
                }

                if (clipboardEntries.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        clipboardEntries.take(12).forEach { entry ->
                            val analysis = remember(entry.text, entry.isPinned) {
                                SmartClipboardEngine.analyze(entry.text, entry.isPinned)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.text,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("Kategori: ${analysis.primaryCategory.label}")
                                                if (analysis.extractedOtp != null) {
                                                    append(" • OTP: ${analysis.extractedOtp}")
                                                }
                                                if (entry.isPinned) {
                                                    append(" • Disematkan")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { viewModel.toggleClipboardPin(entry) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Sematkan",
                                            tint = if (entry.isPinned) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteClipboardEntry(entry.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus item"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { viewModel.clearClipboardHistory() }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Seluruh Riwayat Clipboard")
                    }
                }
            }
        }

        // Feedback & Voice Typing
        item {
            SettingsSectionCard(
                title = "Getaran, Suara & Dikte",
                subtitle = "Atur respons sentuhan instan saat mengetik"
            ) {
                SettingSwitchRow(
                    title = "Getaran Saat Tombol Ditekan",
                    subtitle = "Memberikan umpan balik haptik instan tanpa jeda",
                    checked = settings.hapticEnabled,
                    onCheckedChange = { viewModel.setHapticEnabled(it) }
                )
                if (settings.hapticEnabled) {
                    Spacer(Modifier.height(6.dp))
                    Text("Kekuatan Getaran", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VibrationStrength.entries.forEach { strength ->
                            FilterChip(
                                selected = settings.vibrationStrength == strength,
                                onClick = { viewModel.setVibrationStrength(strength) },
                                label = { Text(strength.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                SettingSwitchRow(
                    title = "Suara Tombol",
                    subtitle = "Bunyi ketukan lembut menggunakan AudioManager sistem",
                    checked = settings.soundEnabled,
                    onCheckedChange = { viewModel.setSoundEnabled(it) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                SettingSwitchRow(
                    title = "Tombol Mikrofon (Dikte Suara)",
                    subtitle = "Tampilkan tombol mikrofon di keyboard jika layanan suara perangkat tersedia",
                    checked = settings.voiceTypingEnabled,
                    onCheckedChange = { enable ->
                        if (!enable) {
                            viewModel.setVoiceTypingEnabled(false)
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.setVoiceTypingEnabled(true)
                            } else {
                                showMicRationaleDialog = true
                            }
                        }
                    }
                )
            }
        }
    }
}
