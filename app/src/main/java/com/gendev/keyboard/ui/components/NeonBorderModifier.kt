package com.gendev.keyboard.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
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

/**
 * Draws a smooth, continuously travelling multicolor neon light around the stationary
 * rounded rectangular perimeter of any box or card using a rotated SweepGradient shader.
 * Renders a soft ambient glow halo plus a crisp luminous neon core along the edges.
 */
fun Modifier.animatedNeonBorder(
    enabled: Boolean,
    style: NeonBorderStyle = NeonBorderStyle.GOOGLE_AI,
    speed: NeonBorderSpeed = NeonBorderSpeed.NORMAL,
    cornerRadius: Dp = 24.dp,
    strokeWidth: Dp = 2.dp,
    glowAlpha: Float = 0.28f
): Modifier = composed {
    if (!enabled) return@composed this

    val argbColors = remember(style) {
        style.colorHexes.map { Color(it).toArgb() }.toIntArray()
    }
    val shaderMatrix = remember { Matrix() }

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
        val shader = SweepGradient(cx, cy, argbColors, null)
        shaderMatrix.reset()
        shaderMatrix.setRotate(angle, cx, cy)
        shader.setLocalMatrix(shaderMatrix)
        val rotatingBrush = ShaderBrush(shader)

        val coreStrokePx = strokeWidth.toPx()
        val haloStrokePx = (strokeWidth * 2.8f).toPx()
        val radiusPx = cornerRadius.toPx()

        // Soft glowing halo hugging the inner edge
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

        // Crisp luminous neon core along the rounded border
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

/**
 * Convenience overload that reads the active [NeonBorderConfig] from [LocalNeonBorderConfig].
 */
fun Modifier.appCardNeonBorder(
    cornerRadius: Dp = 24.dp,
    strokeWidth: Dp = 2.dp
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
