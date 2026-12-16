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
    onSurfaceVariant = AnnavoColors.Outline,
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
    primary = Color(0xFFFFB59D),
    primaryContainer = Color(0xFF8C361B),
    onPrimary = Color(0xFF561F0B),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = Color(0xFFACCFAF),
    secondaryContainer = Color(0xFF2D4C30),
    onSecondary = Color(0xFF17351A),
    onSecondaryContainer = Color(0xFFC8ECCB),
    tertiary = Color(0xFFDDC57C),
    tertiaryContainer = Color(0xFF55450B),
    onTertiary = Color(0xFF3A2E00),
    onTertiaryContainer = Color(0xFFFAE295),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF1A110E),
    onSurface = Color(0xFFF1DFDA),
    onSurfaceVariant = Color(0xFFD8C2BC),
    surfaceContainer = Color(0xFF271D1A),
    surfaceContainerLow = Color(0xFF231916),
    surfaceContainerHigh = Color(0xFF322824),
    surfaceContainerHighest = Color(0xFF3D322E),
    outline = Color(0xFFA08D87),
    outlineVariant = Color(0xFF53433F),
    inverseSurface = AnnavoColors.Surface,
    inverseOnSurface = AnnavoColors.OnSurface,
    inversePrimary = AnnavoColors.Primary,
    scrim = AnnavoColors.Scrim,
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