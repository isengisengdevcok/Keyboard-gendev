package com.gendev.keyboard.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig

@Composable
fun PrivacyAboutScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var pendingDialog by remember { mutableStateOf<String?>(null) }

    if (pendingDialog != null) {
        val actionType = pendingDialog
        AlertDialog(
            onDismissRequest = { pendingDialog = null },
            title = {
                Text(
                    when (actionType) {
                        "clipboard" -> "Hapus Semua Clipboard?"
                        "dictionary" -> "Kosongkan Kamus Pengguna?"
                        else -> "Reset Pengaturan?"
                    }
                )
            },
            text = {
                Text(
                    when (actionType) {
                        "clipboard" -> "Seluruh riwayat teks clipboard lokal (termasuk yang disematkan) akan dihapus permanen."
                        "dictionary" -> "Seluruh kata yang dipelajari dan ditambahkan secara lokal akan dihapus."
                        else -> "Semua preferensi tampilan dan pengetikan akan dikembalikan ke pengaturan awal."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (actionType) {
                            "clipboard" -> viewModel.clearClipboardHistory()
                            "dictionary" -> viewModel.clearUserDictionary()
                            else -> viewModel.resetAllSettings()
                        }
                        pendingDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Lanjutkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDialog = null }) {
                    Text("Batal")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            SettingsSectionCard(
                title = "Komitmen Privasi Gendev Keyboard",
                subtitle = "Dirancang dengan prinsip privasi penuh tanpa pelacakan"
            ) {
                PrivacyPointRow(
                    icon = Icons.Rounded.WifiOff,
                    title = "100% Pemrosesan Lokal (Tanpa Izin Internet)",
                    description = "Aplikasi ini tidak memiliki izin INTERNET di AndroidManifest.xml. Tidak ada ketikan, kata, atau teks clipboard yang dikirim ke server mana pun."
                )
                Spacer(Modifier.height(12.dp))
                PrivacyPointRow(
                    icon = Icons.Rounded.Lock,
                    title = "Perlindungan Kolom Kata Sandi & PIN",
                    description = "Ketika fokus berada di kolom password, PIN, atau aplikasi dengan flag privasi, prediksi kata, pembelajaran kamus, dan perekaman clipboard otomatis dimatikan."
                )
                Spacer(Modifier.height(12.dp))
                PrivacyPointRow(
                    icon = Icons.Rounded.Security,
                    title = "Kontrol Penuh Data Lokal",
                    description = "Izin mikrofon bersifat opsional dan hanya diminta jika Anda mengaktifkan fitur Dikte Suara. Backup cloud Android dinonaktifkan demi keamanan data lokal."
                )
            }
        }

        item {
            SettingsSectionCard(
                title = "Kelola Data Lokal",
                subtitle = "Hapus data tersimpan di perangkat kapan saja"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { pendingDialog = "clipboard" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hapus Seluruh Riwayat Clipboard")
                    }
                    OutlinedButton(
                        onClick = { pendingDialog = "dictionary" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kosongkan Kamus Pengguna Lokal")
                    }
                    OutlinedButton(
                        onClick = { pendingDialog = "reset" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Pengaturan ke Bawaan")
                    }
                }
            }
        }

        item {
            SettingsSectionCard(
                title = "Tentang Aplikasi",
                subtitle = "Informasi build dan kompatibilitas"
            ) {
                InfoLine("Nama Aplikasi", "Gendev Keyboard")
                InfoLine("Versi", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                InfoLine("Package ID", BuildConfig.APPLICATION_ID)
                InfoLine("Kompatibilitas", "Android 8.0 (API 26) – Android 16")
                InfoLine("Lisensi", "MIT Open Source License")
            }
        }
    }
}

@Composable
private fun PrivacyPointRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
