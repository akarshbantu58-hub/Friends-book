package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FriendsBookInterests
import com.example.data.SuggestedUserResult
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.FriendsBookColors
import com.example.viewmodel.FriendsBookViewModel
import kotlinx.coroutines.delay

@Composable
fun DiscoverPeopleScreen(
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenInterests: () -> Unit
) {
    BackHandler { onBack() }

    val colors = MaterialTheme.colorScheme
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchUserResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearchingUsers.collectAsStateWithLifecycle()
    val searchHasMore by viewModel.searchHasMore.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val suggestedUsers by viewModel.suggestedUsers.collectAsStateWithLifecycle()
    val newCreators by viewModel.discoverNewCreators.collectAsStateWithLifecycle()
    val popularCreators by viewModel.discoverPopularCreators.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val me = (profileState as? UiState.Success)?.data

    var localInput by remember { mutableStateOf(searchQuery) }
    var activeFilter by remember { mutableStateOf("Suggested") } // Suggested | New Users | Popular | By Interest

    val followingIds = remember(myFollows) {
        myFollows.filter { it.status == "active" || it.status == "pending" }.map { it.followingId }.toSet()
    }
    val blockedSet = remember(privateSettings.blockedUserIds) { privateSettings.blockedUserIds.toSet() }

    LaunchedEffect(Unit) {
        viewModel.refreshDiscoverCreators()
    }

    LaunchedEffect(localInput) {
        delay(240L)
        viewModel.searchUsers(localInput)
    }

    val filteredNew = remember(newCreators, blockedSet, viewModel.uid) {
        newCreators.filter { it.userId != viewModel.uid && it.userId !in blockedSet }
    }
    val filteredPopular = remember(popularCreators, blockedSet, viewModel.uid) {
        popularCreators.filter { it.userId != viewModel.uid && it.userId !in blockedSet }
    }
    val interestMatches = remember(suggestedUsers) {
        suggestedUsers.filter { it.sharedInterests.isNotEmpty() || it.bucket == "interest" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("discover_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Discover People",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenInterests) {
                Text("Interests", color = colors.primary)
            }
        }

        // Prefix Search Input
        LiquidGlassContainer(
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (localInput.isEmpty()) {
                        Text(
                            text = "Search @username or name...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = localInput,
                        onValueChange = { localInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(FriendsBookColors.Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_search_input")
                    )
                }
                if (isSearching) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else if (localInput.isNotEmpty()) {
                    IconButton(onClick = { localInput = ""; viewModel.searchUsers("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (localInput.trim().isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Matching accounts",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurfaceVariant
                        )
                        TextButton(onClick = { viewModel.recordSearchQuery(localInput.trim()) }) {
                            Text("Save search")
                        }
                    }
                }
                if (!isSearching && searchResults.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.Search,
                            title = "No users found",
                            subtitle = "Try a shorter username prefix or full display name."
                        )
                    }
                } else {
                    items(searchResults, key = { it.userId.ifBlank { it.id } }) { user ->
                        DiscoverUserCard(
                            profile = user,
                            reason = if (user.category.isNotBlank()) user.category else "${formatCompactCount(user.followersCount)} followers",
                            isFollowing = user.userId in followingIds,
                            onFollowToggle = { viewModel.toggleFollow(user, user.userId in followingIds) },
                            onDismiss = null,
                            onOpen = {
                                viewModel.recordSearchQuery(user.username)
                                onOpenUserProfile(user.userId)
                            }
                        )
                    }
                    if (searchHasMore) {
                        item {
                            OutlinedButton(
                                onClick = { viewModel.loadMoreSearchUsers() },
                                enabled = !isSearching,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(if (isSearching) "Loading..." else "Load more results")
                            }
                        }
                    }
                }
            }
        } else {
            // Section Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Suggested", "New Users", "Popular", "By Interest").forEach { tab ->
                    val selected = activeFilter == tab
                    Surface(
                        shape = CircleShape,
                        color = if (selected) colors.primary else colors.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { activeFilter = tab }
                            .testTag("discover_tab_${tab.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.onPrimary else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            HairlineDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Recent searches strip
                if (searchHistory.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                                Text("Recent", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                    Text("Clear")
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                searchHistory.take(8).forEach { term ->
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surfaceContainerHigh,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { localInput = term }
                                    ) {
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Cold-start interest CTA if user hasn't picked interests yet
                if (me != null && me.interests.isEmpty()) {
                    item {
                        LiquidGlassContainer(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = FriendsBookColors.Accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Personalize suggestions", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Pick a few interests to see better creators and Reels.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Button(onClick = onOpenInterests, shape = CircleShape) {
                                    Text("Pick")
                                }
                            }
                        }
                    }
                }

                when (activeFilter) {
                    "Suggested" -> {
                        if (suggestedUsers.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.Group,
                                    title = "No suggestions right now",
                                    subtitle = "As more FriendsBook members join or share interests, they'll appear here."
                                )
                            }
                        } else {
                            items(suggestedUsers, key = { it.profile.userId.ifBlank { it.profile.id } }) { item ->
                                DiscoverUserCard(
                                    profile = item.profile,
                                    reason = item.reason,
                                    isFollowing = item.profile.userId in followingIds,
                                    onFollowToggle = { viewModel.toggleFollow(item.profile, item.profile.userId in followingIds) },
                                    onDismiss = { viewModel.markNotInterestedUser(item.profile.userId) },
                                    onOpen = { onOpenUserProfile(item.profile.userId) }
                                )
                            }
                        }
                    }
                    "New Users" -> {
                        if (filteredNew.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.PersonAdd,
                                    title = "No new creators yet",
                                    subtitle = "Check back soon as new members join FriendsBook."
                                )
                            }
                        } else {
                            items(filteredNew, key = { it.userId.ifBlank { it.id } }) { user ->
                                DiscoverUserCard(
                                    profile = user,
                                    reason = "New on FriendsBook",
                                    isFollowing = user.userId in followingIds,
                                    onFollowToggle = { viewModel.toggleFollow(user, user.userId in followingIds) },
                                    onDismiss = { viewModel.markNotInterestedUser(user.userId) },
                                    onOpen = { onOpenUserProfile(user.userId) }
                                )
                            }
                        }
                    }
                    "Popular" -> {
                        if (filteredPopular.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.Group,
                                    title = "No creators ranked yet",
                                    subtitle = "Popular public accounts appear here as activity grows."
                                )
                            }
                        } else {
                            items(filteredPopular, key = { it.userId.ifBlank { it.id } }) { user ->
                                DiscoverUserCard(
                                    profile = user,
                                    reason = "${formatCompactCount(user.followersCount)} followers",
                                    isFollowing = user.userId in followingIds,
                                    onFollowToggle = { viewModel.toggleFollow(user, user.userId in followingIds) },
                                    onDismiss = { viewModel.markNotInterestedUser(user.userId) },
                                    onOpen = { onOpenUserProfile(user.userId) }
                                )
                            }
                        }
                    }
                    else -> {
                        val source: List<SuggestedUserResult> = if (interestMatches.isNotEmpty()) interestMatches else suggestedUsers
                        if (source.isEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    EmptyStateView(
                                        icon = Icons.Outlined.AutoAwesome,
                                        title = "Pick your interests",
                                        subtitle = "Choose topics like ${FriendsBookInterests.catalog.take(4).joinToString(", ")} to match creators."
                                    )
                                    Button(onClick = onOpenInterests, shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                                        Text("Choose interests")
                                    }
                                }
                            }
                        } else {
                            items(source, key = { "int_${it.profile.userId.ifBlank { it.profile.id }}" }) { item ->
                                DiscoverUserCard(
                                    profile = item.profile,
                                    reason = if (item.sharedInterests.isNotEmpty()) {
                                        "Shares ${item.sharedInterests.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }}"
                                    } else item.reason,
                                    isFollowing = item.profile.userId in followingIds,
                                    onFollowToggle = { viewModel.toggleFollow(item.profile, item.profile.userId in followingIds) },
                                    onDismiss = { viewModel.markNotInterestedUser(item.profile.userId) },
                                    onOpen = { onOpenUserProfile(item.profile.userId) }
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
private fun DiscoverUserCard(
    profile: UserProfile,
    reason: String,
    isFollowing: Boolean,
    onFollowToggle: () -> Unit,
    onDismiss: (() -> Unit)?,
    onOpen: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StoryAvatar(
                avatarUrl = profile.avatarUrl,
                username = profile.username,
                size = 48.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.verified) VerifiedBadge(size = 13.dp)
                }
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (reason.isNotBlank()) {
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onFollowToggle,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFollowing) colors.surfaceContainerHigh else colors.primary,
                    contentColor = if (isFollowing) colors.onSurface else colors.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text(if (isFollowing) "Following" else "Follow", style = MaterialTheme.typography.labelMedium)
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Not interested",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
