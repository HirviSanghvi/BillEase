package com.billease.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = BlueOnPrimary,
    primaryContainer = BlueContainer,
    onPrimaryContainer = BlueDark,
    secondary = VioletAccent,
    onSecondary = BlueOnPrimary,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = VioletAccent,
    tertiary = PendingOrange,
    onTertiary = BlueOnPrimary,
    tertiaryContainer = PendingOrangeContainer,
    onTertiaryContainer = PendingOrange,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    error = NegativeRed,
    errorContainer = NegativeRedContainer
)

@Composable
fun BillEaseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = BillEaseTypography,
        content = content
    )
}
