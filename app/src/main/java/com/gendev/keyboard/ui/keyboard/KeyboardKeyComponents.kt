package com.gendev.keyboard.ui.keyboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.gendev.keyboard.ime.CursorDirection
import com.gendev.keyboard.ime.EnterActionType
import com.gendev.keyboard.ime.ShiftState
import com.gendev.keyboard.model.KeySizePreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CharacterKeyButton(
    label: String,
    secondaryHint: String? = null,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    showPopup: Boolean,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val bgColor by animateColorAsState(
        targetValue = if (isPressed) palette.keyPressedBg else palette.keyBg,
        label = "charKeyBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(stiffness = 900f),
        label = "charKeyScale"
    )

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(
                horizontal = sizePreset.horizontalGapDp.dp,
                vertical = sizePreset.verticalGapDp.dp
            )
            .zIndex(if (isPressed) 30f else 0f)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .pointerInput(label, onTap, onLongPress) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var longPressed = false
                    val longPressJob = if (onLongPress != null) {
                        scope.launch {
                            delay(420L)
                            longPressed = true
                            onLongPress()
                        }
                    } else null

                    val up = waitForUpOrCancellation()
                    longPressJob?.cancel()
                    isPressed = false
                    if (up != null && !longPressed) {
                        onTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale),
            shape = RoundedCornerShape(sizePreset.cornerRadiusDp.dp),
            color = bgColor,
            shadowElevation = 1.dp,
            border = BorderStroke(0.5.dp, palette.keyBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!secondaryHint.isNullOrEmpty()) {
                    Text(
                        text = secondaryHint,
                        color = palette.keySubText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 4.dp)
                    )
                }
                Text(
                    text = label,
                    color = palette.keyText,
                    fontSize = sizePreset.fontSizeSp.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // In-window floating key preview bubble (safe across all OEM IME windows)
        if (isPressed && showPopup) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-46).dp)
                    .width(44.dp)
                    .height(48.dp)
                    .zIndex(50f),
                shape = RoundedCornerShape(12.dp),
                color = palette.popupBg,
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        color = palette.popupText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun SpecialKeyButton(
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    isAccent: Boolean = false,
    isActive: Boolean = false,
    contentDescriptionText: String,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    content: @Composable (Color) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val targetBg = when {
        isAccent && isPressed -> palette.accentPressedBg
        isAccent -> palette.accentBg
        isActive -> palette.accentSoftBg
        isPressed -> palette.specialKeyPressedBg
        else -> palette.specialKeyBg
    }
    val bgColor by animateColorAsState(targetValue = targetBg, label = "specialKeyBg")
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(stiffness = 900f),
        label = "specialKeyScale"
    )
    val contentTint = when {
        isAccent -> palette.accentContent
        isActive -> palette.accentBg
        else -> palette.keyText
    }

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(
                horizontal = sizePreset.horizontalGapDp.dp,
                vertical = sizePreset.verticalGapDp.dp
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics { contentDescription = contentDescriptionText }
            .pointerInput(onTap, onLongPress) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var longPressed = false
                    val job = if (onLongPress != null) {
                        scope.launch {
                            delay(420L)
                            longPressed = true
                            onLongPress()
                        }
                    } else null
                    val up = waitForUpOrCancellation()
                    job?.cancel()
                    isPressed = false
                    if (up != null && !longPressed) {
                        onTap()
                    }
                }
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale),
            shape = RoundedCornerShape(sizePreset.cornerRadiusDp.dp),
            color = bgColor,
            shadowElevation = if (isAccent) 2.dp else 1.dp,
            border = BorderStroke(0.5.dp, if (isAccent) palette.accentBg else palette.keyBorder)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                content(contentTint)
            }
        }
    }
}

@Composable
fun ShiftKeyButton(
    shiftState: ShiftState,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = shiftState != ShiftState.OFF
    SpecialKeyButton(
        palette = palette,
        keyHeight = keyHeight,
        sizePreset = sizePreset,
        isActive = isActive,
        contentDescriptionText = stringResource(R.string.cd_shift),
        onTap = onTap,
        onLongPress = onLongPress,
        modifier = modifier,
        testTag = "key_shift"
    ) { tint ->
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardCapslock,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            if (shiftState == ShiftState.CAPS_LOCK) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .width(12.dp)
                        .height(2.5.dp)
                        .background(tint, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
fun BackspaceKeyButton(
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    onTap: () -> Unit,
    onRepeatWordDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val bgColor by animateColorAsState(
        targetValue = if (isPressed) palette.specialKeyPressedBg else palette.specialKeyBg,
        label = "backspaceBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(stiffness = 900f),
        label = "backspaceScale"
    )
    val cd = stringResource(R.string.cd_backspace)

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(
                horizontal = sizePreset.horizontalGapDp.dp,
                vertical = sizePreset.verticalGapDp.dp
            )
            .testTag("key_backspace")
            .semantics { contentDescription = cd }
            .pointerInput(onTap, onRepeatWordDelete) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var didRepeat = false
                    val repeatJob = scope.launch {
                        delay(380L)
                        didRepeat = true
                        var elapsed = 0L
                        while (true) {
                            if (elapsed < 450L) {
                                onTap()
                                delay(75L)
                                elapsed += 75L
                            } else {
                                onRepeatWordDelete()
                                delay(140L)
                            }
                        }
                    }
                    val up = waitForUpOrCancellation()
                    repeatJob.cancel()
                    isPressed = false
                    if (up != null && !didRepeat) {
                        onTap()
                    }
                }
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale),
            shape = RoundedCornerShape(sizePreset.cornerRadiusDp.dp),
            color = bgColor,
            shadowElevation = 1.dp,
            border = BorderStroke(0.5.dp, palette.keyBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = null,
                    tint = palette.keyText,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
fun SpacebarKeyButton(
    languageLabel: String,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    onTap: () -> Unit,
    onSwipeStep: (CursorDirection) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    var didSwipe by remember { mutableStateOf(false) }
    val stepPx = with(LocalDensity.current) { 16.dp.toPx() }
    val scope = rememberCoroutineScope()

    val bgColor by animateColorAsState(
        targetValue = if (isPressed) palette.keyPressedBg else palette.keyBg,
        label = "spaceBg"
    )

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(
                horizontal = sizePreset.horizontalGapDp.dp,
                vertical = sizePreset.verticalGapDp.dp
            )
            .testTag("key_space")
            .pointerInput(onTap, onLongPress) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    didSwipe = false
                    var longPressed = false
                    val job = scope.launch {
                        delay(500L)
                        if (!didSwipe) {
                            longPressed = true
                            onLongPress()
                        }
                    }
                    val up = waitForUpOrCancellation()
                    job.cancel()
                    isPressed = false
                    if (up != null && !didSwipe && !longPressed) {
                        onTap()
                    }
                }
            }
            .pointerInput(onSwipeStep) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                        if (kotlin.math.abs(dragAccumulator) >= stepPx) {
                            didSwipe = true
                            val dir = if (dragAccumulator > 0) CursorDirection.RIGHT else CursorDirection.LEFT
                            onSwipeStep(dir)
                            dragAccumulator = 0f
                        }
                    },
                    onDragEnd = { dragAccumulator = 0f },
                    onDragCancel = { dragAccumulator = 0f }
                )
            }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(sizePreset.cornerRadiusDp.dp),
            color = bgColor,
            shadowElevation = 1.dp,
            border = BorderStroke(0.5.dp, palette.keyBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = languageLabel,
                    color = palette.keySubText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun EnterActionKeyButton(
    enterAction: EnterActionType,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (enterAction) {
        EnterActionType.SEARCH -> Icons.Rounded.Search
        EnterActionType.SEND -> Icons.AutoMirrored.Rounded.Send
        EnterActionType.NEXT -> Icons.AutoMirrored.Rounded.ArrowForward
        EnterActionType.DONE -> Icons.Rounded.Done
        EnterActionType.GO -> Icons.AutoMirrored.Rounded.ArrowForward
        EnterActionType.RETURN -> Icons.AutoMirrored.Rounded.KeyboardReturn
    }

    SpecialKeyButton(
        palette = palette,
        keyHeight = keyHeight,
        sizePreset = sizePreset,
        isAccent = true,
        contentDescriptionText = stringResource(R.string.cd_enter),
        onTap = onTap,
        modifier = modifier,
        testTag = "key_enter"
    ) { tint ->
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun LanguageSwitchKeyButton(
    languageCode: String,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    SpecialKeyButton(
        palette = palette,
        keyHeight = keyHeight,
        sizePreset = sizePreset,
        contentDescriptionText = stringResource(R.string.cd_language),
        onTap = onTap,
        onLongPress = onLongPress,
        modifier = modifier,
        testTag = "key_language"
    ) { tint ->
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
