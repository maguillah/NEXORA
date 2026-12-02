package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NexoraDarkColorScheme = darkColorScheme(
    primary = NexoraCrimson,
    onPrimary = Color.White,
    primaryContainer = NexoraCrimsonDark,
    onPrimaryContainer = Color.White,
    secondary = NexoraCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = NexoraCyan,
    tertiary = NexoraGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = VelvetSurface,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = ErrorRose,
    onError = Color.White
)

private val NexoraLightColorScheme = lightColorScheme(
    primary = NexoraCrimson,
    onPrimary = Color.White,
    secondary = Color(0xFF008BA3),
    onSecondary = Color.White,
    tertiary = Color(0xFFD49200),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0xFFD5D8E5),
    error = ErrorRose,
    onError = Color.White
)

@Composable
fun NexoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NexoraDarkColorScheme else NexoraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexoraTypography,
        content = content
    )
}
