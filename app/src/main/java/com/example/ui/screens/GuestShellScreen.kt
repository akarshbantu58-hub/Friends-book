package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppPreferences
import com.example.data.ThemeMode
import com.example.ui.components.FriendsBookWordmark
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.TabletLiquidGlassSidebar
import com.example.ui.components.TabletNavDestination
import com.example.ui.components.isDarkSurface
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookTheme
import com.example.ui.theme.StoryAmber
import com.example.ui.theme.StoryCoral
import com.example.ui.theme.StoryMagenta
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private enum class GuestTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE("Explore", Icons.Filled.Search, Icons.Outlined.Search, "nav_explore"),
    CREATE("Create", Icons.Outlined.AddBox, Icons.Outlined.AddBox, "nav_create"),
    REELS("Reels", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_reels"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile")
}

private enum class GuestOverlay {
    NONE,
    CREATE,
    NOTIFICATIONS,
    MESSAGES
}

/**
 * Local-only Guest Mode shell that lets users explore the FriendsBook layout
 * without invoking Firebase Anonymous Auth or querying protected Firestore collections.
 */
@Composable
fun GuestShellScreen(
    preferences: AppPreferences,
    firebaseConfigured: Boolean = true,
    onRequestSignIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val themeModeFlow = remember(preferences) {
        preferences.themeMode.catch { emit(ThemeMode.SYSTEM) }
    }
    val searchHistoryFlow = remember(preferences) {
        preferences.searchHistory.catch { emit(emptyList()) }
    }
    val themeMode by themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val searchHistory by searchHistoryFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var currentTab by remember { mutableStateOf(GuestTab.HOME) }
    var overlay by remember { mutableStateOf(GuestOverlay.NONE) }

    BackHandler(enabled = overlay != GuestOverlay.NONE || currentTab != GuestTab.HOME) {
        if (overlay != GuestOverlay.NONE) {
            overlay = GuestOverlay.NONE
        } else {
            currentTab = GuestTab.HOME
        }
    }

    FriendsBookTheme(darkTheme = isDark) {
        val isReelsDarkMode = overlay == GuestOverlay.NONE && currentTab == GuestTab.REELS

        Scaffold(
            containerColor = if (isReelsDarkMode) Color.Black else MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val useSidebar = maxWidth >= 600.dp
                val expandedSidebar = maxWidth >= 840.dp
                val activeDestination = when (currentTab) {
                    GuestTab.HOME -> TabletNavDestination.Home
                    GuestTab.EXPLORE -> TabletNavDestination.Search
                    GuestTab.CREATE -> TabletNavDestination.Create
                    GuestTab.REELS -> TabletNavDestination.Reels
                    GuestTab.PROFILE -> TabletNavDestination.Profile
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useSidebar && overlay == GuestOverlay.NONE) {
                        TabletLiquidGlassSidebar(
                            selected = activeDestination,
                            expanded = expandedSidebar,
                            darkStyle = isReelsDarkMode,
                            footerLabel = "Guest mode",
                            footerSublabel = if (firebaseConfigured) "Tap to sign in" else "Local preview",
                            isGuestFooter = true,
                            onFooterClick = if (firebaseConfigured) onRequestSignIn else null,
                            onSelect = { dest ->
                                when (dest) {
                                    TabletNavDestination.Home -> currentTab = GuestTab.HOME
                                    TabletNavDestination.Search -> currentTab = GuestTab.EXPLORE
                                    TabletNavDestination.Create -> overlay = GuestOverlay.CREATE
                                    TabletNavDestination.Reels -> currentTab = GuestTab.REELS
                                    TabletNavDestination.Profile -> currentTab = GuestTab.PROFILE
                                }
                            }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        when (overlay) {
                            GuestOverlay.CREATE -> GuestSignInPromptOverlay(
                                title = "Create & share",
                                message = "Sign in with your Friends Account to publish posts, stories, and reels and save drafts.",
                                icon = Icons.Outlined.PhotoCamera,
                                firebaseConfigured = firebaseConfigured,
                                onBack = { overlay = GuestOverlay.NONE },
                                onSignIn = onRequestSignIn
                            )
                            GuestOverlay.NOTIFICATIONS -> GuestSignInPromptOverlay(
                                title = "Notifications",
                                message = "Sign in with your Friends Account to see likes, comments, follow requests, and mentions.",
                                icon = Icons.Outlined.FavoriteBorder,
                                firebaseConfigured = firebaseConfigured,
                                onBack = { overlay = GuestOverlay.NONE },
                                onSignIn = onRequestSignIn
                            )
                            GuestOverlay.MESSAGES -> GuestSignInPromptOverlay(
                                title = "Direct messages",
                                message = "Sign in with your Friends Account to start private conversations, share notes, and sync chats in real time.",
                                icon = Icons.AutoMirrored.Outlined.Chat,
                                firebaseConfigured = firebaseConfigured,
                                onBack = { overlay = GuestOverlay.NONE },
                                onSignIn = onRequestSignIn
                            )
                            GuestOverlay.NONE -> {
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    },
                                    label = "guest_tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        GuestTab.HOME -> GuestHomeContent(
                                            firebaseConfigured = firebaseConfigured,
                                            onOpenNotifications = { overlay = GuestOverlay.NOTIFICATIONS },
                                            onOpenMessages = { overlay = GuestOverlay.MESSAGES },
                                            onOpenExplore = { currentTab = GuestTab.EXPLORE },
                                            onOpenReels = { currentTab = GuestTab.REELS },
                                            onRequestSignIn = onRequestSignIn
                                        )
                                        GuestTab.EXPLORE -> GuestExploreContent(
                                            searchHistory = searchHistory,
                                            firebaseConfigured = firebaseConfigured,
                                            onAddSearch = { query ->
                                                scope.launch { preferences.addSearchQuery(query) }
                                            },
                                            onClearHistory = {
                                                scope.launch { preferences.clearSearchHistory() }
                                            },
                                            onRequestSignIn = onRequestSignIn
                                        )
                                        GuestTab.REELS -> GuestReelsContent(
                                            firebaseConfigured = firebaseConfigured,
                                            onRequestSignIn = onRequestSignIn
                                        )
                                        GuestTab.PROFILE -> GuestProfileContent(
                                            themeMode = themeMode,
                                            firebaseConfigured = firebaseConfigured,
                                            onSelectTheme = { mode ->
                                                scope.launch { preferences.setThemeMode(mode) }
                                            },
                                            onRequestSignIn = onRequestSignIn
                                        )
                                        GuestTab.CREATE -> Unit
                                    }
                                }
                            }
                        }

                        if (!useSidebar && overlay == GuestOverlay.NONE) {
                            GuestBottomBar(
                                currentTab = currentTab,
                                darkStyle = isReelsDarkMode,
                                onSelectTab = { tab ->
                                    if (tab == GuestTab.CREATE) overlay = GuestOverlay.CREATE
                                    else currentTab = tab
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestHomeContent(
    firebaseConfigured: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenReels: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FriendsBookWordmark(fontSize = 30f)
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.testTag("guest_mode_badge")
            ) {
                Text(
                    text = "Guest mode",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("guest_notifications_button")) {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = "Notifications"
                )
            }
            IconButton(onClick = onOpenMessages, modifier = Modifier.testTag("guest_messages_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                    contentDescription = "Messages"
                )
            }
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val heroRes = R.drawable.img_auth_hero_1798127335645
                val previewPainter = if (LocalInspectionMode.current) painterResource(heroRes) else null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    AsyncImage(
                        model = heroRes,
                        contentDescription = "FriendsBook preview",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Browsing as Guest",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Live feed posts, stories, and direct messages require a Friends Account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            item {
                LiquidGlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    lightAlpha = 0.86f,
                    darkAlpha = 0.86f,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Sign in to unlock your feed",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = if (firebaseConfigured) {
                                "Guest mode stays on this device with no account required. Log in with your Friends Account email anytime to load posts, follow friends, like, comment, and message."
                            } else {
                                "This build does not include Firebase configuration yet. You can preview the app layout and appearance settings in guest mode."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (firebaseConfigured) {
                            Button(
                                onClick = onRequestSignIn,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("guest_home_sign_in_button")
                            ) {
                                Text(
                                    text = "Log in with Friends Account",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenExplore,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Explore")
                    }
                    OutlinedButton(
                        onClick = onOpenReels,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reels")
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestExploreContent(
    searchHistory: List<String>,
    firebaseConfigured: Boolean,
    onAddSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Save a local search term") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .testTag("guest_search_input")
            )
            Button(
                onClick = {
                    if (query.isNotBlank()) {
                        onAddSearch(query)
                        query = ""
                    }
                },
                enabled = query.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Save")
            }
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (searchHistory.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent searches (on this device)",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearHistory) {
                            Text("Clear", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                items(searchHistory, key = { it }) { term ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { query = term }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(term, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                LiquidGlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    lightAlpha = 0.86f,
                    darkAlpha = 0.86f,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Sign in to explore live posts",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Live search across FriendsBook creators, hashtags, and posts requires a Friends Account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (firebaseConfigured) {
                            Button(
                                onClick = onRequestSignIn,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Log in with Friends Account")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestReelsContent(
    firebaseConfigured: Boolean,
    onRequestSignIn: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(StoryAmber, StoryCoral, StoryMagenta)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.VideoLibrary,
                    contentDescription = "Reels",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "Reels",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = "Log in with your Friends Account to watch, like, comment on, and share live vertical reels.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            if (firebaseConfigured) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onRequestSignIn,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FriendsBookColors.Accent,
                        contentColor = Color(0xFF2B1700)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Log in with Friends Account",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestProfileContent(
    themeMode: ThemeMode,
    firebaseConfigured: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onRequestSignIn: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "guest",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Local",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(StoryAmber, StoryCoral, StoryMagenta)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = "Guest avatar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        GuestStatItem("0", "Posts")
                        GuestStatItem("0", "Followers")
                        GuestStatItem("0", "Following")
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Guest",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "You are browsing FriendsBook without an account. Appearance and recent searches are saved only on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (firebaseConfigured) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestSignIn,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("guest_profile_sign_in_button")
                        ) {
                            Text(
                                text = "Log in with Friends Account",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestSignIn,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("exit_guest_mode_button")
                        ) {
                            Text("Exit guest mode")
                        }
                    }
                }
            }

            item {
                LiquidGlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    lightAlpha = 0.86f,
                    darkAlpha = 0.86f,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Appearance", style = MaterialTheme.typography.bodyLarge)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = themeMode == mode
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectTheme(mode) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GuestSignInPromptOverlay(
    title: String,
    message: String,
    icon: ImageVector,
    firebaseConfigured: Boolean,
    onBack: () -> Unit,
    onSignIn: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        HairlineDivider()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (firebaseConfigured) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onSignIn,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Log in with Friends Account")
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestBottomBar(
    currentTab: GuestTab,
    darkStyle: Boolean,
    onSelectTab: (GuestTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = darkStyle || isDarkSurface()
    val activeTint = if (darkStyle) FriendsBookColors.Accent else MaterialTheme.colorScheme.primary
    val inactiveTint = if (darkStyle) {
        Color.White.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassContainer(
            shape = CircleShape,
            lightAlpha = if (darkStyle) 0.72f else 0.88f,
            darkAlpha = if (darkStyle) 0.76f else 0.88f,
            shadowElevation = 12.dp,
            forceDark = darkStyle,
            darkBaseColor = if (darkStyle) Color(0xFF1A1410) else FriendsBookColors.DarkSurfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GuestTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "guest_dock_scale_${tab.name}"
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) activeTint.copy(alpha = if (darkStyle) 0.22f else 0.14f)
                                else Color.Transparent
                            )
                            .clickable { onSelectTab(tab) }
                            .testTag(tab.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) activeTint else inactiveTint,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(scale)
                        )
                    }
                }
            }
        }
    }
}
