package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Warm Champagne Amber & Espresso design tokens for FriendsBook's Liquid Glass aesthetic.
 */
object FriendsBookColors {
    val Accent = Color(0xFFF59E0B)
    val BrandAmber = Color(0xFF92400E)
    val ChampagneSoft = Color(0xFFFEF3C7)

    // Light surfaces & ink
    val LightPrimary = Color(0xFF712C00)
    val LightOnPrimary = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFFFF8F5)
    val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
    val LightSurfaceContainerLow = Color(0xFFFCF2EB)
    val LightSurfaceContainer = Color(0xFFF6ECE6)
    val LightSurfaceContainerHigh = Color(0xFFF0E6E0)
    val LightSurfaceContainerHighest = Color(0xFFEAE0DA)
    val LightOnSurface = Color(0xFF1F1B17)
    val LightOnSurfaceVariant = Color(0xFF55433A)
    val LightOutlineVariant = Color(0xFFDCC1B6)
    val LightError = Color(0xFFBA1A1A)

    // Dark surfaces & ink
    val DarkPrimary = Color(0xFFFFB693)
    val DarkOnPrimary = Color(0xFF562000)
    val DarkSurface = Color(0xFF17130F)
    val DarkSurfaceContainerLowest = Color(0xFF110D0A)
    val DarkSurfaceContainerLow = Color(0xFF1F1B17)
    val DarkSurfaceContainer = Color(0xFF26211D)
    val DarkSurfaceContainerHigh = Color(0xFF2E2925)
    val DarkSurfaceContainerHighest = Color(0xFF393430)
    val DarkOnSurface = Color(0xFFEAE1DA)
    val DarkOnSurfaceVariant = Color(0xFFDCC1B6)
    val DarkOutlineVariant = Color(0xFF55433A)
    val DarkError = Color(0xFFFFB4AB)
}

// Harmonized semantic aliases kept for compatibility across screens
val PureWhite = Color(0xFFFFFFFF)
val SoftGraySurface = FriendsBookColors.LightSurfaceContainerLow
val PillFieldLight = FriendsBookColors.LightSurfaceContainerHigh
val HairlineLight = FriendsBookColors.LightOutlineVariant
val InkBlack = FriendsBookColors.LightOnSurface
val SecondaryGrayLight = FriendsBookColors.LightOnSurfaceVariant

val TrueBlack = FriendsBookColors.DarkSurfaceContainerLowest
val DarkSurface = FriendsBookColors.DarkSurfaceContainerLow
val PillFieldDark = FriendsBookColors.DarkSurfaceContainerHigh
val HairlineDark = FriendsBookColors.DarkOutlineVariant
val PureInkWhite = FriendsBookColors.DarkOnSurface
val SecondaryGrayDark = FriendsBookColors.DarkOnSurfaceVariant

// Brand & semantic accents (warm champagne amber & espresso)
val ActionBlue = FriendsBookColors.LightPrimary
val ActionBluePressed = FriendsBookColors.BrandAmber
val HeartRed = Color(0xFFF59E0B)
val VerifiedBlue = FriendsBookColors.Accent
val SuccessGreen = Color(0xFF2E7D32)
val WarningAmber = FriendsBookColors.Accent

// Story ring gradient stops (Warm Champagne Amber -> Copper -> Espresso Amber)
val StoryAmber = FriendsBookColors.Accent
val StoryCoral = Color(0xFFD97706)
val StoryMagenta = FriendsBookColors.BrandAmber
val StoryPlum = FriendsBookColors.LightPrimary
val StorySeenLight = Color(0xFFD6C7BE)
val StorySeenDark = Color(0xFF4A403A)
val CloseFriendsGreen = Color(0xFF34A853)

// Chat bubble tokens
val DmOutgoingLight = FriendsBookColors.LightPrimary
val DmIncomingLight = FriendsBookColors.LightSurfaceContainerHigh
val DmOutgoingDark = FriendsBookColors.DarkPrimary
val DmIncomingDark = FriendsBookColors.DarkSurfaceContainerHigh
