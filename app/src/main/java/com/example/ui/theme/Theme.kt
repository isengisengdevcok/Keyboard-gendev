package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = GendevPurplePrimaryDark,
    onPrimary = GendevPurpleOnPrimaryDark,
    primaryContainer = GendevPurpleContainerDark,
    onPrimaryContainer = GendevPurpleOnContainerDark,
    secondary = GendevSecondaryDark,
    background = GendevBackgroundDark,
    surface = GendevSurfaceDark,
    surfaceVariant = GendevSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = GendevPurplePrimaryLight,
    onPrimary = GendevPurpleOnPrimaryLight,
    primaryContainer = GendevPurpleContainerLight,
    onPrimaryContainer = GendevPurpleOnContainerLight,
    secondary = GendevSecondaryLight,
    background = GendevBackgroundLight,
    surface = GendevSurfaceLight,
    surfaceVariant = GendevSurfaceVariantLight
)

@Composable
fun GendevKeyboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
