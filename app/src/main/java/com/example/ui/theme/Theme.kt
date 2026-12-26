package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = FriendsBookColors.LightPrimary,
    onPrimary = FriendsBookColors.LightOnPrimary,
    primaryContainer = Color(0xFFFFDCC7),
    onPrimaryContainer = Color(0xFF331100),
    secondary = FriendsBookColors.BrandAmber,
    onSecondary = Color.White,
    secondaryContainer = FriendsBookColors.LightSurfaceContainerHigh,
    onSecondaryContainer = FriendsBookColors.LightOnSurface,
    tertiary = FriendsBookColors.Accent,
    onTertiary = Color(0xFF2B1700),
    background = FriendsBookColors.LightSurface,
    onBackground = FriendsBookColors.LightOnSurface,
    surface = FriendsBookColors.LightSurface,
    onSurface = FriendsBookColors.LightOnSurface,
    surfaceVariant = FriendsBookColors.LightSurfaceContainerHigh,
    onSurfaceVariant = FriendsBookColors.LightOnSurfaceVariant,
    surfaceContainerLowest = FriendsBookColors.LightSurfaceContainerLowest,
    surfaceContainerLow = FriendsBookColors.LightSurfaceContainerLow,
    surfaceContainer = FriendsBookColors.LightSurfaceContainer,
    surfaceContainerHigh = FriendsBookColors.LightSurfaceContainerHigh,
    surfaceContainerHighest = FriendsBookColors.LightSurfaceContainerHighest,
    outline = Color(0xFF887268),
    outlineVariant = FriendsBookColors.LightOutlineVariant,
    error = FriendsBookColors.LightError,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = FriendsBookColors.DarkPrimary,
    onPrimary = FriendsBookColors.DarkOnPrimary,
    primaryContainer = Color(0xFF562000),
    onPrimaryContainer = Color(0xFFFFDCC7),
    secondary = FriendsBookColors.Accent,
    onSecondary = Color(0xFF2B1700),
    secondaryContainer = FriendsBookColors.DarkSurfaceContainerHigh,
    onSecondaryContainer = FriendsBookColors.DarkOnSurface,
    tertiary = FriendsBookColors.Accent,
    onTertiary = Color(0xFF2B1700),
    background = FriendsBookColors.DarkSurface,
    onBackground = FriendsBookColors.DarkOnSurface,
    surface = FriendsBookColors.DarkSurface,
    onSurface = FriendsBookColors.DarkOnSurface,
    surfaceVariant = FriendsBookColors.DarkSurfaceContainerHigh,
    onSurfaceVariant = FriendsBookColors.DarkOnSurfaceVariant,
    surfaceContainerLowest = FriendsBookColors.DarkSurfaceContainerLowest,
    surfaceContainerLow = FriendsBookColors.DarkSurfaceContainerLow,
    surfaceContainer = FriendsBookColors.DarkSurfaceContainer,
    surfaceContainerHigh = FriendsBookColors.DarkSurfaceContainerHigh,
    surfaceContainerHighest = FriendsBookColors.DarkSurfaceContainerHighest,
    outline = Color(0xFFA28C81),
    outlineVariant = FriendsBookColors.DarkOutlineVariant,
    error = FriendsBookColors.DarkError,
    onError = Color(0xFF690005)
)

val FriendsBookShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FriendsBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FriendsBookTypography,
        shapes = FriendsBookShapes,
        content = content
    )
}
