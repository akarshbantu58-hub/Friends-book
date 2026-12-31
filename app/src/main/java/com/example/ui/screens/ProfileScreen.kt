package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.PersonPin
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.UiState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.FriendsBookColors
import com.example.viewmodel.FriendsBookViewModel

@Composable
fun ProfileScreen(
    viewModel: FriendsBookViewModel,
    onOpenCreate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenPostComments: (Post) -> Unit,
    onOpenConnections: (Int) -> Unit = {},
    onOpenCreatorDashboard: () -> Unit = {},
    onOpenCollections: () -> Unit = {}
) {
    val context = LocalContext.current
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPosts.collectAsStateWithLifecycle()
    val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val myAllStories by viewModel.myAllStories.collectAsStateWithLifecycle()
    val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val myPosts = (myPostsState as? UiState.Success)?.data ?: emptyList()
    val sortedMyPosts = remember(myPosts) {
        myPosts.sortedWith(compareByDescending<Post> { it.pinned }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L })
    }
    val myHighlights = remember(myAllStories, stories) {
        (myAllStories + stories.filter { it.userId == viewModel.uid })
            .filter { it.highlightTitle.isNotBlank() }
            .distinctBy { it.highlightTitle }
    }

    val myUsername = profile?.username.orEmpty()
    val taggedPostsFlow = remember(myUsername) { viewModel.observeTaggedPosts(myUsername) }
    val taggedPosts by taggedPostsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) } // 0 Grid, 1 Reels, 2 Tagged, 3 Saved
    var showQrDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Profile top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (profile?.privateAccount == true) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Private account",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = profile?.username ?: "profile",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (profile?.verified == true) {
                Spacer(Modifier.width(4.dp))
                VerifiedBadge(size = 16.dp)
            }
            Spacer(Modifier.weight(1f))
            if (profile != null) {
                IconButton(onClick = { showQrDialog = true }) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Outlined.QrCode2,
                        contentDescription = "Profile QR code"
                    )
                }
            }
            IconButton(onClick = { onOpenCreate("post") }) {
                Icon(Icons.Outlined.AddBox, contentDescription = "Create post")
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Menu, contentDescription = "Settings and menu")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp)
        ) {
            item(key = "profile_header") {
                LiquidGlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    lightAlpha = 0.88f,
                    darkAlpha = 0.88f,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenEditProfile)
                            ) {
                                StoryAvatar(
                                    avatarUrl = profile?.avatarUrl ?: "",
                                    username = profile?.username ?: "FB",
                                    size = 82.dp,
                                    hasUnseenStory = stories.any { it.userId == viewModel.uid }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = "Change profile photo",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(20.dp))
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatBlock(formatCompactCount(sortedMyPosts.size.toLong()), "Posts")
                                StatBlock(
                                    count = formatCompactCount(maxOf(profile?.followersCount ?: 0L, myFollowers.size.toLong())),
                                    label = "Followers",
                                    onClick = { onOpenConnections(0) }
                                )
                                StatBlock(
                                    count = formatCompactCount(maxOf(profile?.followingCount ?: 0L, myFollows.count { it.status == "active" }.toLong())),
                                    label = "Following",
                                    onClick = { onOpenConnections(1) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = profile?.displayName ?: "FriendsBook Member",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!profile?.bio.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile?.bio ?: "",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "+ Add bio",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(onClick = onOpenEditProfile)
                            )
                        }
                        if (!profile?.website.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile?.website ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (profile?.category?.isNotBlank() == true) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenCreatorDashboard)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("Insights", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenCollections)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("Collections", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenEditProfile,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Edit profile", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = {
                                    if (profile != null) {
                                        showQrDialog = true
                                    } else {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Join me on FriendsBook!")
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share profile"))
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Share profile", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Highlights tray
            if (myHighlights.isNotEmpty()) {
                item(key = "highlights") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(myHighlights, key = { it.id }) { item ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                StoryAvatar(
                                    avatarUrl = item.mediaKey,
                                    username = item.highlightTitle,
                                    size = 58.dp,
                                    isSeen = true
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.highlightTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 4-tab icon strip (Grid / Reels / Tagged / Saved)
            item(key = "tabs_strip") {
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    ProfileTabIcon(
                        icon = Icons.Outlined.GridOn,
                        label = "Posts",
                        selected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 }
                    )
                    ProfileTabIcon(
                        icon = Icons.Outlined.VideoLibrary,
                        label = "Reels",
                        selected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 }
                    )
                    ProfileTabIcon(
                        icon = Icons.Outlined.PersonPin,
                        label = "Tagged",
                        selected = selectedTab == 2,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 2 }
                    )
                    ProfileTabIcon(
                        icon = Icons.Outlined.BookmarkBorder,
                        label = "Saved",
                        selected = selectedTab == 3,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 3 }
                    )
                }
                HairlineDivider()
            }

            // Tab content grid
            when (selectedTab) {
                0, 1, 2 -> {
                    val items = when (selectedTab) {
                        0 -> myPosts
                        1 -> myPosts.filter { it.mediaType == "reel" }
                        else -> taggedPosts
                    }
                    if (items.isEmpty()) {
                        item(key = "grid_empty") {
                            EmptyStateView(
                                icon = when (selectedTab) {
                                    1 -> Icons.Outlined.VideoLibrary
                                    2 -> Icons.Outlined.PersonPin
                                    else -> Icons.Outlined.GridOn
                                },
                                title = when (selectedTab) {
                                    1 -> "No reels yet"
                                    2 -> "No tagged posts yet"
                                    else -> "Share photos & reels"
                                },
                                subtitle = if (selectedTab == 2) {
                                    "When people mention @${profile?.username ?: "you"} in captions, posts appear here."
                                } else {
                                    "Posts you share will appear on your FriendsBook grid."
                                },
                                actionLabel = if (selectedTab == 2) null else "Create",
                                onAction = if (selectedTab == 2) null else {
                                    { onOpenCreate(if (selectedTab == 1) "reel" else "post") }
                                }
                            )
                        }
                    } else {
                        val rows = items.chunked(3)
                        items(rows.size, key = { "p_$it" }) { idx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rows[idx].forEach { post ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenPostComments(post) }
                                    ) {
                                        MediaImage(
                                            mediaKeyOrUrl = post.mediaUrls.firstOrNull() ?: "",
                                            contentDescription = post.caption,
                                            filterName = post.filterName,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (post.mediaType == "reel") {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Reel",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(18.dp)
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rows[idx].size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                else -> {
                    if (savedPosts.isEmpty()) {
                        item(key = "saved_empty") {
                            EmptyStateView(
                                icon = Icons.Outlined.BookmarkBorder,
                                title = "No saved posts",
                                subtitle = "Tap the bookmark icon on any post or reel to keep it here."
                            )
                        }
                    } else {
                        val rows = savedPosts.chunked(3)
                        items(rows.size, key = { "s_$it" }) { idx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rows[idx].forEach { saved ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
                                        MediaImage(
                                            mediaKeyOrUrl = saved.mediaKey,
                                            contentDescription = saved.caption,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                repeat(3 - rows[idx].size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrDialog && profile != null) {
        ProfileQrShareDialog(profile = profile, onDismiss = { showQrDialog = false })
    }
}

@Composable
private fun StatBlock(count: String, label: String, onClick: (() -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileTabIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) FriendsBookColors.Accent else Color.Transparent)
        )
    }
}
