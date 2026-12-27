package com.friendsbook.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.friendsbook.app.ui.components.LiquidGlassBottomBar
import com.friendsbook.app.ui.components.LiquidGlassTabletRail
import com.friendsbook.app.ui.components.NavTab
import com.friendsbook.app.ui.theme.LocalLiquidGlassColors

@Composable
fun FriendsBookAdaptiveShell(
    widthSizeClass: WindowWidthSizeClass,
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    onNotificationsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    showNavigation: Boolean = true,
    content: @Composable (isTablet: Boolean) -> Unit
) {
    val isTablet = widthSizeClass != WindowWidthSizeClass.Compact
    val g = LocalLiquidGlassColors.current
    Box(modifier = Modifier.fillMaxSize().background(g.canvasBackground)) {
        Box(modifier = Modifier.fillMaxSize().padding(start = if (isTablet && showNavigation) 98.dp else 0.dp)) {
            content(isTablet)
        }
        if (showNavigation) {
            if (isTablet) {
                LiquidGlassTabletRail(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    onNotificationsClick = onNotificationsClick,
                    onMessagesClick = onMessagesClick,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            } else {
                LiquidGlassBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
