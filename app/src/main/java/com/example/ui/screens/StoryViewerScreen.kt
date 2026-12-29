package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BuiltInMedia
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookRadius
import com.example.ui.theme.FriendsBookSpacing
import com.example.ui.theme.FriendsBookTheme
import com.example.ui.theme.LocalFriendsBook
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

data class StoryItem(
    val id: String = "",
    val ownerId: String = "",
    val handle: String,
    val timestamp: String,
    val avatarModel: Any,
    val mediaModel: Any,
    val contentDescription: String = "",
    val stickerText: String = "",
    val isCloseFriends: Boolean = false,
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollVotesA: List<String> = emptyList(),
    val pollVotesB: List<String> = emptyList(),
    val questionPrompt: String = "",
    val mentionUsername: String = "",
    val linkUrl: String = "",
    val viewCount: Long = 0L
)

@Composable
fun StoryViewerTabletScreen(
    stories: List<StoryItem>,
    initialIndex: Int = 0,
    currentUserId: String = "",
    onClose: () -> Unit = {},
    onReactHeart: (StoryItem) -> Unit = {},
    onSendReply: (StoryItem, String) -> Unit = { _, _ -> },
    onVotePoll: (StoryItem, Boolean) -> Unit = { _, _ -> },
    onArchiveStory: (StoryItem) -> Unit = {},
    onDeleteStory: (StoryItem) -> Unit = {}
) {
    if (stories.isEmpty()) return
    FriendsBookTheme(darkTheme = true) {
        val fb = LocalFriendsBook.current
        val stageHazeState = remember { HazeState() }
        val backdropHazeState = remember { HazeState() }
        var activeIndex by remember(stories.size, initialIndex) {
            mutableIntStateOf(initialIndex.coerceIn(0, stories.lastIndex))
        }
        var progress by remember(activeIndex) { mutableFloatStateOf(0f) }
        var isPaused by remember { mutableStateOf(false) }
        var isHearted by remember(activeIndex) { mutableStateOf(false) }
        var replyText by remember(activeIndex) { mutableStateOf("") }
        val currentStory = stories[activeIndex.coerceIn(0, stories.lastIndex)]

        LaunchedEffect(activeIndex, isPaused) {
            if (!isPaused) {
                while (progress < 1f) {
                    delay(50L)
                    progress = (progress + 0.01f).coerceAtMost(1f)
                }
                if (activeIndex < stories.lastIndex) {
                    activeIndex++
                } else {
                    onClose()
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(FriendsBookColors.DarkSurfaceContainerLowest)
                .hazeSource(state = backdropHazeState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = FriendsBookSpacing.GutterMd, vertical = FriendsBookSpacing.GutterLg),
            contentAlignment = Alignment.Center
        ) {
            val showSideArrows = maxWidth >= 600.dp && stories.size > 1

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXl)
            ) {
                if (showSideArrows) {
                    LiquidGlassContainer(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button) {
                                if (activeIndex > 0) activeIndex-- else progress = 0f
                            },
                        shape = CircleShape,
                        hazeState = backdropHazeState,
                        blurRadius = 24.dp,
                        darkAlpha = 0.70f,
                        darkBorderAlpha = 0.40f,
                        shadowElevation = 12.dp,
                        forceDark = true
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Previous story",
                            tint = FriendsBookColors.DarkOnSurface,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(22.dp)
                        )
                    }
                }

                // Story Stage
                Box(
                    modifier = Modifier
                        .then(
                            if (showSideArrows) {
                                Modifier
                                    .heightIn(max = 820.dp)
                                    .widthIn(max = 460.dp)
                                    .aspectRatio(460f / 820f)
                            } else {
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            }
                        )
                        .shadow(24.dp, FriendsBookRadius.Xl, clip = false)
                        .clip(FriendsBookRadius.Xl)
                        .background(FriendsBookColors.DarkSurfaceContainer)
                        .border(
                            BorderStroke(1.dp, FriendsBookColors.DarkOutlineVariant.copy(alpha = 0.40f)),
                            FriendsBookRadius.Xl
                        )
                ) {
                    val resolvedMedia: Any = when (val m = currentStory.mediaModel) {
                        is String -> BuiltInMedia.resolveDrawable(m) ?: m
                        else -> m
                    }
                    AsyncImage(
                        model = resolvedMedia,
                        contentDescription = currentStory.contentDescription.ifBlank { "${currentStory.handle}'s story" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = stageHazeState)
                    )

                    // Top Scrim + Progress Segments + Creator Pill
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.85f),
                                        FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.40f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(FriendsBookSpacing.GutterLg),
                        verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXs)
                        ) {
                            stories.indices.forEach { index ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(FriendsBookColors.DarkOnSurface.copy(alpha = 0.35f))
                                ) {
                                    when {
                                        index < activeIndex -> Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(FriendsBookColors.DarkOnSurface)
                                        )
                                        index == activeIndex -> Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(progress)
                                                .clip(CircleShape)
                                                .background(FriendsBookColors.Accent)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassContainer(
                                shape = CircleShape,
                                hazeState = stageHazeState,
                                blurRadius = 24.dp,
                                darkBaseColor = FriendsBookColors.DarkSurfaceContainerLowest,
                                darkAlpha = 0.80f,
                                darkBorderAlpha = 0.40f,
                                shadowElevation = 4.dp,
                                forceDark = true
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = FriendsBookSpacing.GutterMd,
                                        vertical = FriendsBookSpacing.GutterXs
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val resolvedAvatar: Any = when (val a = currentStory.avatarModel) {
                                        is String -> BuiltInMedia.resolveDrawable(a) ?: a
                                        else -> a
                                    }
                                    AsyncImage(
                                        model = resolvedAvatar,
                                        contentDescription = currentStory.handle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, FriendsBookColors.Accent, CircleShape)
                                    )
                                    Text(
                                        text = currentStory.handle,
                                        style = fb.text.titleMd,
                                        color = FriendsBookColors.DarkOnSurface
                                    )
                                    Text(
                                        text = currentStory.timestamp,
                                        style = fb.text.monoSm,
                                        color = FriendsBookColors.DarkOnSurfaceVariant
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXs)) {
                                LiquidGlassContainer(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable(role = Role.Button) { isPaused = !isPaused },
                                    shape = CircleShape,
                                    hazeState = stageHazeState,
                                    blurRadius = 24.dp,
                                    darkAlpha = 0.60f,
                                    darkBorderAlpha = 0.25f,
                                    shadowElevation = 0.dp,
                                    forceDark = true
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                        contentDescription = if (isPaused) "Resume story" else "Pause story",
                                        tint = FriendsBookColors.DarkOnSurface,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(20.dp)
                                    )
                                }
                                LiquidGlassContainer(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable(role = Role.Button, onClick = onClose)
                                        .testTag("story_close_button"),
                                    shape = CircleShape,
                                    hazeState = stageHazeState,
                                    blurRadius = 24.dp,
                                    darkAlpha = 0.60f,
                                    darkBorderAlpha = 0.25f,
                                    shadowElevation = 0.dp,
                                    forceDark = true
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close story",
                                        tint = FriendsBookColors.DarkOnSurface,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Interactive Stickers & Owner Controls Overlay
                    val isOwner = currentUserId.isNotBlank() && currentStory.ownerId == currentUserId
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (currentStory.isCloseFriends) {
                            androidx.compose.material3.Surface(
                                shape = CircleShape,
                                color = Color(0xFF1DB954).copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = "★ Close Friends",
                                    color = Color.White,
                                    style = fb.text.labelSm,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (currentStory.stickerText.isNotBlank()) {
                            androidx.compose.material3.Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = currentStory.stickerText,
                                    color = Color.Black,
                                    style = fb.text.titleMd,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (currentStory.pollQuestion.isNotBlank()) {
                            val totalVotes = (currentStory.pollVotesA.size + currentStory.pollVotesB.size).coerceAtLeast(1)
                            val pctA = (currentStory.pollVotesA.size * 100) / totalVotes
                            val pctB = (currentStory.pollVotesB.size * 100) / totalVotes
                            LiquidGlassContainer(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                hazeState = stageHazeState,
                                darkAlpha = 0.85f,
                                forceDark = true,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(currentStory.pollQuestion, color = Color.White, style = fb.text.titleMd)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        androidx.compose.material3.Surface(
                                            shape = CircleShape,
                                            color = if (currentUserId in currentStory.pollVotesA) FriendsBookColors.Accent else Color.White.copy(alpha = 0.18f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onVotePoll(currentStory, true) }
                                        ) {
                                            Text(
                                                "${currentStory.pollOptionA.ifBlank { "Yes" }} ($pctA%)",
                                                color = if (currentUserId in currentStory.pollVotesA) Color(0xFF2B1700) else Color.White,
                                                style = fb.text.labelSm,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            )
                                        }
                                        androidx.compose.material3.Surface(
                                            shape = CircleShape,
                                            color = if (currentUserId in currentStory.pollVotesB) FriendsBookColors.Accent else Color.White.copy(alpha = 0.18f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onVotePoll(currentStory, false) }
                                        ) {
                                            Text(
                                                "${currentStory.pollOptionB.ifBlank { "No" }} ($pctB%)",
                                                color = if (currentUserId in currentStory.pollVotesB) Color(0xFF2B1700) else Color.White,
                                                style = fb.text.labelSm,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (currentStory.questionPrompt.isNotBlank()) {
                            androidx.compose.material3.Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "Q: ${currentStory.questionPrompt}",
                                    color = Color.White,
                                    style = fb.text.bodyMd,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                        if (currentStory.mentionUsername.isNotBlank()) {
                            androidx.compose.material3.Surface(
                                shape = CircleShape,
                                color = FriendsBookColors.Accent.copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = "@${currentStory.mentionUsername}",
                                    color = Color(0xFF2B1700),
                                    style = fb.text.labelLg,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (currentStory.linkUrl.startsWith("https://")) {
                            val linkCtx = androidx.compose.ui.platform.LocalContext.current
                            androidx.compose.material3.Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.clickable {
                                    runCatching {
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(currentStory.linkUrl))
                                        linkCtx.startActivity(intent)
                                    }
                                }
                            ) {
                                Text(
                                    text = "🔗 ${currentStory.linkUrl.removePrefix("https://").take(28)}",
                                    color = Color(0xFF0A66C2),
                                    style = fb.text.labelLg,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (isOwner) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.material3.Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        "${currentStory.viewCount} views",
                                        color = Color.White,
                                        style = fb.text.labelSm,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                androidx.compose.material3.Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier.clickable { onArchiveStory(currentStory) }
                                ) {
                                    Text(
                                        "Archive",
                                        color = Color.White,
                                        style = fb.text.labelSm,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                androidx.compose.material3.Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFD32F2F).copy(alpha = 0.85f),
                                    modifier = Modifier.clickable { onDeleteStory(currentStory) }
                                ) {
                                    Text(
                                        "Delete",
                                        color = Color.White,
                                        style = fb.text.labelSm,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Scrim + Reply Field
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.40f),
                                        FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .padding(FriendsBookSpacing.GutterLg)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassContainer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = CircleShape,
                                hazeState = stageHazeState,
                                blurRadius = 32.dp,
                                darkAlpha = 0.75f,
                                darkBorderAlpha = 0.50f,
                                shadowElevation = 0.dp,
                                forceDark = true
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = FriendsBookSpacing.GutterLg),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (replyText.isEmpty()) {
                                        Text(
                                            text = "Reply to ${currentStory.handle}...",
                                            style = fb.text.bodyMd,
                                            color = FriendsBookColors.DarkOnSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        singleLine = true,
                                        textStyle = fb.text.bodyMd.copy(color = FriendsBookColors.DarkOnSurface),
                                        cursorBrush = SolidColor(FriendsBookColors.Accent),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            LiquidGlassContainer(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(role = Role.Button) {
                                        isHearted = !isHearted
                                        if (isHearted) onReactHeart(currentStory)
                                    },
                                shape = CircleShape,
                                hazeState = stageHazeState,
                                blurRadius = 32.dp,
                                darkAlpha = 0.75f,
                                darkBorderAlpha = 0.50f,
                                shadowElevation = 0.dp,
                                forceDark = true
                            ) {
                                Icon(
                                    imageVector = if (isHearted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "React with heart",
                                    tint = if (isHearted) FriendsBookColors.Accent else FriendsBookColors.DarkOnSurface,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(20.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .shadow(6.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(FriendsBookColors.DarkPrimary)
                                    .clickable(role = Role.Button) {
                                        if (replyText.isNotBlank()) {
                                            onSendReply(currentStory, replyText.trim())
                                            replyText = ""
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = "Send reply",
                                    tint = FriendsBookColors.DarkOnPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (showSideArrows) {
                    LiquidGlassContainer(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button) {
                                if (activeIndex < stories.lastIndex) activeIndex++ else onClose()
                            },
                        shape = CircleShape,
                        hazeState = backdropHazeState,
                        blurRadius = 24.dp,
                        darkAlpha = 0.70f,
                        darkBorderAlpha = 0.40f,
                        shadowElevation = 12.dp,
                        forceDark = true
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Next story",
                            tint = FriendsBookColors.DarkOnSurface,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
