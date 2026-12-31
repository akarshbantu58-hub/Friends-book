package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartDisplay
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiUiState
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AdaptiveDiagonalBackground
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookRadius
import com.example.ui.theme.FriendsBookSpacing
import com.example.ui.theme.LocalFriendsBook
import com.example.viewmodel.FriendsBookViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

@Composable
fun ExploreScreen(
    viewModel: FriendsBookViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenPostComments: (Post) -> Unit,
    onOpenDiscoverPeople: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    val hazeState = remember { HazeState() }

    val feedState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val profiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val aiSearchIdeas by viewModel.aiSearchIdeasState.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val prefixSearchResults by viewModel.searchUserResults.collectAsStateWithLifecycle()
    val suggestedUsers by viewModel.suggestedUsers.collectAsStateWithLifecycle()
    val firestoreAudioTracks by viewModel.audioTracks.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var activeTag by remember { mutableStateOf<String?>(null) }
    var activeCategory by remember { mutableStateOf("All") } // All | Photos | Reels | Audio | Creators

    LaunchedEffect(query) {
        delay(240L)
        viewModel.searchUsers(query)
    }

    val rawPosts = (feedState as? UiState.Success)?.data ?: emptyList()
    val posts = remember(rawPosts, privateSettings) {
        rawPosts.filter { post ->
            post.userId !in privateSettings.blockedUserIds &&
                post.userId !in privateSettings.mutedUserIds &&
                post.id !in privateSettings.hiddenPostIds &&
                post.id !in privateSettings.notInterestedPostIds
        }
    }
    val followingIds = remember(myFollows) { myFollows.filter { it.status == "active" }.map { it.followingId }.toSet() }

    val trendingTags = remember(posts) {
        val counts = mutableMapOf<String, Int>()
        posts.flatMap { it.hashtags }.forEach { tag ->
            val clean = tag.lowercase().removePrefix("#")
            if (clean.isNotBlank()) counts[clean] = (counts[clean] ?: 0) + 1
        }
        val fromPosts = counts.entries.sortedByDescending { it.value }.map { it.key }.take(8)
        fromPosts.ifEmpty { listOf("ceramics", "architecture", "coffee", "goldenhour", "botanicals") }
    }

    val audioTracks = remember(posts, firestoreAudioTracks, query) {
        val counts = mutableMapOf<String, Int>()
        firestoreAudioTracks.forEach { t ->
            if (t.title.isNotBlank()) counts[t.title] = maxOf(counts[t.title] ?: 0, t.usesCount.toInt())
        }
        posts.forEach { p ->
            val track = p.audioTitle.ifBlank { if (p.mediaType == "reel") "Original audio • ${p.authorUsername}" else "" }
            if (track.isNotBlank()) counts[track] = (counts[track] ?: 0) + 1
        }
        val q = query.trim()
        counts.entries
            .filter { q.isEmpty() || it.key.contains(q, ignoreCase = true) }
            .sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(12)
    }

    val trendingReels = remember(posts) {
        posts.filter { it.mediaType == "reel" }
            .sortedByDescending { it.likesCount * 2 + it.commentsCount + it.viewsCount }
            .take(8)
    }

    val filteredPosts = remember(posts, query, activeTag, activeCategory) {
        posts.filter { post ->
            val catOk = when (activeCategory) {
                "Photos" -> post.mediaType != "reel"
                "Reels" -> post.mediaType == "reel"
                else -> true
            }
            val tagOk = activeTag == null || post.hashtags.any { it.equals(activeTag, ignoreCase = true) }
            val q = query.trim()
            val queryOk = q.isEmpty() ||
                post.caption.contains(q, ignoreCase = true) ||
                post.authorUsername.contains(q, ignoreCase = true) ||
                post.location.contains(q, ignoreCase = true) ||
                post.audioTitle.contains(q, ignoreCase = true) ||
                post.hashtags.any { it.contains(q, ignoreCase = true) }
            catOk && tagOk && queryOk
        }
    }

    val suggestedStudios = remember(prefixSearchResults, suggestedUsers, profiles, query, viewModel.uid, privateSettings, activeCategory) {
        val q = query.trim()
        if (q.isNotEmpty()) {
            // Use real Firestore prefix search results (no full-collection client filtering)
            prefixSearchResults
                .filter { it.userId != viewModel.uid && it.userId !in privateSettings.blockedUserIds }
                .take(if (activeCategory == "Creators") 20 else 8)
        } else {
            val ranked = suggestedUsers.map { it.profile }
            val source = ranked.ifEmpty {
                profiles.filter {
                    it.userId != viewModel.uid &&
                        it.userId !in privateSettings.blockedUserIds &&
                        !it.suspended
                }
            }
            source.take(if (activeCategory == "Creators") 16 else 6)
        }
    }

    AdaptiveDiagonalBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 768.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = if (isWide) FriendsBookSpacing.GutterXl else FriendsBookSpacing.PageMargin,
                            end = if (isWide) FriendsBookSpacing.GutterXl else FriendsBookSpacing.PageMargin,
                            top = 166.dp,
                            bottom = 112.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterLg)
                ) {
                    // AI Discovery Ideas
                    when (val ai = aiSearchIdeas) {
                        is AiUiState.Loading -> {
                            Text(
                                text = "Generating discovery topics...",
                                style = fb.text.labelSm,
                                color = colors.primary
                            )
                        }
                        is AiUiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)) {
                                Text(
                                    text = "Discovery Ideas",
                                    style = fb.text.labelLg,
                                    color = colors.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
                                ) {
                                    ai.data.forEach { idea ->
                                        ExploreGlassChip(
                                            label = idea,
                                            selected = false,
                                            hazeState = hazeState,
                                            onClick = { query = idea }
                                        )
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }

                    // Search history
                    if (searchHistory.isNotEmpty() && query.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent searches",
                                    style = fb.text.labelLg,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                    Text("Clear", style = fb.text.labelSm, color = colors.primary)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
                            ) {
                                searchHistory.forEach { recent ->
                                    ExploreGlassChip(
                                        label = recent,
                                        selected = false,
                                        hazeState = hazeState,
                                        onClick = { query = recent }
                                    )
                                }
                            }
                        }
                    }

                    // Audio Search Results Tab
                    if (activeCategory == "Audio") {
                        LiquidGlassContainer(
                            modifier = Modifier.fillMaxWidth(),
                            shape = FriendsBookRadius.Lg,
                            hazeState = hazeState,
                            blurRadius = 24.dp,
                            lightAlpha = 0.78f,
                            darkAlpha = 0.72f
                        ) {
                            Column(
                                modifier = Modifier.padding(FriendsBookSpacing.GutterLg),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Audio tracks", style = fb.text.titleMd, color = colors.onSurface)
                                if (audioTracks.isEmpty()) {
                                    Text(
                                        "No audio tracks found yet.",
                                        style = fb.text.bodySm,
                                        color = colors.onSurfaceVariant
                                    )
                                } else {
                                    audioTracks.forEach { (title, count) ->
                                        val isSaved = title in privateSettings.savedAudioTitles
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { query = title }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.primary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.MusicNote,
                                                    contentDescription = null,
                                                    tint = colors.primary
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = title,
                                                    style = fb.text.labelLg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "$count reel${if (count == 1) "" else "s"}",
                                                    style = fb.text.bodySm,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { viewModel.toggleSaveAudio(title) }) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = if (isSaved) "Remove saved audio" else "Save audio",
                                                    tint = if (isSaved) colors.primary else colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Trending Reels Carousel
                    if (trendingReels.isNotEmpty() && (activeCategory == "All" || activeCategory == "Reels") && query.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)) {
                            Text("Trending Reels", style = fb.text.titleMd, color = colors.onSurface)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                            ) {
                                trendingReels.forEach { reel ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 132.dp, height = 200.dp)
                                            .clip(FriendsBookRadius.Lg)
                                            .background(colors.surfaceContainerHigh)
                                            .clickable { onOpenPostComments(reel) }
                                    ) {
                                        MediaImage(
                                            mediaKeyOrUrl = reel.mediaUrls.firstOrNull().orEmpty(),
                                            contentDescription = reel.caption,
                                            filterName = reel.filterName,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .background(FriendsBookColors.LightInverseSurface.copy(alpha = 0.6f))
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "@${reel.authorUsername}",
                                                style = fb.text.labelSm,
                                                color = FriendsBookColors.LightInverseOnSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Featured Creators Card
                    if (suggestedStudios.isNotEmpty() && (activeCategory == "All" || activeCategory == "Creators")) {
                        LiquidGlassContainer(
                            modifier = Modifier.fillMaxWidth(),
                            shape = FriendsBookRadius.Lg,
                            hazeState = hazeState,
                            blurRadius = 24.dp,
                            lightAlpha = 0.75f,
                            darkAlpha = 0.70f,
                            lightBorderAlpha = 0.45f,
                            darkBorderAlpha = 0.35f,
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(FriendsBookSpacing.GutterLg),
                                verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (query.isNotBlank()) "Matching Accounts" else if (activeCategory == "Creators") "Suggested Creators" else "Suggested For You",
                                        style = fb.text.titleMd,
                                        color = colors.onSurface
                                    )
                                    TextButton(onClick = onOpenDiscoverPeople) {
                                        Text(
                                            text = "See all",
                                            style = fb.text.labelSm,
                                            color = colors.primary
                                        )
                                    }
                                }
                                if (isWide) {
                                    suggestedStudios.chunked(3).forEach { rowProfiles ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                                        ) {
                                            rowProfiles.forEach { creator ->
                                                StudioCreatorCard(
                                                    profile = creator,
                                                    isFollowing = followingIds.contains(creator.userId),
                                                    onFollowToggle = {
                                                        viewModel.toggleFollow(creator, followingIds.contains(creator.userId))
                                                    },
                                                    onOpen = { onOpenUserProfile(creator.userId) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(3 - rowProfiles.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)) {
                                        suggestedStudios.take(if (activeCategory == "Creators") 16 else 4).forEach { creator ->
                                            StudioCreatorCard(
                                                profile = creator,
                                                isFollowing = followingIds.contains(creator.userId),
                                                onFollowToggle = {
                                                    viewModel.toggleFollow(creator, followingIds.contains(creator.userId))
                                                },
                                                onOpen = { onOpenUserProfile(creator.userId) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bento Media Grid
                    if (activeCategory != "Audio" && activeCategory != "Creators") {
                        if (filteredPosts.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Outlined.Search,
                                title = "Nothing matches yet",
                                subtitle = "Try another keyword or clear your hashtag filter to discover posts."
                            )
                        } else if (isWide) {
                            BentoExploreGrid(
                                posts = filteredPosts,
                                hazeState = hazeState,
                                onTileClick = onOpenPostComments
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)) {
                                filteredPosts.chunked(2).forEach { rowPosts ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp),
                                        horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                                    ) {
                                        rowPosts.forEach { post ->
                                            ExplorePostTile(
                                                post = post,
                                                hazeState = hazeState,
                                                onClick = { onOpenPostComments(post) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                        if (rowPosts.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Floating Glass Search Bar + Category Pills + Hashtag Chips
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 768.dp)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isWide) FriendsBookSpacing.GutterXl else FriendsBookSpacing.PageMargin,
                        vertical = FriendsBookSpacing.GutterMd
                    ),
                verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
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
                        hazeState = hazeState,
                        blurRadius = 32.dp,
                        lightAlpha = 0.80f,
                        darkAlpha = 0.80f,
                        lightBorderAlpha = 0.50f,
                        darkBorderAlpha = 0.40f,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = FriendsBookSpacing.GutterLg),
                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search creators, #tags, or audio...",
                                        style = fb.text.bodyMd,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = fb.text.bodyMd.copy(color = colors.onSurface),
                                    cursorBrush = SolidColor(FriendsBookColors.Accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("explore_search_input")
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    LiquidGlassContainer(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        hazeState = hazeState,
                        blurRadius = 32.dp,
                        lightAlpha = 0.80f,
                        darkAlpha = 0.80f,
                        shadowElevation = 6.dp
                    ) {
                        IconButton(
                            onClick = onOpenDiscoverPeople,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("explore_discover_people_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonSearch,
                                contentDescription = "Find people",
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    LiquidGlassContainer(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        hazeState = hazeState,
                        blurRadius = 32.dp,
                        lightAlpha = 0.80f,
                        darkAlpha = 0.80f,
                        shadowElevation = 6.dp
                    ) {
                        IconButton(
                            onClick = {
                                val target = query.ifBlank { activeTag ?: "photography" }
                                viewModel.recordSearchQuery(target)
                                viewModel.suggestExploreTopics(target)
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "AI discovery ideas",
                                tint = FriendsBookColors.Accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Category filter pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
                ) {
                    listOf("All", "Photos", "Reels", "Audio", "Creators").forEach { category ->
                        ExploreGlassChip(
                            label = category,
                            selected = activeCategory == category,
                            hazeState = hazeState,
                            onClick = { activeCategory = category }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
                ) {
                    ExploreGlassChip(
                        label = "Trending",
                        selected = activeTag == null,
                        hazeState = hazeState,
                        onClick = { activeTag = null }
                    )
                    trendingTags.forEach { tag ->
                        ExploreGlassChip(
                            label = "#$tag",
                            selected = activeTag.equals(tag, ignoreCase = true),
                            hazeState = hazeState,
                            onClick = {
                                activeTag = if (activeTag == tag) null else tag
                                viewModel.recordSearchQuery(tag)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoExploreGrid(
    posts: List<Post>,
    hazeState: HazeState,
    onTileClick: (Post) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
    ) {
        posts.chunked(6).forEach { block ->
            if (block.size >= 4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(372.dp),
                    horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                ) {
                    ExplorePostTile(
                        post = block[0],
                        hazeState = hazeState,
                        onClick = { onTileClick(block[0]) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    Column(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                        ) {
                            ExplorePostTile(
                                post = block[1],
                                hazeState = hazeState,
                                onClick = { onTileClick(block[1]) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            ExplorePostTile(
                                post = block[2],
                                hazeState = hazeState,
                                onClick = { onTileClick(block[2]) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        ExplorePostTile(
                            post = block[3],
                            hazeState = hazeState,
                            onClick = { onTileClick(block[3]) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )
                    }
                }
                val rest = block.drop(4)
                if (rest.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                    ) {
                        if (rest.size == 2) {
                            ExplorePostTile(
                                post = rest[0],
                                hazeState = hazeState,
                                onClick = { onTileClick(rest[0]) },
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight()
                            )
                            ExplorePostTile(
                                post = rest[1],
                                hazeState = hazeState,
                                onClick = { onTileClick(rest[1]) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        } else {
                            ExplorePostTile(
                                post = rest[0],
                                hazeState = hazeState,
                                onClick = { onTileClick(rest[0]) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                ) {
                    block.forEach { post ->
                        ExplorePostTile(
                            post = post,
                            hazeState = hazeState,
                            onClick = { onTileClick(post) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreGlassChip(
    label: String,
    selected: Boolean,
    hazeState: HazeState,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    if (selected) {
        Surface(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Tab, onClick = onClick),
            shape = CircleShape,
            color = colors.primary,
            shadowElevation = 2.dp
        ) {
            Text(
                text = label,
                style = fb.text.labelLg,
                color = colors.onPrimary,
                modifier = Modifier.padding(
                    horizontal = FriendsBookSpacing.GutterLg,
                    vertical = FriendsBookSpacing.GutterSm
                )
            )
        }
    } else {
        LiquidGlassContainer(
            modifier = Modifier.clickable(role = Role.Tab, onClick = onClick),
            shape = CircleShape,
            hazeState = hazeState,
            blurRadius = 24.dp,
            lightAlpha = 0.75f,
            darkAlpha = 0.75f,
            lightBorderAlpha = 0.45f,
            darkBorderAlpha = 0.35f,
            shadowElevation = 0.dp
        ) {
            Text(
                text = label,
                style = fb.text.labelLg,
                color = colors.onSurface,
                modifier = Modifier.padding(
                    horizontal = FriendsBookSpacing.GutterLg,
                    vertical = FriendsBookSpacing.GutterSm
                )
            )
        }
    }
}

@Composable
private fun StudioCreatorCard(
    profile: UserProfile,
    isFollowing: Boolean,
    onFollowToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    val cardBg = if (fb.isDark) {
        FriendsBookColors.DarkSurfaceContainerHighest.copy(alpha = 0.60f)
    } else {
        FriendsBookColors.LightSurfaceContainerLow.copy(alpha = 0.75f)
    }
    Row(
        modifier = modifier
            .clip(FriendsBookRadius.Md)
            .background(cardBg)
            .border(BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.30f)), FriendsBookRadius.Md)
            .clickable(onClick = onOpen)
            .padding(FriendsBookSpacing.GutterSm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = FriendsBookSpacing.GutterXs),
            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoryAvatar(
                avatarUrl = profile.avatarUrl,
                username = profile.username,
                size = 40.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = profile.username,
                        style = fb.text.labelLg,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.verified) VerifiedBadge(size = 12.dp)
                }
                Text(
                    text = profile.category.ifBlank { profile.displayName },
                    style = fb.text.bodySm,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val pillBg = if (isFollowing) {
            if (fb.isDark) FriendsBookColors.DarkSurfaceContainerHigh else FriendsBookColors.LightSurfaceContainerHighest
        } else {
            colors.primary
        }
        val pillTextColor = if (isFollowing) colors.onSurface else colors.onPrimary
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .clickable(role = Role.Button, onClick = onFollowToggle)
                .padding(
                    horizontal = FriendsBookSpacing.GutterMd,
                    vertical = FriendsBookSpacing.GutterSm
                )
        ) {
            Text(
                text = if (isFollowing) "Following" else "Follow",
                style = fb.text.labelSm,
                color = pillTextColor
            )
        }
    }
}

@Composable
private fun ExplorePostTile(
    post: Post,
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    Box(
        modifier = modifier
            .shadow(6.dp, FriendsBookRadius.Lg, clip = false)
            .clip(FriendsBookRadius.Lg)
            .background(colors.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        MediaImage(
            mediaKeyOrUrl = post.mediaUrls.firstOrNull() ?: "",
            contentDescription = post.caption,
            filterName = post.filterName,
            modifier = Modifier.fillMaxSize()
        )
        if (post.mediaType == "reel") {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(FriendsBookSpacing.GutterMd)
                    .clip(CircleShape)
                    .background(FriendsBookColors.LightInverseSurface.copy(alpha = 0.72f))
                    .padding(
                        horizontal = FriendsBookSpacing.GutterSm,
                        vertical = FriendsBookSpacing.GutterXs
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.SmartDisplay,
                    contentDescription = "Reel",
                    tint = FriendsBookColors.LightInverseOnSurface,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        if (post.location.isNotBlank()) {
            LiquidGlassContainer(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(FriendsBookSpacing.GutterMd),
                shape = CircleShape,
                hazeState = hazeState,
                blurRadius = 24.dp,
                lightBaseColor = FriendsBookColors.LightSurfaceContainerLowest,
                lightAlpha = 0.80f,
                darkBaseColor = FriendsBookColors.LightSurfaceContainerLowest,
                darkAlpha = 0.80f,
                lightBorderAlpha = 0.40f,
                darkBorderAlpha = 0.40f,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = post.location,
                    style = fb.text.labelSm,
                    color = FriendsBookColors.LightOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = FriendsBookSpacing.GutterMd,
                        vertical = FriendsBookSpacing.GutterXs
                    )
                )
            }
        }
    }
}
