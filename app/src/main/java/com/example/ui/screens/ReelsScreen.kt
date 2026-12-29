package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.UiState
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

@Composable
fun ReelsScreen(
    viewModel: FriendsBookViewModel,
    onOpenCreateReel: () -> Unit,
    onOpenAuthor: (String) -> Unit
) {
    val context = LocalContext.current
    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()

    val savedIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }
    val followedIds = remember(myFollows) { myFollows.filter { it.status == "active" }.map { it.followingId }.toSet() }

    var selectedTab by remember { mutableStateOf("for_you") } // for_you | following
    var isMuted by remember { mutableStateOf(false) }
    var commentTarget by remember { mutableStateOf<Post?>(null) }
    var audioSheetTarget by remember { mutableStateOf<Post?>(null) }
    var sendToChatTarget by remember { mutableStateOf<Post?>(null) }
    var reportTarget by remember { mutableStateOf<Post?>(null) }

    val allPosts = (feedState as? UiState.Success)?.data ?: emptyList()
    val filteredSource = remember(allPosts, privateSettings) {
        allPosts.filter { post ->
            post.userId !in privateSettings.blockedUserIds &&
                post.userId !in privateSettings.mutedUserIds &&
                post.id !in privateSettings.hiddenPostIds &&
                post.id !in privateSettings.notInterestedPostIds
        }
    }
    val reels = remember(filteredSource, selectedTab, followedIds, viewModel.uid) {
        val explicit = filteredSource.filter { it.mediaType == "reel" }
        val base = explicit.ifEmpty { filteredSource }
        if (selectedTab == "following") {
            base.filter { it.userId in followedIds || it.userId == viewModel.uid }
        } else {
            base
        }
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
                    title = if (selectedTab == "following") "No reels from accounts you follow" else "No reels yet",
                    subtitle = if (selectedTab == "following") {
                        "Switch to For You or follow creators to see their vertical reels."
                    } else {
                        "Create a vertical reel with music attribution and AI captions."
                    },
                    actionLabel = if (selectedTab == "following") "Switch to For You" else "Create Reel",
                    onAction = {
                        if (selectedTab == "following") selectedTab = "for_you" else onOpenCreateReel()
                    }
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            LaunchedEffect(pagerState.currentPage, reels.size) {
                val activeReel = reels.getOrNull(pagerState.currentPage)
                if (activeReel != null) {
                    viewModel.recordReelViewed(activeReel.id)
                }
            }
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                val authorProfile = publicProfiles.firstOrNull { it.userId == reel.userId }
                val isFollowingAuthor = reel.userId in followedIds
                ReelPageItem(
                    post = reel,
                    isLiked = likedIds.contains(reel.id),
                    isSaved = savedIds.contains(reel.id),
                    isMuted = isMuted,
                    isOwnPost = reel.userId == viewModel.uid,
                    isFollowingAuthor = isFollowingAuthor,
                    onToggleMute = { isMuted = !isMuted },
                    onToggleFollow = {
                        if (authorProfile != null) {
                            viewModel.toggleFollow(authorProfile, isFollowingAuthor)
                        }
                    },
                    onToggleLike = { viewModel.toggleLike(reel) },
                    onDoubleTapLike = {
                        if (!likedIds.contains(reel.id)) viewModel.toggleLike(reel)
                    },
                    onOpenComments = { commentTarget = reel },
                    onToggleSave = { viewModel.toggleSave(reel, savedIds.contains(reel.id)) },
                    onOpenAudio = { audioSheetTarget = reel },
                    onSendToChat = { sendToChatTarget = reel },
                    onShareExternal = {
                        viewModel.incrementShareCount(reel.id)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Watch @${reel.authorUsername}'s reel on FriendsBook: ${reel.caption}")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share reel"))
                    },
                    onReport = { reportTarget = reel },
                    onOpenAuthor = { onOpenAuthor(reel.userId) }
                )
            }
        }

        // Frosted Liquid Glass top overlay with For You / Following + Mute + Camera
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassContainer(
                shape = CircleShape,
                darkAlpha = 0.56f,
                shadowElevation = 6.dp,
                forceDark = true,
                darkBaseColor = Color(0xFF1A1410)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("for_you" to "For You", "following" to "Following").forEach { (key, label) ->
                        val active = selectedTab == key
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) FriendsBookColors.Accent.copy(alpha = 0.9f) else Color.Transparent)
                                .clickable { selectedTab = key }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("reels_tab_$key")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color(0xFF2B1700) else Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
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
                                        mediaKeyOrUrl = item.mediaUrls.firstOrNull().orEmpty(),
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
                reportTarget = null
            }
        )
    }
}

@Composable
private fun ReelPageItem(
    post: Post,
    isLiked: Boolean,
    isSaved: Boolean,
    isMuted: Boolean,
    isOwnPost: Boolean,
    isFollowingAuthor: Boolean,
    onToggleMute: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenAudio: () -> Unit,
    onSendToChat: () -> Unit,
    onShareExternal: () -> Unit,
    onReport: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    var paused by remember { mutableStateOf(false) }
    var showHeart by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var shareMenuOpen by remember { mutableStateOf(false) }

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

    LaunchedEffect(post.id, paused) {
        if (!paused) {
            while (progress < 1f) {
                delay(120L)
                progress = (progress + 0.012f).coerceAtMost(1f)
                if (progress >= 1f) progress = 0f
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
                    onTap = { paused = !paused },
                    onDoubleTap = {
                        showHeart = true
                        onDoubleTapLike()
                    }
                )
            }
    ) {
        MediaImage(
            mediaKeyOrUrl = post.mediaUrls.firstOrNull() ?: "",
            contentDescription = post.caption,
            filterName = post.filterName,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = if (paused) 1.02f else zoom
                    scaleX = s
                    scaleY = s
                }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
                    )
                )
        )

        if (paused) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.5f),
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
                        label = "Share",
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
                        DropdownMenuItem(
                            text = { Text("Report reel", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Outlined.Flag, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { shareMenuOpen = false; onReport() }
                        )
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
                    color = Color.White.copy(alpha = 0.9f),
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
                .height(2.dp)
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
