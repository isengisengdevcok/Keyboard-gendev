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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.Clear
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.gendev.keyboard.ui.components.LocalNeonBorderConfig
import com.gendev.keyboard.ui.components.appCardNeonBorder
import com.gendev.keyboard.ui.keyboard.GendevKeyboardView
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val softwareKeyboard = LocalSoftwareKeyboardController.current
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val previewUiState by viewModel.previewController.uiState.collectAsStateWithLifecycle()
    val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.previewController.recentEmojis.collectAsStateWithLifecycle()
    val previewMode by viewModel.previewMode.collectAsStateWithLifecycle()
    val previewFieldValue by viewModel.previewFieldValue.collectAsStateWithLifecycle()

    // Separate embedded preview mode from system IME testing so two keyboards never overlap
    var useSystemImeTest by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val testFieldFocusRequester = remember { FocusRequester() }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Header Card (dynamic height prevents clipping at large font scales)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .appCardNeonBorder(cornerRadius = 24.dp, strokeWidth = 2.2.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .heightIn(min = 148.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gendev_hero_1796387828340),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEB150B29),
                                        Color(0xA61E1136),
                                        Color(0x73150B29)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1E1136),
                            border = BorderStroke(1.dp, Color(0x66B794FF)),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.gendev_icon_fg_1796387826184),
                                contentDescription = stringResource(R.string.cd_gendev_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Gendev Keyboard",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0x33B794FF)
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFE0CEFF),
                                        maxLines = 1,
                                        softWrap = false,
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
                        if (useSystemImeTest) {
                            runCatching { testFieldFocusRequester.requestFocus() }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        // Interactive Test Area + Live Shared Keyboard Preview
        item {
            val neonEnabled = LocalNeonBorderConfig.current.enabled
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .appCardNeonBorder(cornerRadius = 24.dp, strokeWidth = 2.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (neonEnabled) null else BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Coba & Uji Keyboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (useSystemImeTest) {
                                "Ketuk kolom di bawah untuk menguji keyboard sistem Android Anda."
                            } else {
                                "Ketik langsung di preview interaktif tanpa tertumpuk keyboard sistem."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !useSystemImeTest,
                            onClick = {
                                useSystemImeTest = false
                                focusManager.clearFocus()
                                softwareKeyboard?.hide()
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("mode_embedded_preview")
                        ) {
                            Text(
                                text = "Preview Langsung",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = useSystemImeTest,
                            onClick = {
                                useSystemImeTest = true
                                scope.launch {
                                    runCatching { testFieldFocusRequester.requestFocus() }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("mode_system_ime")
                        ) {
                            Text(
                                text = "Uji IME Sistem",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PreviewInputMode.entries.forEach { mode ->
                            FilterChip(
                                selected = previewMode == mode,
                                onClick = { viewModel.setPreviewInputMode(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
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
                        readOnly = !useSystemImeTest,
                        label = {
                            Text(
                                text = when (previewMode) {
                                    PreviewInputMode.NORMAL_TEXT -> if (useSystemImeTest) {
                                        "Ketuk untuk membuka keyboard sistem"
                                    } else {
                                        "Hasil ketikan preview di bawah"
                                    }
                                    PreviewInputMode.SEARCH -> "Kolom Cari (tombol aksi Cari)"
                                    PreviewInputMode.PASSWORD -> "Kolom Sandi (prediksi nonaktif)"
                                    PreviewInputMode.NUMERIC_PIN -> "Kolom PIN / Angka (layout numerik)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = if (previewFieldValue.text.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { viewModel.onPreviewFieldChanged(TextFieldValue("")) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Bersihkan teks"
                                    )
                                }
                            }
                        } else null,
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

                    if (!useSystemImeTest) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 2.dp,
                            border = if (neonEnabled) null else BorderStroke(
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
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Preview bawaan disembunyikan sementara agar keyboard sistem Android tampil penuh tanpa tumpang tindih.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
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
        modifier = modifier.appCardNeonBorder(cornerRadius = 24.dp, strokeWidth = 2.dp),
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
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
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = "Perangkat OPPO / ColorOS terdeteksi: pada menu Kelola Keyboard, nyalakan Gendev Keyboard lalu kembali ke sini untuk menekan Pilih Keyboard.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Full-width step buttons prevent label wrapping/clipping on 360dp screens
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (imeStatus == ImeActivationStatus.NOT_ENABLED) {
                    Button(
                        onClick = onEnableKeyboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_enable_keyboard")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "1. ${stringResource(R.string.action_enable_keyboard)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onEnableKeyboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_enable_keyboard")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Kelola Pengaturan IME",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isEnabledOnly) {
                    Button(
                        onClick = onSelectKeyboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_select_keyboard")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "2. ${stringResource(R.string.action_select_keyboard)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onSelectKeyboard,
                        enabled = imeStatus != ImeActivationStatus.NOT_ENABLED,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_select_keyboard")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isActive) {
                                "Ganti Keyboard Aktif"
                            } else {
                                "2. ${stringResource(R.string.action_select_keyboard)}"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onTryKeyboard,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_try_keyboard")
                ) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_try_keyboard),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
