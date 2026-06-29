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

private val BentoColorScheme = darkColorScheme(
    primary = BentoHighlightBlue,
    onPrimary = BentoHighlightBlueText,
    primaryContainer = BentoHighlightBlue,
    onPrimaryContainer = BentoHighlightBlueText,
    secondary = BentoHighlightBlue,
    onSecondary = BentoHighlightBlueText,
    background = BentoBackground,
    onBackground = BentoTextPrimary,
    surface = BentoSurface,
    onSurface = BentoTextPrimary,
    surfaceVariant = BentoSurface,
    onSurfaceVariant = BentoTextSecondary,
    outline = BentoOutline,
    error = BentoAlertPeach,
    onError = BentoAlertPeachText,
    errorContainer = BentoAlertPeach,
    onErrorContainer = BentoAlertPeachText
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force Bento dark theme for authentic bento look
    dynamicColor: Boolean = false, // Disable dynamic color to enforce specific Bento colors
    content: @Composable () -> Unit,
) {
    val colorScheme = BentoColorScheme

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

