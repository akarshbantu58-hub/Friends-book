package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiUiState
import com.example.data.Post
import com.example.data.Story
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FriendsBookWordmark
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.FriendsBookColors
import com.example.viewmodel.FriendsBookViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FriendsBookViewModel,
    onOpenCreate: (mode: String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMessages: () -> Unit = {},
    onOpenUserProfile: (String) -> Unit
) {
    val context = LocalContext.current
    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val seenStoryIds by viewModel.seenStoryIds.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val currentProfile = (profileState as? UiState.Success)?.data
    val unreadNotifCount = notifications.count { !it.read }
    val savedIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val savedCollections by viewModel.savedCollections.collectAsStateWithLifecycle()
    val followingIds = remember(myFollows) { myFollows.filter { it.status == "active" }.map { it.followingId }.toSet() }
    val activeStories = remember(stories) { stories.filter { com.example.data.FriendsBookValidators.isStoryActive(it) } }

    var feedFilter by remember { mutableStateOf("for_you") } // for_you | following | latest
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var commentTargetPost by remember { mutableStateOf<Post?>(null) }
    var reportTargetPost by remember { mutableStateOf<Post?>(null) }
    var editTargetPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var collectionTargetPost by remember { mutableStateOf<Post?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(feedState) {
        if (feedState is UiState.Success) {
            val ids = (feedState as UiState.Success<List<Post>>).data.map { it.id }
            viewModel.refreshLikeStatusFor(ids)
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(600L)
            isRefreshing = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { isRefreshing = true },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 74.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Horizontal Stories Tray
                item(key = "stories_tray") {
                    StoriesTray(
                        currentProfile = currentProfile,
                        stories = activeStories,
                        seenStoryIds = seenStoryIds,
                        onAddStory = { onOpenCreate("story") },
                        onOpenStory = { story ->
                            viewModel.recordStoryView(story)
                            activeStory = story
                        }
                    )
                }

                // Feed Filter Pills (For You / Following / Latest)
                item(key = "feed_filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            listOf("for_you" to "For You", "following" to "Following", "latest" to "Latest")
                        ) { (key, label) ->
                            val selected = feedFilter == key
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { feedFilter = key }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                when (val state = feedState) {
                    is UiState.Loading -> {
                        item(key = "feed_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 72.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        item(key = "feed_error") {
                            EmptyStateView(
                                icon = Icons.Outlined.PhotoLibrary,
                                title = "Couldn't load feed",
                                subtitle = state.message,
                                actionLabel = "Retry",
                                onAction = { isRefreshing = true }
                            )
                        }
                    }
                    is UiState.Success -> {
                        val rawPosts = state.data
                        val visible = rawPosts.filter { post ->
                            post.id.isNotBlank() &&
                                post.id !in privateSettings.hiddenPostIds &&
                                post.id !in privateSettings.notInterestedPostIds &&
                                post.userId !in privateSettings.blockedUserIds &&
                                post.userId !in privateSettings.mutedUserIds
                        }.distinctBy { it.id }
                        val posts = when (feedFilter) {
                            "following" -> visible.filter { it.userId in followingIds || it.userId == viewModel.uid }
                            "latest" -> visible.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                            else -> visible.sortedByDescending {
                                (if (it.pinned) 1_000_000L else 0L) + it.likesCount * 2L + it.commentsCount * 3L
                            }
                        }
                        if (posts.isEmpty()) {
                            item(key = "feed_empty") {
                                EmptyStateView(
                                    icon = Icons.Outlined.PhotoLibrary,
                                    title = if (feedFilter == "following") "No posts from following yet" else "Welcome to FriendsBook",
                                    subtitle = if (feedFilter == "following") "Follow friends in Explore to see their latest posts here." else "Share your first photo, story, or reel — or publish a curated starter showcase to see the feed in action.",
                                    actionLabel = if (feedFilter == "following") "Show For You" else "Create First Post",
                                    onAction = {
                                        if (feedFilter == "following") feedFilter = "for_you" else onOpenCreate("post")
                                    },
                                    secondaryActionLabel = if (feedFilter == "following") null else "Load Starter Showcase",
                                    onSecondaryAction = { viewModel.seedStarterShowcase() }
                                )
                            }
                        } else {
                            items(posts, key = { it.id }) { post ->
                                FeedPostCard(
                                    post = post,
                                    isLiked = likedIds.contains(post.id),
                                    isSaved = savedIds.contains(post.id),
                                    isOwnPost = post.userId == viewModel.uid || viewModel.isVerifiedAdmin,
                                    onToggleLike = { viewModel.toggleLike(post) },
                                    onDoubleTapLike = {
                                        if (!likedIds.contains(post.id)) {
                                            viewModel.toggleLike(post)
                                        }
                                    },
                                    onOpenComments = { commentTargetPost = post },
                                    onShare = {
                                        viewModel.incrementShareCount(post.id)
                                        val shareText = "${post.authorUsername} on FriendsBook: ${post.caption}"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share post"))
                                    },
                                    onSendToChat = { shareTargetPost = post },
                                    onAddToCollection = { collectionTargetPost = post },
                                    onToggleSave = { viewModel.toggleSave(post, savedIds.contains(post.id)) },
                                    onEdit = { editTargetPost = post },
                                    onTogglePin = { viewModel.togglePinPost(post.id, !post.pinned) },
                                    onHide = { viewModel.hidePost(post.id) },
                                    onNotInterested = { viewModel.markNotInterested(post.id) },
                                    onReport = { reportTargetPost = post },
                                    onDelete = { viewModel.deletePost(post.id) },
                                    onOpenAuthor = { onOpenUserProfile(post.userId) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass top bar
        LiquidGlassContainer(
            shape = CircleShape,
            lightAlpha = 0.86f,
            darkAlpha = 0.86f,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FriendsBookWordmark(fontSize = 29f)
                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = { onOpenCreate("post") },
                    modifier = Modifier.testTag("home_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddBox,
                        contentDescription = "Create post",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                        if (unreadNotifCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(FriendsBookColors.Accent)
                            )
                        }
                    }
                }
            }
        }

        // Subtle floating pill FAB above the floating dock
        ExtendedFloatingActionButton(
            onClick = { onOpenCreate("post") },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("New Post", fontWeight = FontWeight.SemiBold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 94.dp)
        )
    }

    // Full-screen Liquid Glass Story Viewer
    activeStory?.let { tapped ->
        val viewerItems = remember(activeStories) {
            activeStories.map { s ->
                StoryItem(
                    id = s.id,
                    ownerId = s.userId,
                    handle = s.authorUsername,
                    timestamp = formatRelativeTime(s.createdAt),
                    avatarModel = s.authorAvatarUrl,
                    mediaModel = s.mediaKey,
                    contentDescription = s.caption.ifBlank { "${s.authorUsername}'s story" },
                    stickerText = s.stickerText,
                    isCloseFriends = s.visibility == "close_friends",
                    pollQuestion = s.pollQuestion,
                    pollOptionA = s.pollOptionA,
                    pollOptionB = s.pollOptionB,
                    pollVotesA = s.pollVotesA,
                    pollVotesB = s.pollVotesB,
                    questionPrompt = s.questionPrompt,
                    mentionUsername = s.mentionUsername,
                    linkUrl = s.linkUrl,
                    viewCount = s.viewCount
                )
            }
        }
        val initialIdx = remember(activeStories, tapped.id) {
            activeStories.indexOfFirst { it.id == tapped.id }.coerceAtLeast(0)
        }
        Dialog(
            onDismissRequest = { activeStory = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            StoryViewerTabletScreen(
                stories = viewerItems,
                initialIndex = initialIdx,
                currentUserId = viewModel.uid,
                onClose = { activeStory = null },
                onReactHeart = { item ->
                    activeStories.firstOrNull { it.id == item.id }?.let { viewModel.reactToStory(it, "❤️") }
                },
                onSendReply = { item, text ->
                    activeStories.firstOrNull { it.id == item.id }?.let { viewModel.reactToStory(it, text) }
                },
                onVotePoll = { item, voteA ->
                    viewModel.voteStoryPoll(item.id, voteA)
                },
                onArchiveStory = { item ->
                    viewModel.archiveStory(item.id, true)
                    activeStory = null
                },
                onDeleteStory = { item ->
                    viewModel.deleteStory(item.id)
                    activeStory = null
                }
            )
        }
    }

    // Edit Post Dialog
    editTargetPost?.let { post ->
        var editedCaption by remember(post.id) { mutableStateOf(post.caption) }
        var editedLocation by remember(post.id) { mutableStateOf(post.location) }
        var editedTags by remember(post.id) { mutableStateOf(post.hashtags.joinToString(" ") { "#$it" }) }
        AlertDialog(
            onDismissRequest = { editTargetPost = null },
            title = { Text("Edit post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editedCaption,
                        onValueChange = { editedCaption = it },
                        label = { Text("Caption") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedLocation,
                        onValueChange = { editedLocation = it },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedTags,
                        onValueChange = { editedTags = it },
                        label = { Text("Hashtags") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val tags = editedTags.split(Regex("[\\s,]+")).map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }
                    viewModel.editPost(post.id, editedCaption, editedLocation, tags)
                    editTargetPost = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTargetPost = null }) { Text("Cancel") }
            }
        )
    }

    // Send Post to Chat Dialog
    shareTargetPost?.let { post ->
        AlertDialog(
            onDismissRequest = { shareTargetPost = null },
            title = { Text("Send in chat") },
            text = {
                if (conversations.isEmpty()) {
                    Text("Start a direct message first to share posts with friends.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        conversations.take(8).forEach { conv ->
                            val label = if (conv.groupChat) conv.title.ifBlank { "Group" }
                            else conv.participantNames.entries.firstOrNull { it.key != viewModel.uid }?.value ?: conv.title.ifBlank { "Chat" }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.sharePostToChat(conv, post)
                                        shareTargetPost = null
                                    }
                            ) {
                                Text(label, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { shareTargetPost = null }) { Text("Close") }
            }
        )
    }

    // Add to Saved Collection Dialog
    collectionTargetPost?.let { post ->
        var newColName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { collectionTargetPost = null },
            title = { Text("Save to collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedCollections.forEach { col ->
                        val contains = post.id in col.postIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (contains) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.togglePostInCollection(col.id, post.id, !contains)
                                    collectionTargetPost = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(col.name, style = MaterialTheme.typography.bodyMedium)
                                Text(if (contains) "Added" else "+ Add", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newColName,
                        onValueChange = { newColName = it },
                        placeholder = { Text("Create new collection") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (newColName.isNotBlank()) {
                        TextButton(onClick = {
                            viewModel.createSavedCollection(newColName)
                            newColName = ""
                        }) { Text("+ Create collection") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { collectionTargetPost = null }) { Text("Done") }
            }
        )
    }

    // Comments Bottom Sheet with Gemini AI suggested replies
    commentTargetPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            viewModel = viewModel,
            onDismiss = { commentTargetPost = null }
        )
    }

    // Report Post Dialog
    reportTargetPost?.let { post ->
        ReportContentDialog(
            targetLabel = "@${post.authorUsername}'s ${post.mediaType}",
            onDismiss = { reportTargetPost = null },
            onSubmit = { reason, details ->
                viewModel.submitReport("post", post.id, reason, details)
                reportTargetPost = null
            }
        )
    }
}

@Composable
private fun StoriesTray(
    currentProfile: UserProfile?,
    stories: List<Story>,
    seenStoryIds: Set<String>,
    onAddStory: () -> Unit,
    onOpenStory: (Story) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Your Story bubble
        item(key = "your_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable(onClick = onAddStory)
                    .testTag("your_story_button")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    StoryAvatar(
                        avatarUrl = currentProfile?.avatarUrl ?: "",
                        username = currentProfile?.username ?: "You",
                        size = 64.dp,
                        hasUnseenStory = false
                    )
                    Surface(
                        shape = CircleShape,
                        color = FriendsBookColors.Accent,
                        modifier = Modifier
                            .size(22.dp)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add to your story",
                                tint = Color(0xFF2B1700),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Your story",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(stories.filter { it.id.isNotBlank() }.distinctBy { it.id }, key = { it.id }) { story ->
            val seen = seenStoryIds.contains(story.id)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onOpenStory(story) }
            ) {
                StoryAvatar(
                    avatarUrl = story.authorAvatarUrl,
                    username = story.authorUsername,
                    size = 64.dp,
                    hasUnseenStory = true,
                    isSeen = seen,
                    isCloseFriends = story.visibility == "close_friends"
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = story.authorUsername,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (seen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FeedPostCard(
    post: Post,
    isLiked: Boolean,
    isSaved: Boolean,
    isOwnPost: Boolean,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onSendToChat: () -> Unit = {},
    onAddToCollection: () -> Unit = {},
    onToggleSave: () -> Unit,
    onEdit: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onHide: () -> Unit = {},
    onNotInterested: () -> Unit = {},
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    var showHeartOverlay by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var captionExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartOverlay) {
        if (showHeartOverlay) {
            delay(650L)
            showHeartOverlay = false
        }
    }

    LiquidGlassContainer(
        shape = RoundedCornerShape(24.dp),
        lightAlpha = 0.88f,
        darkAlpha = 0.88f,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Post header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoryAvatar(
                avatarUrl = post.authorAvatarUrl,
                username = post.authorUsername,
                size = 34.dp,
                modifier = Modifier.clickable(onClick = onOpenAuthor)
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenAuthor)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = post.authorUsername,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.authorVerified) {
                        VerifiedBadge(size = 13.dp)
                    }
                    if (post.pinned) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "PINNED",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (post.location.isNotBlank() || post.collaboratorUsername.isNotBlank()) {
                    Text(
                        text = buildString {
                            if (post.location.isNotBlank()) append(post.location)
                            if (post.collaboratorUsername.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append("with @${post.collaboratorUsername}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreHoriz,
                        contentDescription = "Post options",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isSaved) "Remove bookmark" else "Save post") },
                        leadingIcon = {
                            Icon(
                                if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleSave()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to collection") },
                        onClick = {
                            menuExpanded = false
                            onAddToCollection()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Send to chat") },
                        onClick = {
                            menuExpanded = false
                            onSendToChat()
                        }
                    )
                    if (isOwnPost) {
                        DropdownMenuItem(
                            text = { Text("Edit post") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (post.pinned) "Unpin post" else "Pin to top") },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Not interested") },
                            onClick = {
                                menuExpanded = false
                                onNotInterested()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hide post") },
                            onClick = {
                                menuExpanded = false
                                onHide()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Report post") },
                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onReport()
                        }
                    )
                    if (isOwnPost) {
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }

        // Media viewport (rounded 18dp inner container + carousel pager + double-tap amber heart burst)
        val urls = post.mediaUrls.ifEmpty { listOf("") }
        val pagerState = rememberPagerState(pageCount = { urls.size })
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .aspectRatio(if (post.mediaType == "reel") 4f / 5f else 4f / 4.2f)
                .pointerInput(post.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            showHeartOverlay = true
                            onDoubleTapLike()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                MediaImage(
                    mediaKeyOrUrl = urls[page],
                    contentDescription = post.caption.ifBlank { "Post by ${post.authorUsername}" },
                    filterName = post.filterName,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (urls.size > 1) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${urls.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            DoubleTapHeartOverlay(visible = showHeartOverlay)
        }

        // Engagement action bar (48dp accessible IconButtons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_post_${post.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike post" else "Like post",
                    tint = if (isLiked) FriendsBookColors.Accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(25.dp)
                )
            }
            IconButton(onClick = onOpenComments) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(23.dp)
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = "Share post",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Carousel indicator dots centered
            if (urls.size > 1) {
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(urls.size) { index ->
                        val active = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (active) 6.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) FriendsBookColors.Accent
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            IconButton(onClick = onToggleSave) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isSaved) "Unsave post" else "Save post",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Metadata stack: likes, caption with hashtags, comments preview, timestamp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (post.likesCount > 0 || isLiked) {
                Text(
                    text = "${formatCompactCount(post.likesCount.coerceAtLeast(if (isLiked) 1 else 0))} likes",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (post.caption.isNotBlank() || post.hashtags.isNotEmpty()) {
                val hashtagColor = MaterialTheme.colorScheme.primary
                val richCaption = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(post.authorUsername)
                        append("  ")
                    }
                    append(post.caption)
                    if (post.hashtags.isNotEmpty()) {
                        append(" ")
                        post.hashtags.forEach { tag ->
                            withStyle(SpanStyle(color = hashtagColor)) {
                                append("#${tag.removePrefix("#")} ")
                            }
                        }
                    }
                }
                Text(
                    text = richCaption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (captionExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { captionExpanded = !captionExpanded }
                )
            }

            if (post.commentsCount > 0) {
                Text(
                    text = "View all ${post.commentsCount} comments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 2.dp)
                )
            }

            Text(
                text = formatRelativeTime(post.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    viewModel: FriendsBookViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val comments by remember(post.id) { viewModel.observeComments(post.id, post.visibility) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val aiRepliesState by viewModel.aiRepliesState.collectAsStateWithLifecycle()

    var draftText by remember { mutableStateOf("") }
    var replyTargetId by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Comments",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { viewModel.suggestReplies(post.caption.ifBlank { "Nice photo!" }) }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = FriendsBookColors.Accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("AI Replies", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
            }

            HairlineDivider()
            Spacer(Modifier.height(10.dp))

            // AI suggested reply chips
            when (val ai = aiRepliesState) {
                is AiUiState.Loading -> {
                    Text(
                        "Generating reply ideas...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                is AiUiState.Success -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        items(ai.data) { suggestion ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { draftText = suggestion }
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                is AiUiState.Error -> {
                    Text(
                        text = ai.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                else -> Unit
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No comments yet. Start the conversation!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(comments, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            StoryAvatar(
                                avatarUrl = comment.authorAvatarUrl,
                                username = comment.authorUsername,
                                size = 32.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                            append(comment.authorUsername)
                                            append("  ")
                                        }
                                        append(comment.text)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = formatRelativeTime(comment.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Reply",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable {
                                            replyTargetId = comment.id
                                            draftText = "@${comment.authorUsername} "
                                        }
                                    )
                                    val commentLiked = viewModel.uid in comment.likedBy
                                    Text(
                                        text = if (comment.likesCount > 0) "♥ ${comment.likesCount}" else if (commentLiked) "♥ Liked" else "Like",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (commentLiked) FriendsBookColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable {
                                            viewModel.toggleCommentLike(post.id, comment)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Add a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    enabled = draftText.isNotBlank(),
                    onClick = {
                        viewModel.addComment(post, draftText, replyTargetId)
                        draftText = ""
                        replyTargetId = null
                    }
                ) {
                    Text("Post", color = if (draftText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ReportContentDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf("Spam", "Harassment", "Misinformation", "Inappropriate content")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reasons.forEach { reason ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedReason == reason) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedReason = reason }
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedReason == reason) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Additional details (optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(selectedReason, details) }) {
                Text("Submit Report", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
