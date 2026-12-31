package com.example

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminConfig
import com.example.data.AppPreferences
import com.example.data.FriendsBookAiRepository
import com.example.data.FriendsBookRepository
import com.example.data.Post
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.TabletLiquidGlassSidebar
import com.example.ui.components.TabletNavDestination
import com.example.ui.components.isDarkSurface
import com.example.ui.screens.ActivityAndSessionsScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.CreatorDashboardScreen
import com.example.ui.screens.DirectMessagesScreen
import com.example.ui.screens.DiscoverPeopleScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FollowersFollowingScreen
import com.example.ui.screens.GuestShellScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IncomingCallOverlay
import com.example.ui.screens.InterestsPickerDialog
import com.example.ui.screens.LegalAndHelpScreen
import com.example.ui.screens.LiveCallScreen
import com.example.ui.screens.MinimizedCallBanner
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OtherUserProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SavedCollectionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookTheme
import com.example.viewmodel.FriendsBookViewModel
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE("Explore", Icons.Filled.Search, Icons.Outlined.Search, "nav_explore"),
    REELS("Reels", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_reels"),
    MESSAGES("Messages", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class Create(val mode: String) : OverlayRoute
    data object Notifications : OverlayRoute
    data class Messages(val conversationId: String? = null) : OverlayRoute
    data class Settings(val section: String = "menu") : OverlayRoute
    data class OtherUserProfile(val userId: String) : OverlayRoute
    data class Connections(val initialTab: Int = 0) : OverlayRoute
    data object SavedCollections : OverlayRoute
    data object CreatorDashboard : OverlayRoute
    data object AdminDashboard : OverlayRoute
    data object Activity : OverlayRoute
    data object DiscoverPeople : OverlayRoute
    data class Legal(val topic: String) : OverlayRoute
}

@Composable
fun FriendsBookApp() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { AppPreferences(context) }
    val guestModeFlow = remember(preferences) {
        preferences.isGuestMode.catch { emit(false) }
    }
    val persistedGuestMode by guestModeFlow.collectAsStateWithLifecycle(initialValue = false)
    var guestModeOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var returnedFromGuest by rememberSaveable { mutableStateOf(false) }
    var pendingPreferredUsername by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAuthNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVerificationNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVerificationError by rememberSaveable { mutableStateOf<String?>(null) }
    val isGuestMode = guestModeOverride ?: persistedGuestMode

    val hasFirebaseConfig = remember(context) {
        val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        resId != 0 && runCatching { context.getString(resId) }.getOrNull().orEmpty().isNotBlank()
    }
    val authInstance = remember(context) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isEmpty()) null else Firebase.auth
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }

    if (authInstance == null) {
        if (isGuestMode) {
            GuestShellScreen(
                preferences = preferences,
                firebaseConfigured = false,
                onRequestSignIn = {
                    guestModeOverride = false
                    scope.launch { preferences.setGuestMode(false) }
                }
            )
            return
        }
        FriendsBookTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (!hasFirebaseConfig) {
                            "FriendsBook needs Firebase configuration (app/google-services.json) in this build before sign-in can start."
                        } else {
                            "Unable to initialize FriendsBook services. Please restart the app."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = {
                            guestModeOverride = true
                            scope.launch { preferences.setGuestMode(true) }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .padding(top = 16.dp)
                            .height(50.dp)
                            .testTag("skip_sign_in_button")
                    ) {
                        Text("Continue as Guest")
                    }
                }
            }
        }
        return
    }

    var currentUser by remember(authInstance) { mutableStateOf<FirebaseUser?>(authInstance.currentUser) }

    DisposableEffect(authInstance) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val nextUser = auth.currentUser
            Log.d("FriendsBookAuth", "Auth state changed: signedIn=${nextUser != null}")
            currentUser = nextUser
        }
        authInstance.addAuthStateListener(listener)
        onDispose { authInstance.removeAuthStateListener(listener) }
    }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            guestModeOverride = false
            returnedFromGuest = false
            preferences.setGuestMode(false)
        }
    }

    val user = currentUser
    if (user == null) {
        if (isGuestMode) {
            GuestShellScreen(
                preferences = preferences,
                firebaseConfigured = true,
                onRequestSignIn = {
                    guestModeOverride = false
                    returnedFromGuest = true
                    scope.launch { preferences.setGuestMode(false) }
                }
            )
        } else {
            FriendsBookTheme {
                AuthScreen(
                    onAuthSuccess = { signedInUser ->
                        guestModeOverride = false
                        returnedFromGuest = false
                        scope.launch { preferences.setGuestMode(false) }
                        currentUser = authInstance.currentUser ?: signedInUser
                    },
                    onRegistered = { result ->
                        pendingPreferredUsername = result.username
                        if (result.verificationEmailSent) {
                            val sentMsg = "Verification email sent. Check your Inbox and Spam/Junk folder."
                            pendingVerificationNotice = sentMsg
                            pendingVerificationError = null
                            pendingAuthNotice = "Welcome @${result.username}! $sentMsg"
                        } else {
                            val reason = result.verificationError?.takeIf { it.isNotBlank() }
                                ?: "You can request a verification email in Settings."
                            pendingVerificationNotice = null
                            pendingVerificationError = reason
                            pendingAuthNotice = "Welcome @${result.username}! Verification email failed: $reason"
                        }
                        guestModeOverride = false
                        returnedFromGuest = false
                        scope.launch { preferences.setGuestMode(false) }
                        currentUser = authInstance.currentUser ?: result.user
                    },
                    onSkipSignIn = {
                        guestModeOverride = true
                        returnedFromGuest = false
                        scope.launch { preferences.setGuestMode(true) }
                    },
                )
            }
        }
    } else {
        val uid = user.uid
        val isVerifiedAdmin = user.email == AdminConfig.PRIMARY_ADMIN_EMAIL && user.isEmailVerified

        val repository = remember(context, uid) {
            try {
                FriendsBookRepository(context)
            } catch (_: Exception) {
                null
            } catch (_: LinkageError) {
                null
            }
        }

        if (repository == null) {
            FriendsBookTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Unable to connect to the database. Please check that this build includes valid Firebase settings.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
            return
        }

        key(uid) {
            val vm: FriendsBookViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        FriendsBookViewModel(
                            uid = uid,
                            initialIsVerifiedAdmin = isVerifiedAdmin,
                            repository = repository,
                            aiRepository = FriendsBookAiRepository(),
                            preferences = preferences,
                            preferredUsername = pendingPreferredUsername,
                            initialStatusMessage = pendingAuthNotice,
                            initialVerificationNotice = pendingVerificationNotice,
                            initialVerificationError = pendingVerificationError
                        )
                    }
                }
            )
            LaunchedEffect(uid) {
                pendingPreferredUsername = null
                pendingAuthNotice = null
                pendingVerificationNotice = null
                pendingVerificationError = null
            }
            FriendsBookAuthenticatedShell(
                viewModel = vm,
                onSignedOut = {
                    guestModeOverride = false
                    returnedFromGuest = true
                    pendingPreferredUsername = null
                    pendingAuthNotice = null
                    pendingVerificationNotice = null
                    pendingVerificationError = null
                    scope.launch { preferences.setGuestMode(false) }
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun FriendsBookAuthenticatedShell(
    viewModel: FriendsBookViewModel,
    onSignedOut: () -> Unit
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isEmailVerified by viewModel.isEmailVerified.collectAsStateWithLifecycle()
    val incomingCalls by viewModel.incomingCalls.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val isCallMinimized by viewModel.isCallMinimized.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val unreadDmCount = conversations.count { viewModel.uid in it.unreadBy }
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    DisposableEffect(lifecycleOwner, viewModel.uid, isEmailVerified) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !isEmailVerified) {
                viewModel.refreshVerificationStatus(silentIfUnverified = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var pendingConversationId by remember { mutableStateOf<String?>(null) }
    var isChatThreadOpen by remember { mutableStateOf(false) }
    var commentModalPost by remember { mutableStateOf<Post?>(null) }
    var showInterestsDialog by remember { mutableStateOf(false) }
    var interestsPromptDismissed by rememberSaveable(viewModel.uid) { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    FriendsBookTheme(darkTheme = isDark) {
        val isReelsDarkMode = overlay is OverlayRoute.None && currentTab == MainTab.REELS

        Scaffold(
            containerColor = if (isReelsDarkMode) Color.Black else MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val useSidebar = maxWidth >= 600.dp
                val expandedSidebar = maxWidth >= 840.dp
                val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
                val activeUsername = (profileState as? UiState.Success)?.data?.username
                val activeDestination = when (currentTab) {
                    MainTab.HOME -> TabletNavDestination.Home
                    MainTab.EXPLORE -> TabletNavDestination.Search
                    MainTab.REELS -> TabletNavDestination.Reels
                    MainTab.MESSAGES -> TabletNavDestination.Messages
                    MainTab.PROFILE -> TabletNavDestination.Profile
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useSidebar && overlay is OverlayRoute.None) {
                        TabletLiquidGlassSidebar(
                            selected = activeDestination,
                            expanded = expandedSidebar,
                            darkStyle = isReelsDarkMode,
                            messagesBadgeCount = unreadDmCount,
                            footerLabel = activeUsername?.let { "@$it" } ?: "Friends Account",
                            footerSublabel = "Settings & privacy",
                            onFooterClick = { overlay = OverlayRoute.Settings("menu") },
                            onSelect = { dest ->
                                when (dest) {
                                    TabletNavDestination.Home -> currentTab = MainTab.HOME
                                    TabletNavDestination.Search -> currentTab = MainTab.EXPLORE
                                    TabletNavDestination.Reels -> currentTab = MainTab.REELS
                                    TabletNavDestination.Messages -> currentTab = MainTab.MESSAGES
                                    TabletNavDestination.Profile -> currentTab = MainTab.PROFILE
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
                        when (val active = overlay) {
                            is OverlayRoute.Create -> {
                                CreateScreen(
                                    initialMode = active.mode,
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None },
                                    onPublished = {
                                        overlay = OverlayRoute.None
                                        currentTab = if (active.mode == "reel") MainTab.REELS else MainTab.HOME
                                    }
                                )
                            }
                            is OverlayRoute.Notifications -> {
                                val postsState by viewModel.publicPosts.collectAsStateWithLifecycle()
                                val allPublicPosts = (postsState as? UiState.Success)?.data ?: emptyList()
                                NotificationsScreen(
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None },
                                    onOpenUser = { uid ->
                                        if (uid == viewModel.uid) {
                                            overlay = OverlayRoute.None
                                            currentTab = MainTab.PROFILE
                                        } else {
                                            overlay = OverlayRoute.OtherUserProfile(uid)
                                        }
                                    },
                                    onOpenPost = { postId ->
                                        allPublicPosts.firstOrNull { it.id == postId }?.let { post ->
                                            commentModalPost = post
                                        }
                                    },
                                    onOpenConversation = { convId ->
                                        pendingConversationId = convId
                                        overlay = OverlayRoute.None
                                        currentTab = MainTab.MESSAGES
                                    }
                                )
                            }
                            is OverlayRoute.Messages -> {
                                DirectMessagesScreen(
                                    viewModel = viewModel,
                                    initialConversationId = active.conversationId,
                                    onBack = { overlay = OverlayRoute.None }
                                )
                            }
                            is OverlayRoute.Settings -> {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    initialSection = active.section,
                                    onBack = { overlay = OverlayRoute.None },
                                    onSignedOut = onSignedOut,
                                    onOpenCreatorDashboard = { overlay = OverlayRoute.CreatorDashboard },
                                    onOpenCollections = { overlay = OverlayRoute.SavedCollections },
                                    onOpenActivity = { overlay = OverlayRoute.Activity },
                                    onOpenAdminDashboard = { overlay = OverlayRoute.AdminDashboard },
                                    onOpenLegal = { topic -> overlay = OverlayRoute.Legal(topic) }
                                )
                            }
                            is OverlayRoute.OtherUserProfile -> {
                                OtherUserProfileScreen(
                                    targetUserId = active.userId,
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None },
                                    onMessageUser = { convId ->
                                        pendingConversationId = convId
                                        overlay = OverlayRoute.None
                                        currentTab = MainTab.MESSAGES
                                    },
                                    onOpenPostComments = { post -> commentModalPost = post }
                                )
                            }
                            is OverlayRoute.Connections -> {
                                FollowersFollowingScreen(
                                    initialTab = active.initialTab,
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None },
                                    onOpenUser = { uid ->
                                        if (uid == viewModel.uid) {
                                            overlay = OverlayRoute.None
                                            currentTab = MainTab.PROFILE
                                        } else {
                                            overlay = OverlayRoute.OtherUserProfile(uid)
                                        }
                                    }
                                )
                            }
                            is OverlayRoute.SavedCollections -> {
                                SavedCollectionsScreen(
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None },
                                    onOpenPostComments = { post -> commentModalPost = post }
                                )
                            }
                            is OverlayRoute.CreatorDashboard -> {
                                CreatorDashboardScreen(
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None }
                                )
                            }
                            is OverlayRoute.AdminDashboard -> {
                                AdminDashboardScreen(
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None }
                                )
                            }
                            is OverlayRoute.Activity -> {
                                ActivityAndSessionsScreen(
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None }
                                )
                            }
                            is OverlayRoute.DiscoverPeople -> {
                                DiscoverPeopleScreen(
                                    viewModel = viewModel,
                                    onBack = { overlay = OverlayRoute.None },
                                    onOpenUserProfile = { uid ->
                                        if (uid == viewModel.uid) {
                                            overlay = OverlayRoute.None
                                            currentTab = MainTab.PROFILE
                                        } else {
                                            overlay = OverlayRoute.OtherUserProfile(uid)
                                        }
                                    },
                                    onOpenInterests = { showInterestsDialog = true }
                                )
                            }
                            is OverlayRoute.Legal -> {
                                LegalAndHelpScreen(
                                    topic = active.topic,
                                    onBack = { overlay = OverlayRoute.Settings("menu") }
                                )
                            }
                            is OverlayRoute.None -> {
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    },
                                    label = "authenticated_tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> HomeScreen(
                                            viewModel = viewModel,
                                            onOpenCreate = { mode -> overlay = OverlayRoute.Create(mode) },
                                            onOpenNotifications = { overlay = OverlayRoute.Notifications },
                                            onOpenMessages = { currentTab = MainTab.MESSAGES },
                                            onOpenUserProfile = { uid ->
                                                if (uid == viewModel.uid) {
                                                    currentTab = MainTab.PROFILE
                                                } else {
                                                    overlay = OverlayRoute.OtherUserProfile(uid)
                                                }
                                            }
                                        )
                                        MainTab.EXPLORE -> ExploreScreen(
                                            viewModel = viewModel,
                                            onOpenUserProfile = { uid ->
                                                if (uid == viewModel.uid) currentTab = MainTab.PROFILE
                                                else overlay = OverlayRoute.OtherUserProfile(uid)
                                            },
                                            onOpenPostComments = { post -> commentModalPost = post },
                                            onOpenDiscoverPeople = { overlay = OverlayRoute.DiscoverPeople }
                                        )
                                        MainTab.REELS -> ReelsScreen(
                                            viewModel = viewModel,
                                            onOpenCreateReel = { overlay = OverlayRoute.Create("reel") },
                                            onOpenAuthor = { uid ->
                                                if (uid == viewModel.uid) currentTab = MainTab.PROFILE
                                                else overlay = OverlayRoute.OtherUserProfile(uid)
                                            }
                                        )
                                        MainTab.MESSAGES -> DirectMessagesScreen(
                                            viewModel = viewModel,
                                            initialConversationId = pendingConversationId,
                                            showBackArrow = false,
                                            onThreadOpenChange = { isChatThreadOpen = it },
                                            onBack = {
                                                pendingConversationId = null
                                                isChatThreadOpen = false
                                                currentTab = MainTab.HOME
                                            }
                                        )
                                        MainTab.PROFILE -> ProfileScreen(
                                            viewModel = viewModel,
                                            onOpenCreate = { mode -> overlay = OverlayRoute.Create(mode) },
                                            onOpenSettings = { overlay = OverlayRoute.Settings("menu") },
                                            onOpenEditProfile = { overlay = OverlayRoute.Settings("edit_profile") },
                                            onOpenPostComments = { post -> commentModalPost = post },
                                            onOpenConnections = { initialTab -> overlay = OverlayRoute.Connections(initialTab) },
                                            onOpenCreatorDashboard = { overlay = OverlayRoute.CreatorDashboard },
                                            onOpenCollections = { overlay = OverlayRoute.SavedCollections }
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Liquid Glass mobile bottom dock (auto-hidden inside an open chat thread)
                        val showMobileDock = !useSidebar &&
                            overlay is OverlayRoute.None &&
                            !(currentTab == MainTab.MESSAGES && isChatThreadOpen)
                        if (showMobileDock) {
                            FriendsBookBottomBar(
                                currentTab = currentTab,
                                darkStyle = isReelsDarkMode,
                                unreadDmCount = unreadDmCount,
                                onSelectTab = { tab ->
                                    if (tab != MainTab.MESSAGES) isChatThreadOpen = false
                                    currentTab = tab
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        commentModalPost?.let { post ->
            CommentsBottomSheet(
                post = post,
                viewModel = viewModel,
                onDismiss = { commentModalPost = null }
            )
        }

        val currentProfileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
        val loadedProfile = (currentProfileState as? UiState.Success)?.data
        val shouldShowInterests = showInterestsDialog || (
            loadedProfile != null &&
                !loadedProfile.onboardingCompleted &&
                loadedProfile.interests.isEmpty() &&
                !interestsPromptDismissed
            )
        if (shouldShowInterests && loadedProfile != null) {
            InterestsPickerDialog(
                initialInterests = loadedProfile.interests,
                initialLanguage = loadedProfile.language,
                onDismiss = {
                    showInterestsDialog = false
                    interestsPromptDismissed = true
                },
                onSave = { interests, lang ->
                    showInterestsDialog = false
                    interestsPromptDismissed = true
                    viewModel.saveInterestsAndOnboarding(interests, lang)
                }
            )
        }

        // Global incoming call overlay visible on any tab
        val ringingCall = incomingCalls.firstOrNull()
        if (ringingCall != null && activeCall == null) {
            val callerAvatar = publicProfiles.firstOrNull { it.userId == ringingCall.callerId }?.avatarUrl.orEmpty()
            Box(modifier = Modifier.fillMaxSize()) {
                IncomingCallOverlay(
                    call = ringingCall,
                    callerAvatarUrl = callerAvatar,
                    onAccept = { viewModel.acceptIncomingCall(ringingCall) },
                    onDecline = { viewModel.declineIncomingCall(ringingCall) }
                )
            }
        }

        // Fullscreen OR minimized active voice / video call session synced via Firestore
        activeCall?.let { call ->
            val partnerUid = if (call.callerId == viewModel.uid) call.calleeId else call.callerId
            val partnerAvatar = publicProfiles.firstOrNull { it.userId == partnerUid }?.avatarUrl.orEmpty()
            if (isCallMinimized) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MinimizedCallBanner(
                        call = call,
                        myUid = viewModel.uid,
                        partnerAvatarUrl = partnerAvatar,
                        onRestore = { viewModel.restoreActiveCall() },
                        onEndCall = { elapsed -> viewModel.endActiveCall(elapsed) },
                        onAutoDismiss = { viewModel.dismissActiveCallOverlay() }
                    )
                }
            } else {
                Dialog(
                    onDismissRequest = { viewModel.minimizeActiveCall() },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false
                    )
                ) {
                    LiveCallScreen(
                        call = call,
                        myUid = viewModel.uid,
                        partnerAvatarUrl = partnerAvatar,
                        onToggleMedia = { muted, cameraOn ->
                            viewModel.updateActiveCallMedia(muted, cameraOn)
                        },
                        onMinimize = {
                            viewModel.minimizeActiveCall()
                            if (call.conversationId.isNotBlank()) {
                                pendingConversationId = call.conversationId
                                overlay = OverlayRoute.None
                                currentTab = MainTab.MESSAGES
                            }
                        },
                        onCallTimeoutMissed = { viewModel.markActiveCallMissed() },
                        onEndCall = { elapsed -> viewModel.endActiveCall(elapsed) },
                        onAutoDismiss = { viewModel.dismissActiveCallOverlay() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendsBookBottomBar(
    currentTab: MainTab,
    darkStyle: Boolean,
    unreadDmCount: Int = 0,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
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
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "dock_scale_${tab.name}"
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
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) activeTint else inactiveTint,
                                modifier = Modifier
                                    .size(24.dp)
                                    .scale(scale)
                            )
                            if (tab == MainTab.MESSAGES && unreadDmCount > 0) {
                                Surface(
                                    color = FriendsBookColors.Accent,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-6).dp)
                                        .size(17.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = unreadDmCount.coerceAtMost(9).toString(),
                                            color = Color(0xFF2B1700),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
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
