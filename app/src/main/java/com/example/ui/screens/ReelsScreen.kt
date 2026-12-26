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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.UiState
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiquidGlassSurface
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
    val savedIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }

    val allPosts = (feedState as? UiState.Success)?.data ?: emptyList()
    val reels = remember(allPosts) {
        val explicit = allPosts.filter { it.mediaType == "reel" }
        explicit.ifEmpty { allPosts }
    }

    var commentTarget by remember { mutableStateOf<Post?>(null) }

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
                    title = "No reels yet",
                    subtitle = "Create a vertical reel with music attribution and AI captions.",
                    actionLabel = "Create Reel",
                    onAction = onOpenCreateReel
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                ReelPageItem(
                    post = reel,
                    isLiked = likedIds.contains(reel.id),
                    isSaved = savedIds.contains(reel.id),
                    onToggleLike = { viewModel.toggleLike(reel) },
                    onDoubleTapLike = {
                        if (!likedIds.contains(reel.id)) viewModel.toggleLike(reel)
                    },
                    onOpenComments = { commentTarget = reel },
                    onToggleSave = { viewModel.toggleSave(reel, savedIds.contains(reel.id)) },
                    onShare = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Watch @${reel.authorUsername}'s reel on FriendsBook: ${reel.caption}")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share reel"))
                    },
                    onOpenAuthor = { onOpenAuthor(reel.userId) }
                )
            }
        }

        // Frosted Liquid Glass top pill overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassSurface(
                shape = CircleShape,
                alpha = 0.56f,
                shadowElevation = 6.dp,
                darkStyle = true,
                containerColor = Color(0xFF1A1410).copy(alpha = 0.52f)
            ) {
                Text(
                    text = "Reels",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            LiquidGlassSurface(
                shape = CircleShape,
                alpha = 0.56f,
                shadowElevation = 6.dp,
                darkStyle = true,
                containerColor = Color(0xFF1A1410).copy(alpha = 0.52f),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(onClick = onOpenCreateReel, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = "Create reel",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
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
}

@Composable
private fun ReelPageItem(
    post: Post,
    isLiked: Boolean,
    isSaved: Boolean,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    var paused by remember { mutableStateOf(false) }
    var showHeart by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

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

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )

        // Center pause/play indicator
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

        // Right-side floating Liquid Glass action column
        LiquidGlassSurface(
            shape = CircleShape,
            alpha = 0.48f,
            shadowElevation = 8.dp,
            darkStyle = true,
            containerColor = Color(0xFF1A1410).copy(alpha = 0.46f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 104.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                ReelAction(
                    icon = Icons.AutoMirrored.Outlined.Send,
                    tint = Color.White,
                    label = "Share",
                    onClick = onShare
                )
                ReelAction(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    tint = if (isSaved) FriendsBookColors.Accent else Color.White,
                    label = if (isSaved) "Saved" else "Save",
                    onClick = onToggleSave
                )

                Spacer(Modifier.height(2.dp))
                // Spinning audio disc
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .rotate(if (paused) 0f else spin)
                        .clip(CircleShape)
                        .background(Color(0xFF1F1B17))
                        .border(2.dp, FriendsBookColors.Accent.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = "Audio track",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Bottom creator info cleared above floating dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f)
                .padding(start = 16.dp, bottom = 102.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Transparent,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = if (paused) "Paused" else "Reel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            }
        }

        // Hairline playback progress bar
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
