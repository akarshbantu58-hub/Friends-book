package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ActionBlue,
    onPrimary = PureWhite,
    primaryContainer = PillFieldLight,
    onPrimaryContainer = InkBlack,
    secondary = InkBlack,
    onSecondary = PureWhite,
    secondaryContainer = SoftGraySurface,
    onSecondaryContainer = InkBlack,
    tertiary = StoryMagenta,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = PillFieldLight,
    onSurfaceVariant = SecondaryGrayLight,
    outline = HairlineLight,
    outlineVariant = HairlineLight,
    error = HeartRed,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = ActionBlue,
    onPrimary = PureWhite,
    primaryContainer = PillFieldDark,
    onPrimaryContainer = PureInkWhite,
    secondary = PureInkWhite,
    onSecondary = TrueBlack,
    secondaryContainer = DarkSurface,
    onSecondaryContainer = PureInkWhite,
    tertiary = StoryMagenta,
    onTertiary = PureWhite,
    background = TrueBlack,
    onBackground = PureInkWhite,
    surface = TrueBlack,
    onSurface = PureInkWhite,
    surfaceVariant = PillFieldDark,
    onSurfaceVariant = SecondaryGrayDark,
    outline = HairlineDark,
    outlineVariant = HairlineDark,
    error = HeartRed,
    onError = PureWhite
)

val FriendsBookShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
