package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FriendsBookSpacing {
    val GutterXs = 4.dp
    val GutterSm = 8.dp
    val GutterMd = 12.dp
    val GutterLg = 16.dp
    val GutterXl = 24.dp
    val Section = 32.dp
    val PageMargin = 16.dp
}

object FriendsBookRadius {
    val Sm = RoundedCornerShape(8.dp)
    val Default = RoundedCornerShape(12.dp)
    val Md = RoundedCornerShape(16.dp)
    val Lg = RoundedCornerShape(20.dp)
    val Xl = RoundedCornerShape(28.dp)
    val Full = CircleShape
}

object FriendsBookMotion {
    const val StateChangeMs = 140
    const val DockSpringMs = 320
    const val LikeBurstMs = 420
    const val SurfaceEnterMs = 260
    const val SurfaceExitMs = 180
    val StateChangeEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val DockSpringEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val LikeBurstEasing = CubicBezierEasing(0.17f, 0.89f, 0.32f, 1.28f)
    val SurfaceEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val SurfaceExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
}

@Immutable
data class FriendsBookExtended(
    val isDark: Boolean,
    val accent: Color = FriendsBookColors.Accent,
    val brandAmber: Color = FriendsBookColors.BrandAmber,
    val text: FriendsBookTextTokens = FriendsBookTextTokens()
)

val LocalFriendsBook = staticCompositionLocalOf { FriendsBookExtended(isDark = false) }

val FriendsBookLightColorScheme = lightColorScheme(
    primary = FriendsBookColors.LightPrimary,
    onPrimary = FriendsBookColors.LightOnPrimary,
    primaryContainer = FriendsBookColors.LightPrimaryContainer,
    onPrimaryContainer = FriendsBookColors.LightOnPrimaryContainer,
    secondary = FriendsBookColors.LightSecondary,
    onSecondary = FriendsBookColors.LightOnSecondary,
    secondaryContainer = FriendsBookColors.LightSecondaryContainer,
    onSecondaryContainer = FriendsBookColors.LightOnSecondaryContainer,
    tertiary = FriendsBookColors.LightTertiary,
    onTertiary = FriendsBookColors.LightOnTertiary,
    tertiaryContainer = FriendsBookColors.LightTertiaryContainer,
    onTertiaryContainer = FriendsBookColors.LightOnTertiaryContainer,
    error = FriendsBookColors.LightError,
    onError = FriendsBookColors.LightOnError,
    errorContainer = FriendsBookColors.LightErrorContainer,
    onErrorContainer = FriendsBookColors.LightOnErrorContainer,
    background = FriendsBookColors.LightBackground,
    onBackground = FriendsBookColors.LightOnBackground,
    surface = FriendsBookColors.LightSurface,
    surfaceDim = FriendsBookColors.LightSurfaceDim,
    surfaceBright = FriendsBookColors.LightSurfaceBright,
    surfaceContainerLowest = FriendsBookColors.LightSurfaceContainerLowest,
    surfaceContainerLow = FriendsBookColors.LightSurfaceContainerLow,
    surfaceContainer = FriendsBookColors.LightSurfaceContainer,
    surfaceContainerHigh = FriendsBookColors.LightSurfaceContainerHigh,
    surfaceContainerHighest = FriendsBookColors.LightSurfaceContainerHighest,
    onSurface = FriendsBookColors.LightOnSurface,
    surfaceVariant = FriendsBookColors.LightSurfaceVariant,
    onSurfaceVariant = FriendsBookColors.LightOnSurfaceVariant,
    outline = FriendsBookColors.LightOutline,
    outlineVariant = FriendsBookColors.LightOutlineVariant,
    inverseSurface = FriendsBookColors.LightInverseSurface,
    inverseOnSurface = FriendsBookColors.LightInverseOnSurface,
    inversePrimary = FriendsBookColors.LightInversePrimary,
    scrim = FriendsBookColors.LightScrim
)

val FriendsBookDarkColorScheme = darkColorScheme(
    primary = FriendsBookColors.DarkPrimary,
    onPrimary = FriendsBookColors.DarkOnPrimary,
    primaryContainer = FriendsBookColors.DarkPrimaryContainer,
    onPrimaryContainer = FriendsBookColors.DarkOnPrimaryContainer,
    secondary = FriendsBookColors.DarkSecondary,
    onSecondary = FriendsBookColors.DarkOnSecondary,
    secondaryContainer = FriendsBookColors.DarkSecondaryContainer,
    onSecondaryContainer = FriendsBookColors.DarkOnSecondaryContainer,
    tertiary = FriendsBookColors.DarkTertiary,
    onTertiary = FriendsBookColors.DarkOnTertiary,
    tertiaryContainer = FriendsBookColors.DarkTertiaryContainer,
    onTertiaryContainer = FriendsBookColors.DarkOnTertiaryContainer,
    error = FriendsBookColors.DarkError,
    onError = FriendsBookColors.DarkOnError,
    errorContainer = FriendsBookColors.DarkErrorContainer,
    onErrorContainer = FriendsBookColors.DarkOnErrorContainer,
    background = FriendsBookColors.DarkBackground,
    onBackground = FriendsBookColors.DarkOnBackground,
    surface = FriendsBookColors.DarkSurface,
    surfaceDim = FriendsBookColors.DarkSurfaceDim,
    surfaceBright = FriendsBookColors.DarkSurfaceBright,
    surfaceContainerLowest = FriendsBookColors.DarkSurfaceContainerLowest,
    surfaceContainerLow = FriendsBookColors.DarkSurfaceContainerLow,
    surfaceContainer = FriendsBookColors.DarkSurfaceContainer,
    surfaceContainerHigh = FriendsBookColors.DarkSurfaceContainerHigh,
    surfaceContainerHighest = FriendsBookColors.DarkSurfaceContainerHighest,
    onSurface = FriendsBookColors.DarkOnSurface,
    surfaceVariant = FriendsBookColors.DarkSurfaceVariant,
    onSurfaceVariant = FriendsBookColors.DarkOnSurfaceVariant,
    outline = FriendsBookColors.DarkOutline,
    outlineVariant = FriendsBookColors.DarkOutlineVariant,
    inverseSurface = FriendsBookColors.DarkInverseSurface,
    inverseOnSurface = FriendsBookColors.DarkInverseOnSurface,
    inversePrimary = FriendsBookColors.DarkInversePrimary,
    scrim = FriendsBookColors.DarkScrim
)

val FriendsBookShapes = Shapes(
    small = FriendsBookRadius.Sm,
    medium = FriendsBookRadius.Md,
    large = FriendsBookRadius.Lg,
    extraLarge = FriendsBookRadius.Xl
)

@Composable
fun FriendsBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extended = FriendsBookExtended(isDark = darkTheme)
    CompositionLocalProvider(LocalFriendsBook provides extended) {
        MaterialTheme(
            colorScheme = if (darkTheme) FriendsBookDarkColorScheme else FriendsBookLightColorScheme,
            shapes = FriendsBookShapes,
            typography = FriendsBookMaterialTypography,
            content = content
        )
    }
}
