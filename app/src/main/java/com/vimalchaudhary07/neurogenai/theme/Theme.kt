package com.vimalchaudhary07.neurogenai.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = NeuroGenDarkPrimary,
    onPrimary = Color(0xFF2E1B46),
    primaryContainer = NeuroGenDarkPrimaryContainer,
    onPrimaryContainer = NeuroGenPurpleContainer,
    secondary = NeuroGenDarkSecondary,
    onSecondary = Color(0xFF003730),
    secondaryContainer = NeuroGenDarkSecondaryContainer,
    onSecondaryContainer = NeuroGenTealContainer,
    background = NeuroGenDarkBackground,
    onBackground = NeuroGenDarkOnSurface,
    surface = NeuroGenDarkSurface,
    onSurface = NeuroGenDarkOnSurface
)

private val LightColorScheme = lightColorScheme(
    primary = NeuroGenPurple,
    onPrimary = Color.White,
    primaryContainer = NeuroGenPurpleContainer,
    onPrimaryContainer = NeuroGenPurple,
    secondary = NeuroGenTeal,
    onSecondary = Color.White,
    secondaryContainer = NeuroGenTealContainer,
    onSecondaryContainer = NeuroGenTeal,
    background = NeuroGenBackground,
    onBackground = Color(0xFF1C1A20),
    surface = NeuroGenSurface,
    onSurface = Color(0xFF1C1A20)
)

@Composable
fun NeuroGenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is false by default to ensure custom therapy theme branding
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
        shapes = Shapes,
        content = content
    )
}