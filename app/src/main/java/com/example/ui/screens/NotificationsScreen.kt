package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.StoryAvatar
import com.example.ui.components.formatRelativeTime
import com.example.viewmodel.FriendsBookViewModel

@Composable
fun NotificationsScreen(
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit = {},
    onOpenPost: (String) -> Unit = {},
    onOpenConversation: (String) -> Unit = {}
) {
    BackHandler { onBack() }

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val followRequests by viewModel.incomingFollowRequests.collectAsStateWithLifecycle()
    val profiles by viewModel.publicProfiles.collectAsStateWithLifecycle()

    var filter by remember { mutableStateOf("All") } // All | Likes | Comments | Follows | Mentions | Security
    val filterOptions = listOf("All", "Likes", "Comments", "Follows", "Mentions", "Security")

    val filteredNotifications = remember(notifications, filter) {
        when (filter) {
            "Likes" -> notifications.filter { it.type.contains("like", ignoreCase = true) }
            "Comments" -> notifications.filter { it.type.contains("comment", ignoreCase = true) || it.type.contains("reply", ignoreCase = true) }
            "Follows" -> notifications.filter { it.type.contains("follow", ignoreCase = true) }
            "Mentions" -> notifications.filter { it.type.contains("mention", ignoreCase = true) || it.type.contains("tag", ignoreCase = true) }
            "Security" -> notifications.filter { it.type.contains("security", ignoreCase = true) || it.type.contains("login", ignoreCase = true) }
            else -> notifications
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Notifications",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (notifications.any { !it.read }) {
                TextButton(onClick = { viewModel.markAllNotificationsRead(notifications) }) {
                    Text("Mark read", color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterOptions.forEach { opt ->
                val selected = filter == opt
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { filter = opt }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (followRequests.isNotEmpty() && (filter == "All" || filter == "Follows")) {
                item(key = "requests_header") {
                    Text(
                        text = "Follow requests (${followRequests.size})",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                items(followRequests, key = { it.id }) { req ->
                    val requester = profiles.firstOrNull { it.userId == req.followerId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUser(req.followerId) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StoryAvatar(
                            avatarUrl = requester?.avatarUrl.orEmpty(),
                            username = requester?.username ?: req.followerId,
                            size = 42.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = requester?.username ?: "Member",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Requested to follow you",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.removeFollowEdge(req.id) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Reject", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { viewModel.acceptFollowRequest(req.id) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Confirm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
                item { HairlineDivider() }
            }

            if (filteredNotifications.isEmpty()) {
                item(key = "empty_notif") {
                    EmptyStateView(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "You're all caught up",
                        subtitle = if (filter == "All") {
                            "Likes, comments, replies, follows, mentions, and security alerts will appear here."
                        } else {
                            "No $filter notifications yet."
                        }
                    )
                }
            } else {
                items(filteredNotifications, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.markNotificationRead(item.id)
                                when {
                                    item.type.contains("message", ignoreCase = true) && item.targetId.isNotBlank() ->
                                        onOpenConversation(item.targetId)
                                    (item.type.contains("like", ignoreCase = true) ||
                                        item.type.contains("comment", ignoreCase = true) ||
                                        item.type.contains("mention", ignoreCase = true)) && item.targetId.isNotBlank() ->
                                        onOpenPost(item.targetId)
                                    item.actorId.isNotBlank() ->
                                        onOpenUser(item.actorId)
                                }
                            }
                            .background(
                                if (item.read) Color.Transparent
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StoryAvatar(
                            avatarUrl = item.actorAvatarUrl,
                            username = item.actorUsername,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (item.read) FontWeight.Normal else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = formatRelativeTime(item.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!item.read) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }
    }
}
