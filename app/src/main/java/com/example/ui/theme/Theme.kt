package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LudoColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = TableNavyDeep,
    primaryContainer = TableNavyLight,
    onPrimaryContainer = SoftCreamText,
    secondary = LudoBlue,
    onSecondary = PureWhite,
    tertiary = LudoGreen,
    onTertiary = PureWhite,
    background = TableNavyDeep,
    onBackground = SoftCreamText,
    surface = TableCardSurface,
    onSurface = SoftCreamText,
    surfaceVariant = TableNavyMid,
    onSurfaceVariant = MutedBlueText,
    outline = TableCardBorder,
    error = LudoRed,
    onError = PureWhite
)

@Composable
fun LudoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LudoColorScheme,
        typography = LudoTypography,
        content = content
    )
}
