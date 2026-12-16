package com.example.annavo.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Typography

private val LightColorScheme = lightColorScheme(
    primary = AnnavoColors.Primary,
    primaryContainer = AnnavoColors.PrimaryContainer,
    onPrimary = AnnavoColors.OnPrimary,
    onPrimaryContainer = AnnavoColors.OnPrimaryContainer,
    secondary = AnnavoColors.Secondary,
    secondaryContainer = AnnavoColors.SecondaryContainer,
    onSecondary = AnnavoColors.OnSecondary,
    onSecondaryContainer = AnnavoColors.OnSecondaryContainer,
    tertiary = AnnavoColors.Tertiary,
    tertiaryContainer = AnnavoColors.TertiaryContainer,
    onTertiary = AnnavoColors.OnTertiary,
    onTertiaryContainer = AnnavoColors.OnTertiaryContainer,
    error = AnnavoColors.Error,
    errorContainer = AnnavoColors.ErrorContainer,
    onError = AnnavoColors.OnError,
    onErrorContainer = AnnavoColors.OnErrorContainer,
    surface = AnnavoColors.Surface,
    onSurface = AnnavoColors.OnSurface,
    surfaceContainer = AnnavoColors.SurfaceContainer,
    surfaceContainerLow = AnnavoColors.SurfaceContainerLow,
    surfaceContainerHigh = AnnavoColors.SurfaceContainerHigh,
    surfaceContainerHighest = AnnavoColors.SurfaceContainerHighest,
    outline = AnnavoColors.Outline,
    outlineVariant = AnnavoColors.OutlineVariant,
    inverseSurface = AnnavoColors.InverseSurface,
    inverseOnSurface = AnnavoColors.InverseOnSurface,
    inversePrimary = AnnavoColors.InversePrimary,
    scrim = AnnavoColors.Scrim,
//    shadow = AnnavoColors.Shadow
)

private val DarkColorScheme = darkColorScheme(
    primary = AnnavoColors.Primary.copy(alpha = 0.9f),
    primaryContainer = AnnavoColors.Primary.copy(alpha = 0.3f),
    onPrimary = AnnavoColors.OnPrimary,
    onPrimaryContainer = AnnavoColors.OnPrimaryContainer,
    secondary = AnnavoColors.Secondary.copy(alpha = 0.9f),
    secondaryContainer = AnnavoColors.Secondary.copy(alpha = 0.3f),
    onSecondary = AnnavoColors.OnSecondary,
    onSecondaryContainer = AnnavoColors.OnSecondaryContainer,
    tertiary = AnnavoColors.Tertiary.copy(alpha = 0.9f),
    tertiaryContainer = AnnavoColors.Tertiary.copy(alpha = 0.3f),
    onTertiary = AnnavoColors.OnTertiary,
    onTertiaryContainer = AnnavoColors.OnTertiaryContainer,
    error = AnnavoColors.Error.copy(alpha = 0.9f),
    errorContainer = AnnavoColors.Error.copy(alpha = 0.3f),
    onError = AnnavoColors.OnError,
    onErrorContainer = AnnavoColors.OnErrorContainer,
    surface = AnnavoColors.Surface.copy(alpha = 0.95f),
    onSurface = AnnavoColors.InverseOnSurface,
    surfaceContainer = AnnavoColors.SurfaceContainerHighest,
    surfaceContainerLow = AnnavoColors.SurfaceContainerHigh,
    surfaceContainerHigh = AnnavoColors.SurfaceContainer,
    surfaceContainerHighest = AnnavoColors.SurfaceContainerLow,
    outline = AnnavoColors.OutlineVariant,
    outlineVariant = AnnavoColors.Outline,
    inverseSurface = AnnavoColors.Surface,
    inverseOnSurface = AnnavoColors.OnSurface,
    inversePrimary = AnnavoColors.Primary,
    scrim = AnnavoColors.Scrim,
//    shadow = AnnavoColors.Shadow
)

private val AppTypography = Typography(
    displayLarge = AnnavoTypography.displayLarge,
    displayMedium = AnnavoTypography.displayMedium,
    displaySmall = AnnavoTypography.displaySmall,
    headlineLarge = AnnavoTypography.headlineLarge,
    headlineMedium = AnnavoTypography.headlineMedium,
    headlineSmall = AnnavoTypography.headlineSmall,
    titleLarge = AnnavoTypography.titleLarge,
    titleMedium = AnnavoTypography.titleMedium,
    titleSmall = AnnavoTypography.titleSmall,
    bodyLarge = AnnavoTypography.bodyLarge,
    bodyMedium = AnnavoTypography.bodyMedium,
    bodySmall = AnnavoTypography.bodySmall,
    labelLarge = AnnavoTypography.labelLarge,
    labelMedium = AnnavoTypography.labelMedium,
    labelSmall = AnnavoTypography.labelSmall
)

@Composable
fun AnnavoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}