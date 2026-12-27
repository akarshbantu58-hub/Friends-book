package com.friendsbook.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.friendsbook.app.ui.theme.LocalLiquidGlassColors
import com.friendsbook.app.ui.theme.liquidGlassSurface

enum class NavTab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME("home_feed", "Home", Icons.Outlined.Home, Icons.Rounded.Home),
    SEARCH("explore_grid", "Search", Icons.Outlined.Search, Icons.Rounded.Search),
    CREATE("create_picker", "Create", Icons.Outlined.AddBox, Icons.Rounded.AddBox),
    REELS("reels_feed", "Reels", Icons.Outlined.Movie, Icons.Rounded.Movie),
    PROFILE("my_profile", "Profile", Icons.Outlined.Person, Icons.Rounded.Person)
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .liquidGlassSurface(shape = shape, elevation = elevation)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isPrimary: Boolean = false,
    isDestructive: Boolean = false,
    enabled: Boolean = true
) {
    val g = LocalLiquidGlassColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.7f),
        label = "btn_scale"
    )
    val tint = when {
        isDestructive -> g.danger
        isPrimary -> g.accent
        else -> null
    }
    val labelColor = if (isPrimary || isDestructive) Color.White else g.onGlassPrimary

    Row(
        modifier = modifier
            .scale(scale)
            .height(48.dp)
            .liquidGlassSurface(shape = RoundedCornerShape(999.dp), elevation = 6.dp, tintOverride = tint)
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = labelColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = labelColor.copy(alpha = if (enabled) 1f else 0.45f), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
fun LiquidGlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val g = LocalLiquidGlassColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(58.dp)
            .liquidGlassSurface(shape = RoundedCornerShape(29.dp), elevation = 12.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back", tint = g.onGlassPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
            }
            Text(title, color = g.onGlassPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun LiquidGlassBottomBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalLiquidGlassColors.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(66.dp)
            .liquidGlassSurface(shape = RoundedCornerShape(33.dp), elevation = 18.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val scale by animateFloatAsState(if (selected) 1.12f else 1f, spring(dampingRatio = 0.55f), label = "dock")
            val tint by animateColorAsState(if (selected) g.accent else g.onGlassSecondary, label = "tint")
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (selected) g.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTab(tab)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (selected) tab.selectedIcon else tab.icon, tab.label, tint = tint, modifier = Modifier.size(25.dp).scale(scale))
            }
        }
    }
}

@Composable
fun LiquidGlassTabletRail(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    onNotificationsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalLiquidGlassColors.current
    Column(
        modifier = modifier
            .padding(start = 18.dp)
            .width(74.dp)
            .liquidGlassSurface(shape = RoundedCornerShape(37.dp), elevation = 18.dp)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(if (selected) g.accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelectTab(tab) },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (selected) tab.selectedIcon else tab.icon, tab.label, tint = if (selected) g.accent else g.onGlassSecondary, modifier = Modifier.size(25.dp))
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = g.glassBorderHighlight.copy(alpha = 0.35f))
        IconButton(onClick = onNotificationsClick) { Icon(Icons.Outlined.FavoriteBorder, "Notifications", tint = g.onGlassPrimary) }
        IconButton(onClick = onMessagesClick) { Icon(Icons.Outlined.ChatBubbleOutline, "Messages", tint = g.onGlassPrimary) }
    }
}

@Composable
fun GlassStoryRing(
    username: String,
    avatarUrl: String?,
    hasUnseenStory: Boolean,
    isCurrentUser: Boolean = false,
    onClick: () -> Unit
) {
    val g = LocalLiquidGlassColors.current
    val ringBrush = remember(hasUnseenStory, g.accent) {
        if (hasUnseenStory) Brush.sweepGradient(listOf(g.accent, Color(0xFFBF5AF2), Color(0xFFFF375F), Color(0xFFFF9F0A), g.accent))
        else Brush.linearGradient(listOf(g.glassBorderHighlight, g.glassBorderShadow))
    }
    Column(modifier = Modifier.width(78.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, ringBrush, CircleShape)
                    .padding(4.dp)
            ) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape).background(g.onGlassSecondary.copy(alpha = 0.16f))
                )
            }
            if (isCurrentUser) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).size(24.dp).liquidGlassSurface(CircleShape, 4.dp, g.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, "Add Story", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(if (isCurrentUser) "Your Story" else username, color = g.onGlassPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search people, tags, places...",
    modifier: Modifier = Modifier
) {
    val g = LocalLiquidGlassColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .liquidGlassSurface(RoundedCornerShape(25.dp), 8.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, null, tint = g.onGlassSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) Text(placeholder, color = g.onGlassSecondary, fontSize = 15.sp)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = g.onGlassPrimary, fontSize = 15.sp),
                cursorBrush = SolidColor(g.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, "Clear", tint = g.onGlassSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
