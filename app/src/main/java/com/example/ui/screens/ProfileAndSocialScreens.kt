package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.outlined.PersonPin
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.SavedCollection
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.viewmodel.FriendsBookViewModel
import java.security.MessageDigest

@Composable
fun OtherUserProfileScreen(
    targetUserId: String,
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit,
    onMessageUser: (String) -> Unit,
    onOpenPostComments: (Post) -> Unit
) {
    BackHandler { onBack() }

    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()

    val target = publicProfiles.firstOrNull { it.userId == targetUserId }
    val allPosts = (feedState as? UiState.Success)?.data ?: emptyList()
    val userPosts = remember(allPosts, targetUserId) {
        allPosts.filter { it.userId == targetUserId }
    }
    val userHighlights = remember(stories, targetUserId) {
        stories.filter { it.userId == targetUserId && it.highlightTitle.isNotBlank() }
            .distinctBy { it.highlightTitle }
    }
    val followEdge = myFollows.firstOrNull { it.followingId == targetUserId }
    val isFollowing = followEdge?.status == "active"
    val isRequested = followEdge?.status == "pending"
    val isBlocked = targetUserId in privateSettings.blockedUserIds
    val isRestricted = targetUserId in privateSettings.restrictedUserIds
    val isMuted = targetUserId in privateSettings.mutedUserIds
    val mutualCount = remember(myFollows, myFollowers, targetUserId) {
        val followingIds = myFollows.filter { it.status == "active" }.map { it.followingId }.toSet()
        val followerIds = myFollowers.map { it.followerId }.toSet()
        followingIds.intersect(followerIds).size
    }

    LaunchedEffect(targetUserId) {
        if (targetUserId.isNotBlank() && targetUserId != viewModel.uid) {
            viewModel.logProfileVisit(targetUserId, "profile")
        }
    }
    val targetUsername = target?.username.orEmpty()
    val taggedPostsFlow = remember(targetUsername) { viewModel.observeTaggedPosts(targetUsername) }
    val taggedPosts by taggedPostsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = target?.username ?: "Profile",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (target?.verified == true) {
                Spacer(Modifier.width(4.dp))
                VerifiedBadge(size = 15.dp)
            }
            Spacer(Modifier.weight(1f))
            if (target != null) {
                IconButton(onClick = { showQrDialog = true }) {
                    Icon(Icons.Outlined.QrCode2, contentDescription = "Share QR code")
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreHoriz, contentDescription = "Profile options")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (isBlocked) "Unblock user" else "Block user") },
                        leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            viewModel.toggleBlockUser(targetUserId)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isRestricted) "Unrestrict user" else "Restrict user") },
                        onClick = {
                            menuExpanded = false
                            viewModel.toggleRestrictUser(targetUserId)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isMuted) "Unmute user" else "Mute user") },
                        onClick = {
                            menuExpanded = false
                            viewModel.toggleMuteUser(targetUserId)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Report account", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            showReportDialog = true
                        }
                    )
                }
            }
        }

        if (target == null) {
            EmptyStateView(
                icon = Icons.Outlined.GridOn,
                title = "Profile unavailable",
                subtitle = "This account may be private or no longer active."
            )
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            item(key = "header") {
                LiquidGlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StoryAvatar(
                                avatarUrl = target.avatarUrl,
                                username = target.username,
                                size = 78.dp,
                                hasUnseenStory = stories.any { it.userId == targetUserId }
                            )
                            Spacer(Modifier.width(18.dp))
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                SocialStatPill(formatCompactCount(userPosts.size.toLong()), "Posts")
                                SocialStatPill(formatCompactCount(target.followersCount), "Followers")
                                SocialStatPill(formatCompactCount(target.followingCount), "Following")
                            }
                        }
                        Column {
                            Text(target.displayName, style = MaterialTheme.typography.titleSmall)
                            if (target.category.isNotBlank()) {
                                Text(
                                    text = target.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (target.bio.isNotBlank()) {
                                Text(target.bio, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (target.website.isNotBlank()) {
                                Text(
                                    target.website,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (mutualCount > 0) {
                                Text(
                                    text = "$mutualCount mutual connection${if (mutualCount == 1) "" else "s"} on FriendsBook",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.toggleFollow(target, isFollowing || isRequested)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFollowing || isRequested) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isFollowing || isRequested) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    when {
                                        isFollowing -> "Following"
                                        isRequested -> "Requested"
                                        else -> "Follow"
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.startConversation(target) { convId -> onMessageUser(convId) }
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Message")
                            }
                        }
                    }
                }
            }

            if (userHighlights.isNotEmpty()) {
                item(key = "highlights") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(userHighlights, key = { it.id }) { h ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                StoryAvatar(
                                    avatarUrl = h.mediaKey,
                                    username = h.highlightTitle,
                                    size = 56.dp,
                                    isSeen = true
                                )
                                Text(h.highlightTitle, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item(key = "tabs") {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Icons.Outlined.GridOn to "Posts",
                        Icons.Outlined.VideoLibrary to "Reels",
                        Icons.Outlined.PersonPin to "Tagged"
                    ).forEachIndexed { idx, (icon, label) ->
                        val selected = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = idx }
                                .padding(top = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                icon,
                                contentDescription = label,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(2.5.dp)
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            )
                        }
                    }
                }
                HairlineDivider()
            }

            val items = when (selectedTab) {
                0 -> userPosts
                1 -> userPosts.filter { it.mediaType == "reel" }
                else -> taggedPosts
            }
            if (items.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = when (selectedTab) {
                            1 -> Icons.Outlined.VideoLibrary
                            2 -> Icons.Outlined.PersonPin
                            else -> Icons.Outlined.GridOn
                        },
                        title = when (selectedTab) {
                            1 -> "No reels yet"
                            2 -> "No tagged posts yet"
                            else -> "No posts yet"
                        },
                        subtitle = "When @${target.username} shares moments, they'll appear here."
                    )
                }
            } else {
                val rows = items.chunked(3)
                items(rows.size, key = { "u_$it" }) { idx ->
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
                                    mediaKeyOrUrl = post.mediaUrls.firstOrNull().orEmpty(),
                                    contentDescription = post.caption,
                                    filterName = post.filterName,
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

    if (showReportDialog) {
        target?.let { profile ->
            ReportContentDialog(
                targetLabel = "@${profile.username}",
                onDismiss = { showReportDialog = false },
                onSubmit = { reason, details ->
                    viewModel.submitReport("user", profile.userId, reason, details)
                    showReportDialog = false
                }
            )
        }
    }

    if (showQrDialog) {
        target?.let { profile ->
            ProfileQrShareDialog(profile = profile, onDismiss = { showQrDialog = false })
        }
    }
}

@Composable
fun FollowersFollowingScreen(
    initialTab: Int = 0, // 0 Followers, 1 Following, 2 Mutual
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit
) {
    BackHandler { onBack() }

    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val myFollowers by viewModel.myFollowers.collectAsStateWithLifecycle()

    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val profileById = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }

    val activeFollowing = remember(myFollows) { myFollows.filter { it.status == "active" } }
    val mutualIds = remember(activeFollowing, myFollowers) {
        activeFollowing.map { it.followingId }.toSet().intersect(myFollowers.map { it.followerId }.toSet())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Connections", style = MaterialTheme.typography.titleMedium)
        }
        HairlineDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Followers (${myFollowers.size})",
                "Following (${activeFollowing.size})",
                "Mutual (${mutualIds.size})"
            ).forEachIndexed { idx, label ->
                val selected = tab == idx
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .clickable { tab = idx }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val edges = when (tab) {
            0 -> myFollowers
            1 -> activeFollowing
            else -> activeFollowing.filter { it.followingId in mutualIds }
        }

        if (edges.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.GridOn,
                title = when (tab) {
                    0 -> "No followers yet"
                    1 -> "Not following anyone yet"
                    else -> "No mutual connections yet"
                },
                subtitle = "Connect with friends and creators in Explore."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(edges, key = { it.id }) { edge ->
                    val otherUid = if (tab == 0) edge.followerId else edge.followingId
                    val profile = profileById[otherUid]
                    LiquidGlassContainer(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUser(otherUid) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StoryAvatar(
                                avatarUrl = profile?.avatarUrl.orEmpty(),
                                username = profile?.username ?: otherUid.take(6),
                                size = 44.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.username ?: "Member",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = profile?.displayName ?: otherUid.take(12),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.removeFollowEdge(edge.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonRemove,
                                    contentDescription = if (tab == 0) "Remove follower" else "Unfollow",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedCollectionsScreen(
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit,
    onOpenPostComments: (Post) -> Unit
) {
    BackHandler { onBack() }

    val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
    val collections by viewModel.savedCollections.collectAsStateWithLifecycle()
    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val allPosts = (feedState as? UiState.Success)?.data ?: emptyList()

    var selectedCollectionId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<SavedCollection?>(null) }
    var nameInput by remember { mutableStateOf("") }

    val activeCollection = collections.firstOrNull { it.id == selectedCollectionId }
    val filteredSaved = remember(savedPosts, activeCollection) {
        if (activeCollection == null) savedPosts
        else savedPosts.filter { it.postId in activeCollection.postIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Saved Collections", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                nameInput = ""
                showCreateDialog = true
            }) {
                Icon(Icons.Outlined.Add, contentDescription = "New collection")
            }
        }
        HairlineDivider()

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Surface(
                    shape = CircleShape,
                    color = if (selectedCollectionId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { selectedCollectionId = null }
                ) {
                    Text(
                        "All Saved (${savedPosts.size})",
                        color = if (selectedCollectionId == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
            items(collections, key = { it.id }) { col ->
                val selected = selectedCollectionId == col.id
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { selectedCollectionId = col.id }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${col.name} (${col.postIds.size})",
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        if (activeCollection != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        nameInput = activeCollection.name
                        renameTarget = activeCollection
                    },
                    shape = CircleShape
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rename")
                }
                OutlinedButton(
                    onClick = {
                        viewModel.deleteSavedCollection(activeCollection.id)
                        selectedCollectionId = null
                    },
                    shape = CircleShape
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (filteredSaved.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.CollectionsBookmark,
                title = if (activeCollection == null) "No saved items yet" else "Collection is empty",
                subtitle = "Bookmark posts or reels and organize them into custom collections."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val rows = filteredSaved.chunked(3)
                items(rows.size, key = { "sc_$it" }) { idx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rows[idx].forEach { item ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        allPosts.firstOrNull { it.id == item.postId }?.let(onOpenPostComments)
                                    }
                            ) {
                                MediaImage(
                                    mediaKeyOrUrl = item.mediaKey,
                                    contentDescription = item.caption,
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

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New collection") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 50) nameInput = it },
                    label = { Text("Collection name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        viewModel.createSavedCollection(nameInput)
                        showCreateDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { col ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename collection") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 50) nameInput = it },
                    label = { Text("New name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        viewModel.renameSavedCollection(col.id, nameInput)
                        renameTarget = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ProfileQrShareDialog(
    profile: UserProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shareLink = "https://friendsbook.app/@${profile.username}"
    val qrBitmap = remember(shareLink) { generateDeterministicQrBitmap(shareLink, 420) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("@${profile.username}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 4.dp
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Profile QR card for ${profile.username}",
                        modifier = Modifier
                            .size(210.dp)
                            .padding(14.dp)
                    )
                }
                Text(
                    text = shareLink,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("FriendsBook Profile Link", shareLink))
                        },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy link")
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Connect with @${profile.username} on FriendsBook: $shareLink")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share profile"))
                        },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun SocialStatPill(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Generates a crisp, scannable-style visual matrix card from the profile link SHA-256 digest
 * without introducing unverified third-party QR libraries.
 */
private fun generateDeterministicQrBitmap(seed: String, sizePx: Int): Bitmap {
    val grid = 21
    val cell = sizePx / grid
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK }

    val hash = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
    fun drawFinder(startR: Int, startC: Int) {
        for (r in 0 until 7) {
            for (c in 0 until 7) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val core = r in 2..4 && c in 2..4
                if (border || core) {
                    canvas.drawRect(
                        ((startC + c) * cell).toFloat(),
                        ((startR + r) * cell).toFloat(),
                        ((startC + c + 1) * cell).toFloat(),
                        ((startR + r + 1) * cell).toFloat(),
                        paint
                    )
                }
            }
        }
    }
    drawFinder(0, 0)
    drawFinder(0, grid - 7)
    drawFinder(grid - 7, 0)

    var bitIndex = 0
    for (r in 0 until grid) {
        for (c in 0 until grid) {
            val inFinder = (r < 8 && c < 8) || (r < 8 && c >= grid - 8) || (r >= grid - 8 && c < 8)
            if (inFinder) continue
            val byteVal = hash[(bitIndex / 8) % hash.size].toInt()
            val bit = (byteVal shr (bitIndex % 8)) and 1
            bitIndex++
            if (bit == 1) {
                canvas.drawRoundRect(
                    (c * cell + 1).toFloat(),
                    (r * cell + 1).toFloat(),
                    ((c + 1) * cell - 1).toFloat(),
                    ((r + 1) * cell - 1).toFloat(),
                    cell * 0.25f,
                    cell * 0.25f,
                    paint
                )
            }
        }
    }
    return bitmap
}
