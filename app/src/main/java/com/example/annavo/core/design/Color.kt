package com.example.annavo.core.design

import androidx.compose.ui.graphics.Color

object AnnavoColors {
    // Primary - Warm terracotta/earth tones
    val Primary = Color(0xFFC85C3C)
    val PrimaryContainer = Color(0xFFFFDBCC)
    val OnPrimary = Color.White
    val OnPrimaryContainer = Color(0xFF4A1E12)

    // Secondary - Sage green
    val Secondary = Color(0xFF6B8E5E)
    val SecondaryContainer = Color(0xFFE8F0E3)
    val OnSecondary = Color.White
    val OnSecondaryContainer = Color(0xFF243B1A)

    // Tertiary - Warm amber
    val Tertiary = Color(0xFFD4A843)
    val TertiaryContainer = Color(0xFFFFF0D9)
    val OnTertiary = Color(0xFF3D2B00)
    val OnTertiaryContainer = Color(0xFF3D2B00)

    // Error
    val Error = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnError = Color.White
    val OnErrorContainer = Color(0xFF410002)

    // Surface
    val Surface = Color(0xFFFFFBFE)
    val OnSurface = Color(0xFF1D1C1B)
    val SurfaceContainer = Color(0xFFF3EDEA)
    val SurfaceContainerLow = Color(0xFFF9F2EE)
    val SurfaceContainerHigh = Color(0xFFE8E1DD)
    val SurfaceContainerHighest = Color(0xFFDCD5D1)

    // Outline
    val Outline = Color(0xFF7D7571)
    val OutlineVariant = Color(0xFFCBC1BC)

    // Inverse
    val InverseSurface = Color(0xFF322F2E)
    val InverseOnSurface = Color(0xFFF5EFEB)
    val InversePrimary = Color(0xFFFFB4A0)

    // Scrim
    val Scrim = Color(0xFF000000)

    // Shadow
    val Shadow = Color(0xFF000000)

    // Custom semantic colors for cooking app
    val CookingTimer = Color(0xFFE86C00)
    val NutritionProtein = Color(0xFFC85C3C)
    val NutritionCarbs = Color(0xFFD4A843)
    val NutritionFat = Color(0xFF6B8E5E)
    val NutritionFiber = Color(0xFF8B6B4A)
    val PantryFull = Color(0xFF6B8E5E)
    val PantryLow = Color(0xFFE86C00)
    val PantryEmpty = Color(0xFFBA1A1A)
}

object ColorPalette {
    val primary = AnnavoColors.Primary
    val primaryContainer = AnnavoColors.PrimaryContainer
    val onPrimary = AnnavoColors.OnPrimary
    val onPrimaryContainer = AnnavoColors.OnPrimaryContainer
    val secondary = AnnavoColors.Secondary
    val secondaryContainer = AnnavoColors.SecondaryContainer
    val onSecondary = AnnavoColors.OnSecondary
    val onSecondaryContainer = AnnavoColors.OnSecondaryContainer
    val tertiary = AnnavoColors.Tertiary
    val tertiaryContainer = AnnavoColors.TertiaryContainer
    val onTertiary = AnnavoColors.OnTertiary
    val onTertiaryContainer = AnnavoColors.OnTertiaryContainer
    val error = AnnavoColors.Error
    val errorContainer = AnnavoColors.ErrorContainer
    val onError = AnnavoColors.OnError
    val onErrorContainer = AnnavoColors.OnErrorContainer
    val warning = AnnavoColors.CookingTimer
    val surface = AnnavoColors.Surface
    val onSurface = AnnavoColors.OnSurface
    val onSurfaceVariant = AnnavoColors.Outline
    val surfaceContainer = AnnavoColors.SurfaceContainer
    val surfaceContainerLow = AnnavoColors.SurfaceContainerLow
    val surfaceContainerHigh = AnnavoColors.SurfaceContainerHigh
    val surfaceContainerHighest = AnnavoColors.SurfaceContainerHighest
    val outline = AnnavoColors.Outline
    val outlineVariant = AnnavoColors.OutlineVariant
}