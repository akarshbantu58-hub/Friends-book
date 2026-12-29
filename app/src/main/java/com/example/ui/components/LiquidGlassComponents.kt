package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookMotion
import com.example.ui.theme.FriendsBookRadius
import com.example.ui.theme.FriendsBookSpacing
import com.example.ui.theme.LocalFriendsBook
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Automatically disables live RenderEffect backdrop blur on <= 4.5 GB RAM or pre-Android 12 devices,
 * falling back to elevated translucent glass fills to preserve 60fps.
 */
@Composable
fun rememberBlurEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@remember false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@remember false
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        !am.isLowRamDevice && totalRamGb > 4.5
    }
}

@Composable
fun isDarkSurface(): Boolean = LocalFriendsBook.current.isDark

@Composable
fun LiquidGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = FriendsBookRadius.Lg,
    hazeState: HazeState? = null,
    blurRadius: Dp = 24.dp,
    lightBaseColor: Color = FriendsBookColors.LightSurfaceContainerLowest,
    lightAlpha: Float = 0.75f,
    darkBaseColor: Color = FriendsBookColors.DarkSurfaceContainerHigh,
    darkAlpha: Float = 0.75f,
    lightBorderAlpha: Float = 0.45f,
    darkBorderAlpha: Float = 0.35f,
    shadowElevation: Dp = 6.dp,
    forceDark: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = forceDark || LocalFriendsBook.current.isDark
    val blurEnabled = rememberBlurEnabled()
    val baseColor = if (isDark) darkBaseColor else lightBaseColor
    val rawAlpha = if (isDark) darkAlpha else lightAlpha
    val effectiveAlpha = if (blurEnabled && hazeState != null) {
        rawAlpha
    } else {
        (rawAlpha + 0.14f).coerceAtMost(0.94f)
    }
    val borderColor = if (isDark) {
        FriendsBookColors.DarkOutlineVariant.copy(alpha = darkBorderAlpha)
    } else {
        FriendsBookColors.LightOutlineVariant.copy(alpha = lightBorderAlpha)
    }

    val glassModifier = if (blurEnabled && hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = baseColor,
                tint = HazeTint(baseColor.copy(alpha = effectiveAlpha)),
                blurRadius = blurRadius,
                noiseFactor = 0f
            )
        )
    } else {
        Modifier.background(baseColor.copy(alpha = effectiveAlpha))
    }

    Box(
        modifier = modifier
            .shadow(elevation = shadowElevation, shape = shape, clip = false)
            .clip(shape)
            .then(glassModifier)
            .border(BorderStroke(1.dp, borderColor), shape),
        content = content
    )
}

@Composable
fun AdaptiveDiagonalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.surfaceContainerLow,
                        colors.surface,
                        colors.surfaceContainer
                    )
                )
            ),
        content = content
    )
}

@Composable
fun DeveloperCreditBadge(
    modifier: Modifier = Modifier,
    label: String = "Developed by Akarsh",
    hazeState: HazeState? = null
) {
    val fb = LocalFriendsBook.current
    LiquidGlassContainer(
        modifier = modifier,
        shape = CircleShape,
        hazeState = hazeState,
        blurRadius = 20.dp,
        lightAlpha = 0.80f,
        darkAlpha = 0.78f,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = FriendsBookColors.Accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = fb.text.labelSm,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

enum class TabletNavDestination(
    val label: String,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector,
    val testTag: String
) {
    Home("Home", Icons.Outlined.Home, Icons.Filled.Home, "nav_home"),
    Search("Explore", Icons.Outlined.Search, Icons.Filled.Search, "nav_explore"),
    Reels("Reels", Icons.Outlined.SmartDisplay, Icons.Filled.SmartDisplay, "nav_reels"),
    Messages("Messages", Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble, "nav_messages"),
    Profile("Profile", Icons.Outlined.Person, Icons.Filled.Person, "nav_profile")
}

private val ExpandedItemHeight = 52.dp
private val ExpandedItemSpacing = 8.dp
private val ExpandedItemStep = 60.dp

@Composable
fun TabletLiquidGlassSidebar(
    selected: TabletNavDestination,
    onSelect: (TabletNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    expanded: Boolean = false,
    darkStyle: Boolean = false,
    messagesBadgeCount: Int = 0,
    footerLabel: String? = null,
    footerSublabel: String? = null,
    isGuestFooter: Boolean = false,
    onFooterClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    val isDark = darkStyle || fb.isDark
    val selectedIndex = TabletNavDestination.entries.indexOf(selected).coerceAtLeast(0)
    val sidebarWidth = if (expanded) 224.dp else 80.dp
    val activeTint = if (darkStyle) FriendsBookColors.Accent else colors.primary
    val activeBg = if (isDark) {
        activeTint.copy(alpha = 0.18f)
    } else {
        activeTint.copy(alpha = 0.12f)
    }
    val primaryContent = if (darkStyle) FriendsBookColors.DarkOnSurface else colors.onSurface
    val secondaryContent = if (darkStyle) FriendsBookColors.DarkOnSurfaceVariant else colors.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = FriendsBookSpacing.GutterMd, top = FriendsBookSpacing.GutterMd, bottom = FriendsBookSpacing.GutterMd, end = FriendsBookSpacing.GutterXs)
    ) {
        LiquidGlassContainer(
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight()
                .testTag("tablet_sidebar"),
            shape = FriendsBookRadius.Xl,
            hazeState = hazeState,
            blurRadius = 32.dp,
            lightBaseColor = FriendsBookColors.LightSurfaceContainerLowest,
            lightAlpha = 0.78f,
            darkBaseColor = FriendsBookColors.DarkSurfaceContainerHigh,
            darkAlpha = 0.80f,
            lightBorderAlpha = 0.50f,
            darkBorderAlpha = 0.40f,
            shadowElevation = 16.dp,
            forceDark = darkStyle
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (expanded) FriendsBookSpacing.GutterMd else FriendsBookSpacing.GutterSm, vertical = FriendsBookSpacing.GutterLg)
            ) {
                val isShortHeight = maxHeight < 460.dp

                val brandEmblem: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = if (expanded) 6.dp else 0.dp)
                            .testTag("tablet_sidebar_brand"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .shadow(2.dp, CircleShape)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(FriendsBookColors.BrandAmber, FriendsBookColors.Accent)
                                    )
                                )
                                .semantics { contentDescription = "FriendsBook" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = FriendsBookColors.LightOnPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (expanded) {
                            Text(
                                text = "FriendsBook",
                                style = fb.text.headlineMd,
                                color = primaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val centerNav: @Composable () -> Unit = {
                    if (expanded) {
                        val indicatorOffsetY by animateDpAsState(
                            targetValue = ExpandedItemStep * selectedIndex,
                            animationSpec = tween(FriendsBookMotion.DockSpringMs, easing = FriendsBookMotion.DockSpringEasing),
                            label = "sidebar_indicator_y"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tablet_sidebar_center_nav")
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(y = indicatorOffsetY)
                                    .fillMaxWidth()
                                    .height(ExpandedItemHeight)
                                    .clip(FriendsBookRadius.Lg)
                                    .background(activeBg)
                                    .border(1.dp, activeTint.copy(alpha = 0.24f), FriendsBookRadius.Lg)
                                    .testTag("tablet_active_indicator")
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(ExpandedItemSpacing)
                            ) {
                                TabletNavDestination.entries.forEach { destination ->
                                    val isSelected = destination == selected
                                    val tint by animateColorAsState(
                                        targetValue = if (isSelected) activeTint else secondaryContent,
                                        animationSpec = tween(FriendsBookMotion.StateChangeMs, easing = FriendsBookMotion.StateChangeEasing),
                                        label = "sidebar_tint_${destination.name}"
                                    )
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.08f else 1f,
                                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
                                        label = "sidebar_scale_${destination.name}"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(ExpandedItemHeight)
                                            .clip(FriendsBookRadius.Lg)
                                            .semantics { this.selected = isSelected }
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(color = activeTint),
                                                role = Role.Tab
                                            ) { onSelect(destination) }
                                            .padding(horizontal = 14.dp)
                                            .testTag(destination.testTag),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box {
                                            Icon(
                                                imageVector = if (isSelected) destination.filledIcon else destination.outlinedIcon,
                                                contentDescription = destination.label,
                                                tint = tint,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .scale(iconScale)
                                            )
                                            if (destination == TabletNavDestination.Messages && messagesBadgeCount > 0) {
                                                Surface(
                                                    color = FriendsBookColors.Accent,
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 6.dp, y = (-5).dp)
                                                        .size(16.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = messagesBadgeCount.coerceAtMost(9).toString(),
                                                            color = Color(0xFF2B1700),
                                                            style = fb.text.labelSm,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = destination.label,
                                            style = fb.text.labelLg.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) primaryContent else secondaryContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val compactStep = 64.dp
                        val indicatorOffsetY by animateDpAsState(
                            targetValue = compactStep * selectedIndex,
                            animationSpec = tween(FriendsBookMotion.DockSpringMs, easing = FriendsBookMotion.DockSpringEasing),
                            label = "compact_sidebar_indicator_y"
                        )
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .testTag("tablet_sidebar_center_nav")
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(y = indicatorOffsetY)
                                    .size(width = 56.dp, height = 56.dp)
                                    .clip(FriendsBookRadius.Lg)
                                    .background(activeBg)
                                    .border(1.dp, activeTint.copy(alpha = 0.22f), FriendsBookRadius.Lg)
                                    .testTag("tablet_active_indicator")
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                TabletNavDestination.entries.forEach { destination ->
                                    val isSelected = destination == selected
                                    val tint = if (isSelected) activeTint else secondaryContent
                                    Column(
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 56.dp)
                                            .clip(FriendsBookRadius.Lg)
                                            .semantics { this.selected = isSelected }
                                            .clickable(role = Role.Tab) { onSelect(destination) }
                                            .padding(vertical = 6.dp)
                                            .testTag(destination.testTag),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box {
                                            Icon(
                                                imageVector = if (isSelected) destination.filledIcon else destination.outlinedIcon,
                                                contentDescription = destination.label,
                                                tint = tint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            if (destination == TabletNavDestination.Messages && messagesBadgeCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 3.dp, y = (-2).dp)
                                                        .clip(CircleShape)
                                                        .background(FriendsBookColors.Accent)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = destination.label,
                                            style = fb.text.labelSm,
                                            color = tint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val footerSlot: @Composable () -> Unit = {
                    val pillBg = if (isDark) {
                        FriendsBookColors.DarkSurfaceContainerHighest.copy(alpha = 0.65f)
                    } else {
                        FriendsBookColors.LightSurfaceContainerHigh.copy(alpha = 0.80f)
                    }
                    val clickMod = if (onFooterClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onFooterClick)
                    } else {
                        Modifier
                    }
                    if (expanded) {
                        Surface(
                            shape = FriendsBookRadius.Lg,
                            color = pillBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(FriendsBookRadius.Lg)
                                .then(clickMod)
                                .testTag("tablet_sidebar_footer")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(activeTint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isGuestFooter) Icons.Outlined.PersonOutline else Icons.Outlined.Settings,
                                        contentDescription = if (isGuestFooter) "Guest mode" else "Account settings",
                                        tint = activeTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = footerLabel ?: if (isGuestFooter) "Guest mode" else "Account",
                                        style = fb.text.labelLg,
                                        color = primaryContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!footerSublabel.isNullOrBlank()) {
                                        Text(
                                            text = footerSublabel,
                                            style = fb.text.labelSm,
                                            color = secondaryContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .then(clickMod)
                                .testTag("tablet_sidebar_footer"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isGuestFooter) Icons.Outlined.PersonOutline else Icons.Outlined.Settings,
                                contentDescription = footerLabel ?: if (isGuestFooter) "Guest mode" else "Account settings",
                                tint = primaryContent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (isShortHeight) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        brandEmblem()
                        centerNav()
                        footerSlot()
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.align(if (expanded) Alignment.TopStart else Alignment.TopCenter)) {
                            brandEmblem()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center),
                            contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center
                        ) {
                            centerNav()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(if (expanded) Alignment.BottomStart else Alignment.BottomCenter),
                            contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center
                        ) {
                            footerSlot()
                        }
                    }
                }
            }
        }
    }
}
