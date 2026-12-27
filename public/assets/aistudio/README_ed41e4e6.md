# FriendsBook — Apple Liquid Glass UI (60 Adaptive Kotlin Screens)

Complete **native Android Kotlin + Jetpack Compose** UI package containing **60 adaptive screens** (each supporting both **Mobile** `Compact` and **Tablet** `Medium`/`Expanded` layouts) styled with an **Apple Liquid Glass** design language.

## Contents
- `app/src/main/java/com/friendsbook/app/ui/theme/LiquidGlassTheme.kt` — Light/Dark glass tokens, specular rim borders, and 4 GB RAM adaptive blur detection.
- `app/src/main/java/com/friendsbook/app/ui/components/LiquidGlassComponents.kt` — `LiquidGlassCard`, `LiquidGlassButton`, `LiquidGlassTopBar`, `LiquidGlassBottomBar`, `LiquidGlassTabletRail`, `GlassStoryRing`, `GlassSearchBar`, `GlassProfileHeader`, `GlassFeedCard`.
- `app/src/main/java/com/friendsbook/app/ui/navigation/FriendsBookAdaptiveShell.kt` — Adaptive shell switching between mobile floating bottom dock and tablet vertically centered glass sidebar rail.
- `app/src/main/java/com/friendsbook/app/ui/navigation/FriendsBookRoutes.kt` — All 60 screen route constants.
- `app/src/main/java/com/friendsbook/app/ui/screens/` — 60 adaptive Jetpack Compose screens organized by feature module (`01` Welcome through `60` Delete Account).

## Using with Google AI Studio & Android Studio
1. **Google AI Studio (Build Mode -> Android)**: You can push this folder to a GitHub repository and use **Add files (+) -> Import from GitHub** in Google AI Studio Build mode, or paste individual screen files / `FriendsBookRoutes.kt` alongside your Firebase prompts.
2. **Android Studio**: Open the folder, add your own `app/google-services.json`, sync Gradle, and wire each screen's lambda callbacks directly to your existing Firebase `AuthViewModel` and `Firestore` repositories.
