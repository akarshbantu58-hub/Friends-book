package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.StoryAmber
import com.example.ui.theme.StoryCoral
import com.example.ui.theme.StoryMagenta
import com.example.ui.theme.WordmarkFontFamily

@Immutable
data class SidebarNavItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val ItemHeight = 52.dp
private val ItemSpacing = 8.dp
private val ItemStep = 60.dp

/**
 * Floating Liquid Glass left sidebar for tablets and large screens.
 *
 * - Pins the FriendsBook identity at the top (`tablet_sidebar_brand`).
 * - Vertically centers navigation items in the available height (`tablet_sidebar_center_nav`).
 * - Animates a sliding amber-tinted pill indicator (`tablet_active_indicator`) around the
 *   vertical middle with spring-scaled icons.
 * - Falls back cleanly to a scrollable column when vertical height is constrained.
 */
@Composable
fun TabletNavigationSidebar(
    items: List<SidebarNavItem>,
    selectedId: String,
    expanded: Boolean,
    darkStyle: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    footerLabel: String? = null,
    footerSublabel: String? = null,
    isGuestFooter: Boolean = false,
    onFooterClick: (() -> Unit)? = null
) {
    val isDark = darkStyle || isDarkSurface()
    val primaryContent = if (darkStyle) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryContent = if (darkStyle) {
        Color.White.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val selectedTint = if (darkStyle) FriendsBookColors.Accent else MaterialTheme.colorScheme.primary
    val indicatorColor = if (darkStyle) {
        FriendsBookColors.Accent.copy(alpha = 0.22f)
    } else if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    } else {
        FriendsBookColors.Accent.copy(alpha = 0.16f)
    }
    val sidebarWidth = if (expanded) 236.dp else 84.dp

    val selectedIndex = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            alpha = if (darkStyle) 0.78f else 0.88f,
            shadowElevation = 10.dp,
            darkStyle = isDark,
            containerColor = if (darkStyle) {
                Color(0xFF1A1410).copy(alpha = 0.82f)
            } else if (isDark) {
                FriendsBookColors.DarkSurfaceContainerLow.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
            },
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight()
                .testTag("tablet_sidebar")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .padding(horizontal = if (expanded) 14.dp else 10.dp, vertical = 18.dp)
            ) {
                val isShortHeight = maxHeight < 460.dp

                val brandContent: @Composable () -> Unit = {
                    SidebarBrandHeader(
                        expanded = expanded,
                        color = primaryContent,
                        modifier = Modifier.testTag("tablet_sidebar_brand")
                    )
                }

                val navContent: @Composable () -> Unit = {
                    CenteredNavItems(
                        items = items,
                        selectedId = selectedId,
                        selectedIndex = selectedIndex,
                        expanded = expanded,
                        primaryContent = primaryContent,
                        secondaryContent = secondaryContent,
                        selectedTint = selectedTint,
                        indicatorColor = indicatorColor,
                        onSelect = onSelect,
                        modifier = Modifier.testTag("tablet_sidebar_center_nav")
                    )
                }

                val footerContent: @Composable () -> Unit = {
                    SidebarFooterSlot(
                        expanded = expanded,
                        label = footerLabel,
                        sublabel = footerSublabel,
                        isGuest = isGuestFooter,
                        darkStyle = isDark,
                        primaryContent = primaryContent,
                        secondaryContent = secondaryContent,
                        selectedTint = selectedTint,
                        onClick = onFooterClick
                    )
                }

                if (isShortHeight) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        brandContent()
                        navContent()
                        Spacer(Modifier.height(4.dp))
                        footerContent()
                    }
                } else {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth()) {
                        Box(
                            modifier = Modifier.align(if (expanded) Alignment.TopStart else Alignment.TopCenter)
                        ) {
                            brandContent()
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center),
                            contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center
                        ) {
                            navContent()
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(if (expanded) Alignment.BottomStart else Alignment.BottomCenter),
                            contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center
                        ) {
                            footerContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarBrandHeader(
    expanded: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val gradient = remember {
        Brush.linearGradient(listOf(StoryAmber, StoryCoral, StoryMagenta))
    }
    if (expanded) {
        Column(
            modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 3.5.dp)
                    .clip(CircleShape)
                    .background(gradient)
            )
            FriendsBookWordmark(
                fontSize = 28f,
                color = color
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(46.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(width = 1.5.dp, brush = gradient, shape = RoundedCornerShape(16.dp))
                .background(FriendsBookColors.Accent.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "FB",
                fontFamily = WordmarkFontFamily,
                fontSize = 22.sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CenteredNavItems(
    items: List<SidebarNavItem>,
    selectedId: String,
    selectedIndex: Int,
    expanded: Boolean,
    primaryContent: Color,
    secondaryContent: Color,
    selectedTint: Color,
    indicatorColor: Color,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val indicatorOffsetY by animateDpAsState(
        targetValue = ItemStep * selectedIndex,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tablet_sidebar_indicator_y"
    )

    val containerWidthModifier = if (expanded) Modifier.fillMaxWidth() else Modifier.width(60.dp)

    Box(modifier = modifier.then(containerWidthModifier)) {
        // Sliding pill indicator anchored in the vertically centered nav block
        Box(
            modifier = Modifier
                .offset(y = indicatorOffsetY)
                .then(if (expanded) Modifier.fillMaxWidth() else Modifier.width(60.dp))
                .height(ItemHeight)
                .clip(CircleShape)
                .background(indicatorColor)
                .border(
                    width = 1.dp,
                    color = selectedTint.copy(alpha = 0.22f),
                    shape = CircleShape
                )
                .testTag("tablet_active_indicator")
        )

        Column(
            modifier = containerWidthModifier,
            verticalArrangement = Arrangement.spacedBy(ItemSpacing),
            horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                val contentTint by animateColorAsState(
                    targetValue = if (isSelected) selectedTint else secondaryContent,
                    animationSpec = tween(durationMillis = 180),
                    label = "sidebar_item_tint_${item.id}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) primaryContent else secondaryContent,
                    animationSpec = tween(durationMillis = 180),
                    label = "sidebar_label_tint_${item.id}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                    label = "sidebar_icon_scale_${item.id}"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .then(if (expanded) Modifier.fillMaxWidth() else Modifier.width(60.dp))
                        .height(ItemHeight)
                        .clip(CircleShape)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = selectedTint),
                            role = Role.Tab,
                            onClick = { onSelect(item.id) }
                        )
                        .padding(horizontal = if (expanded) 16.dp else 0.dp)
                        .testTag(item.testTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = contentTint,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(iconScale)
                    )
                    if (expanded) {
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 15.sp
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarFooterSlot(
    expanded: Boolean,
    label: String?,
    sublabel: String?,
    isGuest: Boolean,
    darkStyle: Boolean,
    primaryContent: Color,
    secondaryContent: Color,
    selectedTint: Color,
    onClick: (() -> Unit)?
) {
    val pillBg = if (darkStyle) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    if (expanded) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = pillBg,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .then(clickModifier)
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
                        .background(selectedTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGuest) Icons.Outlined.PersonOutline else Icons.Outlined.Settings,
                        contentDescription = if (isGuest) "Guest mode" else "Account settings",
                        tint = selectedTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label ?: if (isGuest) "Guest mode" else "Account",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = primaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!sublabel.isNullOrBlank()) {
                        Text(
                            text = sublabel,
                            style = MaterialTheme.typography.labelSmall,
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
                .then(clickModifier)
                .testTag("tablet_sidebar_footer"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isGuest) Icons.Outlined.PersonOutline else Icons.Outlined.Settings,
                contentDescription = label ?: if (isGuest) "Guest mode" else "Account settings",
                tint = primaryContent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
