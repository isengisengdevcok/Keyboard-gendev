package com.gendev.keyboard.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gendev.keyboard.model.NeonBorderSpeed
import com.gendev.keyboard.model.NeonBorderStyle

@Immutable
data class NeonBorderConfig(
    val enabled: Boolean = true,
    val style: NeonBorderStyle = NeonBorderStyle.GOOGLE_AI,
    val speed: NeonBorderSpeed = NeonBorderSpeed.NORMAL
)

val LocalNeonBorderConfig = compositionLocalOf { NeonBorderConfig() }

private class CachedSweepShader(val argbColors: IntArray) {
    val matrix = Matrix()
    var lastCx = -1f
    var lastCy = -1f
    var shader: SweepGradient? = null
    var brush: ShaderBrush? = null

    fun resolveBrush(cx: Float, cy: Float, angle: Float): ShaderBrush {
        var currentShader = shader
        if (currentShader == null || cx != lastCx || cy != lastCy) {
            lastCx = cx
            lastCy = cy
            currentShader = SweepGradient(cx, cy, argbColors, null)
            shader = currentShader
            brush = ShaderBrush(currentShader)
        }
        matrix.reset()
        matrix.setRotate(angle, cx, cy)
        currentShader.setLocalMatrix(matrix)
        return brush!!
    }
}

/**
 * Full-screen adaptive neon edge frame hugging the exact outer border of the application window.
 * Uses a zero-allocation cached SweepGradient shader so 60fps animation causes zero GC pauses.
 */
@Composable
fun AppOuterNeonFrame(
    enabled: Boolean,
    style: NeonBorderStyle = NeonBorderStyle.GOOGLE_AI,
    speed: NeonBorderSpeed = NeonBorderSpeed.NORMAL,
    strokeWidth: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val view = LocalView.current
    val cachedShader = remember(style) {
        val colors = style.colorHexes.map { Color(it).toArgb() }.toIntArray()
        CachedSweepShader(colors)
    }
    val borderPath = remember { Path() }

    val infiniteTransition = rememberInfiniteTransition(label = "appOuterNeonTransition")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = speed.durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "appOuterNeonAngle"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val fallbackRadiusPx = 22.dp.toPx()
        val (tl, tr, br, bl) = resolveDisplayCornerRadii(view, fallbackRadiusPx)

        val cx = size.width / 2f
        val cy = size.height / 2f
        val rotatingBrush = cachedShader.resolveBrush(cx, cy, angle)

        val corePx = strokeWidth.toPx()
        val haloPx = (strokeWidth * 2.8f).toPx()

        // 1. Soft ambient glow hugging the outer screen edge
        drawStationaryPerimeter(
            path = borderPath,
            inset = haloPx / 2f,
            tl = tl, tr = tr, br = br, bl = bl,
            brush = rotatingBrush,
            strokePx = haloPx,
            alpha = 0.28f
        )

        // 2. Crisp bright neon core right along the outer border
        drawStationaryPerimeter(
            path = borderPath,
            inset = corePx / 2f,
            tl = tl, tr = tr, br = br, bl = bl,
            brush = rotatingBrush,
            strokePx = corePx,
            alpha = 0.98f
        )
    }
}

private fun DrawScope.drawStationaryPerimeter(
    path: Path,
    inset: Float,
    tl: Float,
    tr: Float,
    br: Float,
    bl: Float,
    brush: ShaderBrush,
    strokePx: Float,
    alpha: Float
) {
    val left = inset
    val top = inset
    val right = (size.width - inset).coerceAtLeast(left)
    val bottom = (size.height - inset).coerceAtLeast(top)
    val maxRadius = minOf(right - left, bottom - top) / 2f

    val tlR = (tl - inset).coerceIn(0f, maxRadius)
    val trR = (tr - inset).coerceIn(0f, maxRadius)
    val brR = (br - inset).coerceIn(0f, maxRadius)
    val blR = (bl - inset).coerceIn(0f, maxRadius)

    path.reset()
    path.addRoundRect(
        RoundRect(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            topLeftCornerRadius = CornerRadius(tlR, tlR),
            topRightCornerRadius = CornerRadius(trR, trR),
            bottomRightCornerRadius = CornerRadius(brR, brR),
            bottomLeftCornerRadius = CornerRadius(blR, blR)
        )
    )
    drawPath(
        path = path,
        brush = brush,
        style = Stroke(width = strokePx),
        alpha = alpha
    )
}

private data class CornerRadii(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float
)

private fun resolveDisplayCornerRadii(
    view: android.view.View,
    fallbackPx: Float
): CornerRadii {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val insets = view.rootWindowInsets
        if (insets != null) {
            val tl = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
            val tr = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius?.toFloat() ?: 0f
            val br = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.toFloat() ?: 0f
            val bl = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat() ?: 0f
            if (tl > 0f || tr > 0f || br > 0f || bl > 0f) {
                return CornerRadii(tl, tr, br, bl)
            }
        }
    }
    return CornerRadii(fallbackPx, fallbackPx, fallbackPx, fallbackPx)
}

/**
 * Draws a smooth, continuously travelling multicolor neon light around the stationary
 * rounded rectangular perimeter of a specific box (e.g. keyboard container / preview frame).
 * Uses a zero-allocation cached SweepGradient shader.
 */
fun Modifier.animatedNeonBorder(
    enabled: Boolean,
    style: NeonBorderStyle = NeonBorderStyle.GOOGLE_AI,
    speed: NeonBorderSpeed = NeonBorderSpeed.NORMAL,
    cornerRadius: Dp = 18.dp,
    strokeWidth: Dp = 2.2.dp,
    glowAlpha: Float = 0.28f
): Modifier = composed {
    if (!enabled) return@composed this

    val cachedShader = remember(style) {
        val colors = style.colorHexes.map { Color(it).toArgb() }.toIntArray()
        CachedSweepShader(colors)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "neonBorderTransition")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = speed.durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "neonSweepAngle"
    )

    drawWithContent {
        drawContent()

        if (size.width <= 0f || size.height <= 0f) return@drawWithContent

        val cx = size.width / 2f
        val cy = size.height / 2f
        val rotatingBrush = cachedShader.resolveBrush(cx, cy, angle)

        val coreStrokePx = strokeWidth.toPx()
        val haloStrokePx = (strokeWidth * 2.6f).toPx()
        val radiusPx = cornerRadius.toPx()

        val haloInset = haloStrokePx / 2f
        val haloSize = Size(
            width = (size.width - haloStrokePx).coerceAtLeast(0f),
            height = (size.height - haloStrokePx).coerceAtLeast(0f)
        )
        val haloCorner = (radiusPx - haloInset).coerceAtLeast(0f)
        drawRoundRect(
            brush = rotatingBrush,
            topLeft = Offset(haloInset, haloInset),
            size = haloSize,
            cornerRadius = CornerRadius(haloCorner, haloCorner),
            style = Stroke(width = haloStrokePx),
            alpha = glowAlpha
        )

        val coreInset = coreStrokePx / 2f
        val coreSize = Size(
            width = (size.width - coreStrokePx).coerceAtLeast(0f),
            height = (size.height - coreStrokePx).coerceAtLeast(0f)
        )
        val coreCorner = (radiusPx - coreInset).coerceAtLeast(0f)
        drawRoundRect(
            brush = rotatingBrush,
            topLeft = Offset(coreInset, coreInset),
            size = coreSize,
            cornerRadius = CornerRadius(coreCorner, coreCorner),
            style = Stroke(width = coreStrokePx),
            alpha = 0.96f
        )
    }
}

fun Modifier.appCardNeonBorder(
    cornerRadius: Dp = 18.dp,
    strokeWidth: Dp = 2.2.dp
): Modifier = composed {
    val config = LocalNeonBorderConfig.current
    animatedNeonBorder(
        enabled = config.enabled,
        style = config.style,
        speed = config.speed,
        cornerRadius = cornerRadius,
        strokeWidth = strokeWidth
    )
}
