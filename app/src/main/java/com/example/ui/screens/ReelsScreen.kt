package com.example.ui.screens

import android.content.Intent
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.Post
import com.example.data.RecommendationEngine
import com.example.data.ReelPlayerPool
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.FriendsBookColors
import com.example.viewmodel.FriendsBookViewModel
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun ReelsScreen(
    viewModel: FriendsBookViewModel,
    onOpenCreateReel: () -> Unit,
    onOpenAuthor: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val playerPool = remember(context) { ReelPlayerPool(context) }

    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val interactions by viewModel.myReelInteractions.collectAsStateWithLifecycle()
    val selectedTab by viewModel.reelFeedTab.collectAsStateWithLifecycle()

    val savedIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }
    val followedIds = remember(myFollows) { myFollows.filter { it.status == "active" }.map { it.followingId }.toSet() }
    val currentUser = (profileState as? UiState.Success)?.data ?: UserProfile(id = viewModel.uid, userId = viewModel.uid)

    var isMuted by remember { mutableStateOf(false) }
    var commentTarget by remember { mutableStateOf<Post?>(null) }
    var audioSheetTarget by remember { mutableStateOf<Post?>(null) }
    var sendToChatTarget by remember { mutableStateOf<Post?>(null) }
    var reportTarget by remember { mutableStateOf<Post?>(null) }

    // Lifecycle-safe pause & release of ExoPlayer pool
    DisposableEffect(lifecycleOwner, playerPool) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> playerPool.pauseAll()
                Lifecycle.Event.ON_RESUME -> playerPool.resumeActive()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerPool.releaseAll()
        }
    }

    LaunchedEffect(isMuted) {
        playerPool.setMuted(isMuted)
    }

    val allPosts = (feedState as? UiState.Success)?.data ?: emptyList()
    val reels = remember(allPosts, currentUser, privateSettings, followedIds, interactions, selectedTab) {
        val explicit = allPosts.filter { it.mediaType == "reel" }
        val pool = explicit.ifEmpty { allPosts }
        RecommendationEngine.rankReels(
            reels = pool,
            currentUser = currentUser,
            privateSettings = privateSettings,
            myFollowingIds = followedIds,
            interactions = interactions,
            selectedTab = selectedTab,
            sessionSeed = viewModel.sessionSeed
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (reels.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    icon = Icons.Outlined.VideoLibrary,
                    title = when (selectedTab) {
                        "Following" -> "No reels from accounts you follow"
                        "Interests" -> "No matching interest reels yet"
                        else -> "No reels yet"
                    },
                    subtitle = if (selectedTab == "Following") {
                        "Switch to For You or follow creators to see their vertical reels."
                    } else {
                        "Upload a real video Reel with Media3 playback, trim controls, and hashtags."
                    },
                    actionLabel = if (selectedTab == "Following") "Switch to For You" else "Create Reel",
                    onAction = {
                        if (selectedTab == "Following") viewModel.setReelFeedTab("For You") else onOpenCreateReel()
                    }
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })

            // Impression + preload next Reel + watch-time/skip telemetry
            LaunchedEffect(pagerState.currentPage, reels.size) {
                val activeReel = reels.getOrNull(pagerState.currentPage)
                val nextReel = reels.getOrNull(pagerState.currentPage + 1)
                if (activeReel != null) {
                    viewModel.recordReelViewed(activeReel.id)
                    viewModel.recordReelInteraction(activeReel, "impression")
                    val startMs = System.currentTimeMillis()
                    if (nextReel != null && nextReel.videoUrl.startsWith("https://")) {
                        playerPool.preload(nextReel.videoUrl)
                    }
                    try {
                        delay(60_000L)
                    } finally {
                        val watchedMs = System.currentTimeMillis() - startMs
                        if (watchedMs in 1L..1_500L) {
                            viewModel.recordReelInteraction(activeReel, "skip", watchDurationMs = watchedMs)
                        } else if (watchedMs >= 2_000L) {
                            val ratio = if (activeReel.durationMs > 0L) {
                                (watchedMs.toDouble() / activeReel.durationMs.toDouble()).coerceIn(0.0, 2.0)
                            } else 0.5
                            viewModel.recordReelInteraction(activeReel, "watch_duration", watchDurationMs = watchedMs, completionRatio = ratio)
                        }
                    }
                }
            }

            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                val isActive = pagerState.currentPage == page
                val authorProfile = publicProfiles.firstOrNull { it.userId == reel.userId }
                val isFollowingAuthor = reel.userId in followedIds
                ReelPageItem(
                    post = reel,
                    isActive = isActive,
                    playerPool = playerPool,
                    isLiked = likedIds.contains(reel.id),
                    isSaved = savedIds.contains(reel.id),
                    isMuted = isMuted,
                    isOwnPost = reel.userId == viewModel.uid,
                    isFollowingAuthor = isFollowingAuthor,
                    onPlaybackStarted = { viewModel.recordReelInteraction(reel, "playback_start") },
                    onCompleted = { durationMs ->
                        viewModel.recordReelInteraction(reel, "completion", watchDurationMs = durationMs, completionRatio = 1.0)
                    },
                    onToggleMute = { isMuted = !isMuted },
                    onToggleFollow = {
                        if (authorProfile != null) {
                            viewModel.toggleFollow(authorProfile, isFollowingAuthor)
                            if (!isFollowingAuthor) {
                                viewModel.recordReelInteraction(reel, "follow_after_view")
                            }
                        }
                    },
                    onToggleLike = { viewModel.toggleLike(reel) },
                    onDoubleTapLike = {
                        if (!likedIds.contains(reel.id)) viewModel.toggleLike(reel)
                    },
                    onOpenComments = {
                        viewModel.recordReelInteraction(reel, "comment")
                        commentTarget = reel
                    },
                    onToggleSave = { viewModel.toggleSave(reel, savedIds.contains(reel.id)) },
                    onOpenAudio = { audioSheetTarget = reel },
                    onSendToChat = { sendToChatTarget = reel },
                    onShareExternal = {
                        viewModel.incrementShareCount(reel.id)
                        viewModel.recordReelInteraction(reel, "share")
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Watch @${reel.authorUsername}'s reel on FriendsBook: ${reel.caption}")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share reel"))
                    },
                    onNotInterested = {
                        viewModel.markNotInterested(reel.id)
                        viewModel.recordReelInteraction(reel, "not_interested")
                    },
                    onHidePost = { viewModel.hidePost(reel.id) },
                    onBlockCreator = { viewModel.toggleBlockUser(reel.userId) },
                    onDeleteOwnReel = { viewModel.deletePost(reel.id) },
                    onReport = { reportTarget = reel },
                    onOpenAuthor = {
                        viewModel.recordReelInteraction(reel, "profile_visit")
                        viewModel.logProfileVisit(reel.userId, "reels")
                        onOpenAuthor(reel.userId)
                    }
                )
            }
        }

        // Frosted Liquid Glass top overlay with 4 tabs + Mute + Camera
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiquidGlassContainer(
                shape = CircleShape,
                darkAlpha = 0.58f,
                shadowElevation = 6.dp,
                forceDark = true,
                darkBaseColor = Color(0xFF1A1410),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("For You", "Following", "New Creators", "Interests").forEach { label ->
                        val active = selectedTab == label
                        val tagKey = label.lowercase().replace(" ", "_")
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) FriendsBookColors.Accent.copy(alpha = 0.92f) else Color.Transparent)
                                .clickable { viewModel.setReelFeedTab(label) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("reels_tab_$tagKey")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color(0xFF2B1700) else Color.White.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            LiquidGlassContainer(
                shape = CircleShape,
                darkAlpha = 0.56f,
                shadowElevation = 6.dp,
                forceDark = true,
                darkBaseColor = Color(0xFF1A1410),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(onClick = { isMuted = !isMuted }, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = if (isMuted) "Unmute reel" else "Mute reel",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            LiquidGlassContainer(
                shape = CircleShape,
                darkAlpha = 0.56f,
                shadowElevation = 6.dp,
                forceDark = true,
                darkBaseColor = Color(0xFF1A1410),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(onClick = onOpenCreateReel, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = "Create reel",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    commentTarget?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            onDismiss = { commentTarget = null }
        )
    }

    audioSheetTarget?.let { reel ->
        val audioTitle = reel.audioTitle.ifBlank { "Original audio • ${reel.authorUsername}" }
        val isAudioSaved = audioTitle in privateSettings.savedAudioTitles
        val matchingReels = remember(allPosts, audioTitle) {
            allPosts.filter {
                it.audioTitle.equals(audioTitle, ignoreCase = true) ||
                    (it.audioTitle.isBlank() && it.authorUsername == reel.authorUsername)
            }.take(8)
        }
        AlertDialog(
            onDismissRequest = { audioSheetTarget = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = FriendsBookColors.Accent)
                    Text("Audio Discovery", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(audioTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${matchingReels.size} reel${if (matchingReels.size == 1) "" else "s"} using this track",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.toggleSaveAudio(audioTitle) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (isAudioSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAudioSaved) "Saved to Audio" else "Save Audio")
                    }
                    if (matchingReels.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.height(160.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(matchingReels, key = { it.id }) { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            audioSheetTarget = null
                                            commentTarget = item
                                        }
                                        .padding(4.dp)
                                ) {
                                    MediaImage(
                                        mediaKeyOrUrl = item.thumbnailUrl.ifBlank { item.mediaUrls.firstOrNull().orEmpty() },
                                        contentDescription = item.caption,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("@${item.authorUsername}", style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            item.caption.ifBlank { "Reel" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { audioSheetTarget = null }) { Text("Close") }
            }
        )
    }

    sendToChatTarget?.let { reel ->
        AlertDialog(
            onDismissRequest = { sendToChatTarget = null },
            title = { Text("Send reel to chat") },
            text = {
                if (conversations.isEmpty()) {
                    Text("No active conversations yet. Start a chat in Messages first.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(conversations, key = { it.id }) { conv ->
                            val title = conv.title.ifBlank {
                                conv.participantNames.entries.firstOrNull { it.key != viewModel.uid }?.value ?: "Chat"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.sharePostToChat(conv, reel)
                                        viewModel.recordReelInteraction(reel, "share")
                                        sendToChatTarget = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sendToChatTarget = null }) { Text("Close") }
            }
        )
    }

    reportTarget?.let { reel ->
        ReportContentDialog(
            targetLabel = "reel by @${reel.authorUsername}",
            onDismiss = { reportTarget = null },
            onSubmit = { reason, details ->
                viewModel.submitReport("post", reel.id, reason, details)
                viewModel.recordReelInteraction(reel, "report")
                reportTarget = null
            }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ReelPageItem(
    post: Post,
    isActive: Boolean,
    playerPool: ReelPlayerPool,
    isLiked: Boolean,
    isSaved: Boolean,
    isMuted: Boolean,
    isOwnPost: Boolean,
    isFollowingAuthor: Boolean,
    onPlaybackStarted: () -> Unit,
    onCompleted: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenAudio: () -> Unit,
    onSendToChat: () -> Unit,
    onShareExternal: () -> Unit,
    onNotInterested: () -> Unit,
    onHidePost: () -> Unit,
    onBlockCreator: () -> Unit,
    onDeleteOwnReel: () -> Unit,
    onReport: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    val hasRealVideo = post.videoUrl.startsWith("https://")
    var paused by remember(post.id) { mutableStateOf(false) }
    var showHeart by remember { mutableStateOf(false) }
    var progress by remember(post.id) { mutableFloatStateOf(0f) }
    var shareMenuOpen by remember { mutableStateOf(false) }
    var captionExpanded by remember(post.id) { mutableStateOf(false) }
    var isBuffering by remember(post.id) { mutableStateOf(hasRealVideo) }
    var playbackError by remember(post.id) { mutableStateOf<String?>(null) }
    var playbackLogged by remember(post.id) { mutableStateOf(false) }
    var lastPositionMs by remember(post.id) { mutableLongStateOf(0L) }

    val motion = rememberInfiniteTransition(label = "reelMotion")
    val zoom by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reelZoom"
    )
    val spin by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing)
        ),
        label = "audioDiscSpin"
    )

    // Real Media3 ExoPlayer wiring when videoUrl is an HTTPS stream
    val activePlayer = remember(post.videoUrl, isActive, paused, isMuted) {
        if (hasRealVideo && isActive) {
            playerPool.activate(post.videoUrl, muted = isMuted, autoPlay = !paused)
        } else {
            null
        }
    }

    DisposableEffect(activePlayer) {
        val player = activePlayer
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    isBuffering = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY) {
                        playbackError = null
                        if (!playbackLogged && player.isPlaying) {
                            playbackLogged = true
                            onPlaybackStarted()
                        }
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying && !playbackLogged) {
                        playbackLogged = true
                        onPlaybackStarted()
                    }
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                        val dur = player.duration.takeIf { it > 0L } ?: lastPositionMs
                        onCompleted(dur)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    isBuffering = false
                    playbackError = ReelPlayerPool.readableError(error)
                }
            }
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
    }

    // Track progress for real video or animated poster fallback
    LaunchedEffect(post.id, isActive, paused, activePlayer) {
        if (!isActive || paused) return@LaunchedEffect
        if (activePlayer != null) {
            while (true) {
                val dur = activePlayer.duration
                val pos = activePlayer.currentPosition
                lastPositionMs = pos
                if (dur > 0L) {
                    progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                }
                delay(200L)
            }
        } else {
            while (true) {
                delay(120L)
                val next = progress + 0.012f
                if (next >= 1f) {
                    progress = 0f
                    onCompleted(8_000L)
                } else {
                    progress = next
                }
            }
        }
    }

    LaunchedEffect(showHeart) {
        if (showHeart) {
            delay(650L)
            showHeart = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(post.id) {
                detectTapGestures(
                    onTap = {
                        if (playbackError != null && hasRealVideo) {
                            playbackError = null
                            isBuffering = true
                            playerPool.retry(post.videoUrl)
                        } else {
                            paused = !paused
                        }
                    },
                    onDoubleTap = {
                        showHeart = true
                        onDoubleTapLike()
                    }
                )
            }
    ) {
        // Poster / thumbnail backdrop (visible while buffering or for image-only reels)
        MediaImage(
            mediaKeyOrUrl = post.thumbnailUrl.ifBlank { post.mediaUrls.firstOrNull().orEmpty() },
            contentDescription = post.caption,
            filterName = post.filterName,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = if (hasRealVideo || paused) 1.0f else zoom
                    scaleX = s
                    scaleY = s
                }
        )

        // Native Media3 Video Surface
        if (activePlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== activePlayer) {
                        view.player = activePlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                    )
                )
        )

        // Buffering indicator
        if (hasRealVideo && isBuffering && playbackError == null && isActive) {
            CircularProgressIndicator(
                color = FriendsBookColors.Accent,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(42.dp)
                    .align(Alignment.Center)
            )
        }

        // Playback error retry overlay
        playbackError?.let { err ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
                    .clickable {
                        playbackError = null
                        isBuffering = true
                        playerPool.retry(post.videoUrl)
                    }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Retry playback", tint = FriendsBookColors.Accent, modifier = Modifier.size(28.dp))
                    Text(err, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text("Tap to retry", color = FriendsBookColors.Accent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (paused && playbackError == null) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.52f),
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.Center)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        DoubleTapHeartOverlay(
            visible = showHeart,
            modifier = Modifier.align(Alignment.Center)
        )

        // Right-side Liquid Glass action rail
        LiquidGlassContainer(
            shape = CircleShape,
            darkAlpha = 0.48f,
            shadowElevation = 8.dp,
            forceDark = true,
            darkBaseColor = Color(0xFF1A1410),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 104.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReelAction(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    tint = if (isLiked) FriendsBookColors.Accent else Color.White,
                    label = formatCompactCount(post.likesCount.coerceAtLeast(if (isLiked) 1 else 0)),
                    onClick = onToggleLike
                )
                ReelAction(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    tint = Color.White,
                    label = formatCompactCount(post.commentsCount),
                    onClick = onOpenComments
                )
                Box {
                    ReelAction(
                        icon = Icons.AutoMirrored.Outlined.Send,
                        tint = Color.White,
                        label = "More",
                        onClick = { shareMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = shareMenuOpen,
                        onDismissRequest = { shareMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Send to chat") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Send, null) },
                            onClick = { shareMenuOpen = false; onSendToChat() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share link") },
                            leadingIcon = { Icon(Icons.Outlined.Share, null) },
                            onClick = { shareMenuOpen = false; onShareExternal() }
                        )
                        if (!isOwnPost) {
                            DropdownMenuItem(
                                text = { Text("Not interested") },
                                leadingIcon = { Icon(Icons.Outlined.ThumbDown, null) },
                                onClick = { shareMenuOpen = false; onNotInterested() }
                            )
                            DropdownMenuItem(
                                text = { Text("Hide reel") },
                                leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                                onClick = { shareMenuOpen = false; onHidePost() }
                            )
                            DropdownMenuItem(
                                text = { Text("Block @${post.authorUsername}") },
                                leadingIcon = { Icon(Icons.Outlined.Block, null) },
                                onClick = { shareMenuOpen = false; onBlockCreator() }
                            )
                            DropdownMenuItem(
                                text = { Text("Report reel", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.Flag, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { shareMenuOpen = false; onReport() }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Delete reel", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { shareMenuOpen = false; onDeleteOwnReel() }
                            )
                        }
                    }
                }
                ReelAction(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    tint = if (isSaved) FriendsBookColors.Accent else Color.White,
                    label = if (isSaved) "Saved" else "Save",
                    onClick = onToggleSave
                )

                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .rotate(if (paused || isMuted) 0f else spin)
                        .clip(CircleShape)
                        .background(Color(0xFF1F1B17))
                        .border(2.dp, FriendsBookColors.Accent.copy(alpha = 0.85f), CircleShape)
                        .clickable(onClick = onOpenAudio),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = "Open audio track",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Bottom-left metadata stack
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f)
                .padding(start = 16.dp, bottom = 102.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenAuthor)
                ) {
                    StoryAvatar(
                        avatarUrl = post.authorAvatarUrl,
                        username = post.authorUsername,
                        size = 34.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = post.authorUsername,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    if (post.authorVerified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 13.dp)
                    }
                }
                if (!isOwnPost) {
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isFollowingAuthor) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                            .clickable(onClick = onToggleFollow)
                    ) {
                        Text(
                            text = if (isFollowingAuthor) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = if (captionExpanded) 8 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { captionExpanded = !captionExpanded }
                )
            }

            if (post.hashtags.isNotEmpty() || post.category.isNotBlank()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (post.category.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = FriendsBookColors.Accent.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = post.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = FriendsBookColors.Accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    post.hashtags.take(5).forEach { tag ->
                        Text(
                            text = "#${tag.removePrefix("#")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAudio)
                    .padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = post.audioTitle.ifBlank { "Original audio • ${post.authorUsername}" },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isMuted) {
                    Text(
                        text = "• Muted",
                        style = MaterialTheme.typography.labelSmall,
                        color = FriendsBookColors.Accent,
                        modifier = Modifier.clickable(onClick = onToggleMute)
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            color = FriendsBookColors.Accent,
            trackColor = Color.White.copy(alpha = 0.25f),
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ReelAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = Color.White
        )
    }
}
