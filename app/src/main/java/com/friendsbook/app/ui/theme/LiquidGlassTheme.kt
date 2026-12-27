package com.friendsbook.app.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class LiquidGlassColors(
    val glassSurfaceTop: Color,
    val glassSurfaceBottom: Color,
    val glassBorderHighlight: Color,
    val glassBorderShadow: Color,
    val glassShadowAmbient: Color,
    val accent: Color,
    val onGlassPrimary: Color,
    val onGlassSecondary: Color,
    val canvasBackground: Color,
    val danger: Color,
    val isDark: Boolean
)

val LocalLiquidGlassColors = staticCompositionLocalOf {
    LiquidGlassColors(
        glassSurfaceTop = Color(0xCCFFFFFF),
        glassSurfaceBottom = Color(0x99F2F4F8),
        glassBorderHighlight = Color(0xE6FFFFFF),
        glassBorderShadow = Color(0x33000000),
        glassShadowAmbient = Color(0x1A000000),
        accent = Color(0xFF0A84FF),
        onGlassPrimary = Color(0xFF0B0B0F),
        onGlassSecondary = Color(0xFF63636A),
        canvasBackground = Color(0xFFF5F6FA),
        danger = Color(0xFFFF3B30),
        isDark = false
    )
}

@Immutable
data class GlassPerformanceConfig(val allowHeavyBlur: Boolean, val blurRadius: Dp)

val LocalGlassPerformance = staticCompositionLocalOf { GlassPerformanceConfig(false, 0.dp) }

fun detectGlassPerformance(context: Context, userReducedBlur: Boolean = false): GlassPerformanceConfig {
    if (userReducedBlur || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return GlassPerformanceConfig(false, 0.dp)
    }
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val totalRamGb = memInfo.totalMem / (1024L * 1024L * 1024L)
    return if (am?.isLowRamDevice == true || totalRamGb <= 4L) {
        GlassPerformanceConfig(false, 0.dp)
    } else {
        GlassPerformanceConfig(true, 24.dp)
    }
}

@Composable
fun FriendsBookLiquidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = if (darkTheme) Color(0xFF3898FF) else Color(0xFF007AFF),
    reduceBlur: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val perf = remember(reduceBlur) { detectGlassPerformance(context, reduceBlur) }
    val glassColors = remember(darkTheme, accentColor, perf.allowHeavyBlur) {
        val alphaBoost = if (perf.allowHeavyBlur) 0f else 0.14f
        if (darkTheme) {
            LiquidGlassColors(
                glassSurfaceTop = Color(0xFF26262E).copy(alpha = (0.62f + alphaBoost).coerceAtMost(0.92f)),
                glassSurfaceBottom = Color(0xFF141418).copy(alpha = (0.52f + alphaBoost).coerceAtMost(0.88f)),
                glassBorderHighlight = Color.White.copy(alpha = 0.28f),
                glassBorderShadow = Color.White.copy(alpha = 0.06f),
                glassShadowAmbient = Color.Black.copy(alpha = 0.55f),
                accent = accentColor,
                onGlassPrimary = Color(0xFFF5F5F7),
                onGlassSecondary = Color(0xFFA1A1AA),
                canvasBackground = Color(0xFF050507),
                danger = Color(0xFFFF453A),
                isDark = true
            )
        } else {
            LiquidGlassColors(
                glassSurfaceTop = Color.White.copy(alpha = (0.74f + alphaBoost).coerceAtMost(0.94f)),
                glassSurfaceBottom = Color(0xFFF1F3F8).copy(alpha = (0.60f + alphaBoost).coerceAtMost(0.88f)),
                glassBorderHighlight = Color.White.copy(alpha = 0.92f),
                glassBorderShadow = Color.Black.copy(alpha = 0.08f),
                glassShadowAmbient = Color.Black.copy(alpha = 0.12f),
                accent = accentColor,
                onGlassPrimary = Color(0xFF0D0D12),
                onGlassSecondary = Color(0xFF5E5E68),
                canvasBackground = Color(0xFFF2F4F8),
                danger = Color(0xFFFF3B30),
                isDark = false
            )
        }
    }
    val materialScheme = if (darkTheme) {
        darkColorScheme(primary = accentColor, background = glassColors.canvasBackground, surface = Color(0xFF121216))
    } else {
        lightColorScheme(primary = accentColor, background = glassColors.canvasBackground, surface = Color.White)
    }
    CompositionLocalProvider(
        LocalLiquidGlassColors provides glassColors,
        LocalGlassPerformance provides perf
    ) {
        MaterialTheme(colorScheme = materialScheme, content = content)
    }
}

fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 10.dp,
    tintOverride: Color? = null,
    backdropBlurModifier: Modifier = Modifier
): Modifier = composed {
    val g = LocalLiquidGlassColors.current
    val fillBrush = if (tintOverride != null) {
        Brush.verticalGradient(listOf(tintOverride.copy(alpha = 0.86f), tintOverride.copy(alpha = 0.68f)))
    } else {
        Brush.verticalGradient(listOf(g.glassSurfaceTop, g.glassSurfaceBottom))
    }
    val specularRim = Brush.linearGradient(
        listOf(g.glassBorderHighlight, g.glassBorderShadow, g.glassBorderHighlight.copy(alpha = 0.25f))
    )
    this
        .shadow(elevation, shape, ambientColor = g.glassShadowAmbient, spotColor = g.glassShadowAmbient, clip = false)
        .clip(shape)
        .then(backdropBlurModifier)
        .background(fillBrush, shape)
        .border(1.dp, specularRim, shape)
}
