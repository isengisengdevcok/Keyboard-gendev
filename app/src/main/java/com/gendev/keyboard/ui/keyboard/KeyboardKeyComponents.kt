package com.gendev.keyboard.ui.keyboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.gendev.keyboard.ime.CursorDirection
import com.gendev.keyboard.ime.EnterActionType
import com.gendev.keyboard.ime.ShiftState
import com.gendev.keyboard.model.KeySizePreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

data class KeyPopupState(
    val label: String,
    val keyCenterXInRoot: Float,
    val keyTopYInRoot: Float
)

@Composable
fun CharacterKeyButton(
    label: String,
    secondaryHint: String? = null,
    palette: KeyboardPalette,
    keyHeight: Dp,
    sizePreset: KeySizePreset,
    showPopup: Boolean,
    isCompactWidth: Boolean = false,
    onPopupChange: ((KeyPopupState?) -> Unit)? = null,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    var isPressed by remember { mutableStateOf(false) }
    var keyCenterX by remember { mutableFloatStateOf(0f) }
    var keyTopY by remember { mutableFloatStateOf(0f) }

    val latestLabel by rememberUpdatedState(label)
    val latestShowPopup by rememberUpdatedState(showPopup)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val latestOnPopupChange by rememberUpdatedState(onPopupChange)
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose {
            if (isPressed) {
                latestOnPopupChange?.invoke(null)
            }
        }
    }

    val bgColor by animateColorAsState(
        targetValue = if (isPressed) palette.keyPressedBg else palette.keyBg,
        label = "charKeyBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(stiffness = 900f),
        label = "charKeyScale"
    )

    val maxFontForHeight = when {
        keyHeight <= 40.dp -> 17f
        keyHeight <= 44.dp -> 19f
        else -> 22f
    }
    val adjustedFontSp = (sizePreset.fontSizeSp - if (isCompactWidth) 2f else 0f)
        .coerceIn(14f, maxFontForHeight)

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(
                horizontal = sizePreset.horizontalGapDp.dp,
                vertical = sizePreset.verticalGapDp.dp
            )
            .onGloballyPositioned { coords ->
                val rootPos = coords.positionInRoot()
                keyCenterX = rootPos.x + coords.size.width / 2f
                keyTopY = rootPos.y
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (latestShowPopup) {
                        latestOnPopupChange?.invoke(
                            KeyPopupState(
                                label = latestLabel,
                                keyCenterXInRoot = keyCenterX,
                                keyTopYInRoot = keyTopY
                            )
                        )
                    }
                    var longPressed = false
                    val longPressAction = latestOnLongPress
                    val longPressJob = if (longPressAction != null) {
                        scope.launch {
                            delay(420L)
                            longPressed = true
                            latestOnPopupChange?.invoke(null)
                            latestOnLongPress?.invoke()
                        }
                    } else null

                    val up = waitForUpOrCancellation()
                    longPressJob?.cancel()
                    isPressed = false
                    latestOnPopupChange?.invoke(null)
                    if (up != null && !longPressed) {
                        latestOnTap()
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
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 1.dp, end = 3.dp)
                    )
                }
                Text(
                    text = label,
                    color = palette.keyText,
                    fontSize = adjustedFontSp.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = if (!secondaryHint.isNullOrEmpty()) 5.dp else 0.dp)
                )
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
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnLongPress by rememberUpdatedState(onLongPress)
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
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var longPressed = false
                    val longPressAction = latestOnLongPress
                    val job = if (longPressAction != null) {
                        scope.launch {
                            delay(420L)
                            longPressed = true
                            latestOnLongPress?.invoke()
                        }
                    } else null
                    val up = waitForUpOrCancellation()
                    job?.cancel()
                    isPressed = false
                    if (up != null && !longPressed) {
                        latestOnTap()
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardCapslock,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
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
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnRepeatWordDelete by rememberUpdatedState(onRepeatWordDelete)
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
            .pointerInput(Unit) {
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
                                latestOnTap()
                                delay(75L)
                                elapsed += 75L
                            } else {
                                latestOnRepeatWordDelete()
                                delay(140L)
                            }
                        }
                    }
                    val up = waitForUpOrCancellation()
                    repeatJob.cancel()
                    isPressed = false
                    if (up != null && !didRepeat) {
                        latestOnTap()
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
                    modifier = Modifier.size(20.dp)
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
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnSwipeStep by rememberUpdatedState(onSwipeStep)
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val stepPx = with(LocalDensity.current) { 16.dp.toPx() }
    val touchSlop = LocalViewConfiguration.current.touchSlop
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
            .pointerInput(stepPx, touchSlop) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var didSwipe = false
                    var longPressed = false
                    var totalDragX = 0f
                    var stepAccumulator = 0f

                    val longPressJob = scope.launch {
                        delay(500L)
                        if (!didSwipe) {
                            longPressed = true
                            latestOnLongPress()
                        }
                    }

                    var completedNormally = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            completedNormally = !change.isConsumed || didSwipe
                            break
                        }
                        val deltaX = change.positionChange().x
                        if (deltaX != 0f) {
                            totalDragX += deltaX
                            if (!didSwipe && abs(totalDragX) > touchSlop) {
                                didSwipe = true
                                longPressJob.cancel()
                                stepAccumulator = 0f
                            }
                            if (didSwipe) {
                                change.consume()
                                stepAccumulator += deltaX
                                while (abs(stepAccumulator) >= stepPx) {
                                    val dir = if (stepAccumulator > 0f) {
                                        CursorDirection.RIGHT
                                    } else {
                                        CursorDirection.LEFT
                                    }
                                    latestOnSwipeStep(dir)
                                    stepAccumulator -= if (stepAccumulator > 0f) stepPx else -stepPx
                                }
                            }
                        }
                    }

                    longPressJob.cancel()
                    isPressed = false
                    if (completedNormally && !didSwipe && !longPressed) {
                        latestOnTap()
                    }
                }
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
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = languageLabel,
                    color = palette.keySubText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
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
            modifier = Modifier.size(20.dp)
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
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
