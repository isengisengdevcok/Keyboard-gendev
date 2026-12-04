package com.gendev.keyboard.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.gendev.keyboard.ui.keyboard.GendevKeyboardView
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val previewUiState by viewModel.previewController.uiState.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.previewController.recentEmojis.collectAsStateWithLifecycle()
    val previewMode by viewModel.previewMode.collectAsStateWithLifecycle()
    val previewFieldValue by viewModel.previewFieldValue.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val testFieldFocusRequester = remember { FocusRequester() }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Header Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gendev_hero_1796387828340),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE6150B29),
                                        Color(0x991E1136),
                                        Color(0x66150B29)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1E1136),
                            border = BorderStroke(1.dp, Color(0x66B794FF)),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.gendev_icon_fg_1796387826184),
                                contentDescription = stringResource(R.string.cd_gendev_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Gendev Keyboard",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0x33B794FF)
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFE0CEFF),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Keyboard Android cepat, lokal, dan menjaga privasi untuk Bahasa Indonesia & Inggris.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFDCD3F2)
                            )
                        }
                    }
                }
            }
        }

        // Status & 2-Step Activation Card
        item {
            ActivationStatusCard(
                imeStatus = imeStatus,
                isOppoColorOs = viewModel.isOppoOrColorOs,
                onEnableKeyboard = { openSystemImeSettings(context) },
                onSelectKeyboard = { openSystemImePicker(context) },
                onTryKeyboard = {
                    scope.launch {
                        listState.animateScrollToItem(2)
                        runCatching { testFieldFocusRequester.requestFocus() }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        // Interactive Test Area + Live Shared Keyboard Preview
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coba & Preview Interaktif",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Menggunakan komponen keyboard yang sama persis dengan IME sistem.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreviewInputMode.entries.forEach { mode ->
                            FilterChip(
                                selected = previewMode == mode,
                                onClick = { viewModel.setPreviewInputMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    val keyboardOptions = when (previewMode) {
                        PreviewInputMode.NORMAL_TEXT -> KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Default
                        )
                        PreviewInputMode.SEARCH -> KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search
                        )
                        PreviewInputMode.PASSWORD -> KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                        PreviewInputMode.NUMERIC_PIN -> KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        )
                    }

                    OutlinedTextField(
                        value = previewFieldValue,
                        onValueChange = { viewModel.onPreviewFieldChanged(it) },
                        label = {
                            Text(
                                when (previewMode) {
                                    PreviewInputMode.NORMAL_TEXT -> "Ketuk atau gunakan preview keyboard di bawah"
                                    PreviewInputMode.SEARCH -> "Uji tombol Cari & prediksi kata"
                                    PreviewInputMode.PASSWORD -> "Kolom Sandi (prediksi otomatis dinonaktifkan)"
                                    PreviewInputMode.NUMERIC_PIN -> "Kolom PIN / Angka (layout numerik otomatis)"
                                }
                            )
                        },
                        visualTransformation = if (previewMode == PreviewInputMode.PASSWORD) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        keyboardOptions = keyboardOptions,
                        singleLine = previewMode != PreviewInputMode.NORMAL_TEXT,
                        maxLines = if (previewMode == PreviewInputMode.NORMAL_TEXT) 3 else 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(testFieldFocusRequester)
                            .testTag("try_keyboard_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 2.dp,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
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
        }
    }
}

@Composable
private fun ActivationStatusCard(
    imeStatus: ImeActivationStatus,
    isOppoColorOs: Boolean,
    onEnableKeyboard: () -> Unit,
    onSelectKeyboard: () -> Unit,
    onTryKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = imeStatus == ImeActivationStatus.ACTIVE_DEFAULT
    val isEnabledOnly = imeStatus == ImeActivationStatus.ENABLED_NOT_DEFAULT

    val containerColor = when (imeStatus) {
        ImeActivationStatus.ACTIVE_DEFAULT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        ImeActivationStatus.ENABLED_NOT_DEFAULT -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        ImeActivationStatus.NOT_ENABLED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (imeStatus) {
                                ImeActivationStatus.ACTIVE_DEFAULT -> Icons.Rounded.CheckCircle
                                ImeActivationStatus.ENABLED_NOT_DEFAULT -> Icons.Rounded.Keyboard
                                ImeActivationStatus.NOT_ENABLED -> Icons.Rounded.ErrorOutline
                            },
                            contentDescription = null,
                            tint = if (isActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (imeStatus) {
                            ImeActivationStatus.ACTIVE_DEFAULT -> stringResource(R.string.status_active_title)
                            ImeActivationStatus.ENABLED_NOT_DEFAULT -> stringResource(R.string.status_enabled_only_title)
                            ImeActivationStatus.NOT_ENABLED -> stringResource(R.string.status_disabled_title)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = when (imeStatus) {
                            ImeActivationStatus.ACTIVE_DEFAULT -> "Siap digunakan di seluruh aplikasi Android Anda."
                            ImeActivationStatus.ENABLED_NOT_DEFAULT -> "Langkah 1 selesai! Tekan Pilih Keyboard untuk menjadikannya default."
                            ImeActivationStatus.NOT_ENABLED -> "Ikuti 2 langkah resmi Android di bawah untuk mulai mengetik."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isOppoColorOs && !isActive) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Perangkat OPPO / ColorOS terdeteksi: pada menu Kelola Keyboard, nyalakan tombol Gendev Keyboard lalu kembali ke sini untuk menekan Pilih Keyboard.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (imeStatus == ImeActivationStatus.NOT_ENABLED) {
                    Button(
                        onClick = onEnableKeyboard,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_enable_keyboard")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_enable_keyboard))
                    }
                } else {
                    OutlinedButton(
                        onClick = onEnableKeyboard,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_enable_keyboard")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kelola IME")
                    }
                }

                if (isEnabledOnly) {
                    Button(
                        onClick = onSelectKeyboard,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_select_keyboard")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_select_keyboard))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onSelectKeyboard,
                        enabled = imeStatus != ImeActivationStatus.NOT_ENABLED,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_select_keyboard")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_select_keyboard))
                    }
                }
            }

            Button(
                onClick = onTryKeyboard,
                colors = ButtonDefaults.filledTonalButtonColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_try_keyboard")
            ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_try_keyboard))
            }
        }
    }
}

fun openSystemImeSettings(context: Context) {
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

fun openSystemImePicker(context: Context) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.showInputMethodPicker()
}
