package com.example.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiUiState
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.ActionBlue
import com.example.viewmodel.FriendsBookViewModel

@Composable
fun ExploreScreen(
    viewModel: FriendsBookViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenPostComments: (Post) -> Unit
) {
    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val profiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val aiSearchIdeas by viewModel.aiSearchIdeasState.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var activeTag by remember { mutableStateOf<String?>(null) }

    val posts = (feedState as? UiState.Success)?.data ?: emptyList()
    val followingIds = remember(myFollows) { myFollows.map { it.followingId }.toSet() }

    val trendingTags = remember(posts) {
        val counts = mutableMapOf<String, Int>()
        posts.flatMap { it.hashtags }.forEach { tag ->
            val clean = tag.lowercase().removePrefix("#")
            if (clean.isNotBlank()) counts[clean] = (counts[clean] ?: 0) + 1
        }
        val fromPosts = counts.entries.sortedByDescending { it.value }.map { it.key }.take(10)
        fromPosts.ifEmpty { listOf("travel", "minimal", "coffee", "goldenhour", "citylights", "analog") }
    }

    val filteredPosts = remember(posts, query, activeTag) {
        posts.filter { post ->
            val tagOk = activeTag == null || post.hashtags.any { it.equals(activeTag, ignoreCase = true) }
            val q = query.trim()
            val queryOk = q.isEmpty() ||
                post.caption.contains(q, ignoreCase = true) ||
                post.authorUsername.contains(q, ignoreCase = true) ||
                post.location.contains(q, ignoreCase = true) ||
                post.hashtags.any { it.contains(q, ignoreCase = true) }
            tagOk && queryOk
        }
    }

    val suggestedCreators = remember(profiles, query, viewModel.uid) {
        profiles.filter { it.userId != viewModel.uid }
            .filter {
                val q = query.trim()
                q.isEmpty() ||
                    it.username.contains(q, ignoreCase = true) ||
                    it.displayName.contains(q, ignoreCase = true)
            }
            .take(12)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // iOS pill search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search users, posts, #hashtags",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(ActionBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    val target = query.ifBlank { activeTag ?: "photography" }
                    viewModel.recordSearchQuery(target)
                    viewModel.suggestExploreTopics(target)
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "AI smart search ideas",
                    tint = ActionBlue
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Trending Hashtags
            item(key = "hashtags_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        TagChip(
                            label = "For you",
                            selected = activeTag == null,
                            onClick = { activeTag = null }
                        )
                    }
                    items(trendingTags) { tag ->
                        TagChip(
                            label = "#$tag",
                            selected = activeTag.equals(tag, ignoreCase = true),
                            onClick = {
                                activeTag = if (activeTag == tag) null else tag
                                viewModel.recordSearchQuery(tag)
                            }
                        )
                    }
                }
            }

            // AI Search Ideas when triggered
            when (val ai = aiSearchIdeas) {
                is AiUiState.Loading -> {
                    item(key = "ai_loading") {
                        Text(
                            text = "Gemini is suggesting discovery topics...",
                            style = MaterialTheme.typography.labelSmall,
                            color = ActionBlue,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                is AiUiState.Success -> {
                    item(key = "ai_ideas") {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "AI Discovery Ideas",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ActionBlue,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(ai.data) { idea ->
                                    TagChip(
                                        label = idea,
                                        selected = false,
                                        onClick = { query = idea }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }

            // Search History chips
            if (searchHistory.isNotEmpty() && query.isEmpty()) {
                item(key = "search_history") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent searches",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { viewModel.clearSearchHistory() }) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = ActionBlue)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchHistory) { recent ->
                            TagChip(
                                label = recent,
                                selected = false,
                                onClick = { query = recent }
                            )
                        }
                    }
                }
            }

            // Suggested creators
            if (suggestedCreators.isNotEmpty()) {
                item(key = "creators") {
                    Text(
                        text = "Suggested for you",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(suggestedCreators, key = { it.userId }) { creator ->
                            SuggestedCreatorCard(
                                profile = creator,
                                isFollowing = followingIds.contains(creator.userId),
                                onFollowToggle = {
                                    viewModel.toggleFollow(creator, followingIds.contains(creator.userId))
                                },
                                onOpen = { onOpenUserProfile(creator.userId) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            // Mixed-size Explore media grid (rows of 3 with 1.5dp hairline gap)
            if (filteredPosts.isEmpty()) {
                item(key = "explore_empty") {
                    EmptyStateView(
                        icon = Icons.Outlined.Search,
                        title = "Nothing matches yet",
                        subtitle = "Try another keyword or clear your hashtag filter to discover posts."
                    )
                }
            } else {
                val rows = filteredPosts.chunked(3)
                items(rows.size, key = { "row_$it" }) { rowIndex ->
                    val rowItems = rows[rowIndex]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 1.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        rowItems.forEach { post ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(if (rowIndex % 3 == 0) 0.85f else 1f)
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
                                            .size(20.dp)
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SuggestedCreatorCard(
    profile: UserProfile,
    isFollowing: Boolean,
    onFollowToggle: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .width(142.dp)
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StoryAvatar(
                avatarUrl = profile.avatarUrl,
                username = profile.username,
                size = 54.dp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = profile.username,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profile.verified) VerifiedBadge(size = 12.dp)
            }
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onFollowToggle,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFollowing) MaterialTheme.colorScheme.background else ActionBlue,
                    contentColor = if (isFollowing) MaterialTheme.colorScheme.onBackground else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                Text(
                    text = if (isFollowing) "Following" else "Follow",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
