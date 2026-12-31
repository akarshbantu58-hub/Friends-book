package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FriendsBookValidators
import com.example.data.RecommendationEngine
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FriendsBookViewModel
import java.util.Locale

@Composable
fun CreatorDashboardScreen(
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPosts.collectAsStateWithLifecycle()
    val creatorInteractions by viewModel.creatorReelInteractions.collectAsStateWithLifecycle()
    val profileVisits by viewModel.myProfileVisits.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val myPosts = (myPostsState as? UiState.Success)?.data ?: emptyList()

    var rangeDays by remember { mutableStateOf<Int?>(null) } // null = All Time
    var selectedType by remember(profile?.accountType) { mutableStateOf(profile?.accountType ?: "personal") }
    var categoryInput by remember(profile?.category) { mutableStateOf(profile?.category ?: "") }
    var verificationNote by remember { mutableStateOf("") }

    val analytics = remember(myPosts, profile?.followersCount, rangeDays) {
        FriendsBookValidators.computeAnalytics(
            posts = myPosts,
            followersCount = profile?.followersCount ?: 0L,
            rangeDays = rangeDays
        )
    }
    val reelAnalytics = remember(myPosts, creatorInteractions, profileVisits, profile?.followersCount, rangeDays) {
        RecommendationEngine.computeReelAnalyticsSummary(
            posts = myPosts,
            interactions = creatorInteractions,
            profileVisits = profileVisits,
            followersCount = profile?.followersCount ?: 0L,
            rangeDays = rangeDays
        )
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
            Text("Creator Dashboard", style = MaterialTheme.typography.titleMedium)
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LiquidGlassContainer(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Account type", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("personal", "creator", "business").forEach { type ->
                                val selected = selectedType == type
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .clickable { selectedType = type }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            type.replaceFirstChar { it.uppercase() },
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = categoryInput,
                            onValueChange = { if (it.length <= 40) categoryInput = it },
                            label = { Text("Category (e.g. Photographer, Musician)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { viewModel.updateAccountTypeAndCategory(selectedType, categoryInput) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save account settings")
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7 to "7 Days", 30 to "30 Days", null to "All Time").forEach { (days, label) ->
                        val selected = rangeDays == days
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { rangeDays = days }
                        ) {
                            Text(
                                label,
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            item {
                LiquidGlassContainer(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Live insights (${analytics.rangeLabel})", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile("Posts", analytics.totalPosts.toString(), Modifier.weight(1f))
                            MetricTile("Reels", analytics.totalReels.toString(), Modifier.weight(1f))
                            MetricTile("Followers", formatCompactCount(analytics.followersCount), Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile("Likes", formatCompactCount(analytics.totalLikes), Modifier.weight(1f))
                            MetricTile("Comments", formatCompactCount(analytics.totalComments), Modifier.weight(1f))
                            MetricTile("Shares", formatCompactCount(analytics.totalShares), Modifier.weight(1f))
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Engagement rate", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    String.format(Locale.US, "%.1f%%", analytics.engagementRatePercent),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            "Computed strictly from your live Firestore posts, reels, likes, comments, shares, and followers.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                LiquidGlassContainer(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Reels & Discovery Insights", style = MaterialTheme.typography.titleSmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile("Reel Views", formatCompactCount(reelAnalytics.totalViews), Modifier.weight(1f))
                            MetricTile("Unique", reelAnalytics.uniqueViewers.toString(), Modifier.weight(1f))
                            MetricTile("Visits", reelAnalytics.profileVisits.toString(), Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile("Avg Watch", RecommendationEngine.formatDuration(reelAnalytics.avgWatchDurationMs), Modifier.weight(1f))
                            MetricTile("Complete", String.format(Locale.US, "%.0f%%", reelAnalytics.completionRatePercent), Modifier.weight(1f))
                            MetricTile("Saves", formatCompactCount(reelAnalytics.totalSaves), Modifier.weight(1f))
                        }
                        Text(
                            "Backed by live Firestore reelInteractions and profileVisits records.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (analytics.topPosts.isNotEmpty()) {
                item { Text("Top performing content", style = MaterialTheme.typography.titleSmall) }
                items(analytics.topPosts, key = { it.id }) { post ->
                    LiquidGlassContainer(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaImage(
                                mediaKeyOrUrl = post.mediaUrls.firstOrNull().orEmpty(),
                                contentDescription = post.caption,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    post.caption.ifBlank { post.mediaType.uppercase() },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${post.likesCount} likes · ${post.commentsCount} comments · ${post.sharesCount} shares",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (profile?.verified != true) {
                item {
                    LiquidGlassContainer(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Verification badge", style = MaterialTheme.typography.titleSmall)
                            }
                            if (profile?.verificationRequested == true) {
                                Text(
                                    "Your verification request is pending admin review.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarningAmber
                                )
                            } else {
                                OutlinedTextField(
                                    value = verificationNote,
                                    onValueChange = { if (it.length <= 400) verificationNote = it },
                                    label = { Text("Tell admins about your creator profile") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = {
                                        viewModel.submitVerificationRequest(categoryInput.ifBlank { selectedType }, verificationNote)
                                        verificationNote = ""
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Request verification")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val isAdmin by viewModel.isVerifiedAdminState.collectAsStateWithLifecycle()
    val reports by viewModel.adminReports.collectAsStateWithLifecycle()
    val verificationRequests by viewModel.verificationRequests.collectAsStateWithLifecycle()
    val moderationLogs by viewModel.moderationLogs.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val publicPosts = (publicPostsState as? UiState.Success)?.data ?: emptyList()

    var sectionTab by remember { mutableStateOf("reports") }
    var userQuery by remember { mutableStateOf("") }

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
            Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Admin & Moderation", style = MaterialTheme.typography.titleMedium)
        }
        HairlineDivider()

        if (!isAdmin) {
            EmptyStateView(
                icon = Icons.Outlined.Lock,
                title = "Restricted access",
                subtitle = "Admin moderation requires server-verified administrator credentials."
            )
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("Users", publicProfiles.size.toString(), Modifier.weight(1f))
                    MetricTile("Posts", publicPosts.size.toString(), Modifier.weight(1f))
                    MetricTile("Pending", reports.count { it.status == "pending" }.toString(), Modifier.weight(1f))
                    MetricTile("Verify", verificationRequests.count { it.status == "pending" }.toString(), Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "reports" to "Reports",
                        "users" to "Users",
                        "verify" to "Verify",
                        "logs" to "Audit"
                    ).forEach { (key, label) ->
                        val selected = sectionTab == key
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { sectionTab = key }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            when (sectionTab) {
                "reports" -> {
                    if (reports.isEmpty()) {
                        item { Text("No reports in the moderation queue.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(reports, key = { it.id }) { report ->
                            LiquidGlassContainer(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${report.targetType.uppercase()} • ${report.reason}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Text(
                                            report.status.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (report.status == "resolved") SuccessGreen else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    if (report.details.isNotBlank()) Text(report.details, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (report.status != "resolved") {
                                            TextButton(onClick = { viewModel.updateReportStatus(report.id, "reviewed") }) { Text("Reviewed") }
                                            TextButton(onClick = { viewModel.updateReportStatus(report.id, "resolved") }) { Text("Resolve", color = SuccessGreen) }
                                        }
                                        if (report.targetType == "post") {
                                            TextButton(onClick = { viewModel.deletePost(report.targetId) }) {
                                                Text("Remove post", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "users" -> {
                    item {
                        OutlinedTextField(
                            value = userQuery,
                            onValueChange = { userQuery = it },
                            placeholder = { Text("Search users by handle or name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filtered = publicProfiles.filter {
                        userQuery.isBlank() || it.username.contains(userQuery, true) || it.displayName.contains(userQuery, true)
                    }
                    items(filtered, key = { it.userId }) { user ->
                        LiquidGlassContainer(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StoryAvatar(avatarUrl = user.avatarUrl, username = user.username, size = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("@${user.username}", style = MaterialTheme.typography.titleSmall)
                                        if (user.verified) VerifiedBadge(size = 13.dp)
                                    }
                                    Text(
                                        if (user.suspended) "Suspended" else user.accountType.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (user.suspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.setUserSuspended(user.userId, !user.suspended, "Admin moderation action")
                                    }
                                ) {
                                    Text(
                                        if (user.suspended) "Restore" else "Suspend",
                                        color = if (user.suspended) SuccessGreen else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
                "verify" -> {
                    if (verificationRequests.isEmpty()) {
                        item { Text("No verification requests pending.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(verificationRequests, key = { it.id }) { req ->
                            LiquidGlassContainer(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row {
                                        Text("@${req.username} • ${req.category}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Text(req.status.uppercase(), style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (req.note.isNotBlank()) Text(req.note, style = MaterialTheme.typography.bodySmall)
                                    if (req.status == "pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { viewModel.reviewVerificationRequest(req, true) }) {
                                                Text("Approve", color = SuccessGreen)
                                            }
                                            TextButton(onClick = { viewModel.reviewVerificationRequest(req, false) }) {
                                                Text("Reject", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (moderationLogs.isEmpty()) {
                        item { Text("No moderation history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(moderationLogs, key = { it.id }) { log ->
                            LiquidGlassContainer(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(log.action.replace('_', ' ').uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("${log.targetType}: ${log.targetId.take(16)} • ${formatRelativeTime(log.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (log.reason.isNotBlank()) Text(log.reason, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityAndSessionsScreen(
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val loginSessions by viewModel.loginSessions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordFeedback by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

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
            Text("Account Activity & Security", style = MaterialTheme.typography.titleMedium)
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LiquidGlassContainer(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Change password", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = currentPassword,
                            onValueChange = { currentPassword = it },
                            label = { Text("Current password") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("New password (min 6 characters)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm new password") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        passwordFeedback?.let { Text(it, color = SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                        passwordError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        Button(
                            onClick = {
                                passwordError = null
                                passwordFeedback = null
                                viewModel.changePassword(
                                    currentPassword = currentPassword,
                                    newPassword = newPassword,
                                    confirmPassword = confirmPassword,
                                    onSuccess = {
                                        currentPassword = ""
                                        newPassword = ""
                                        confirmPassword = ""
                                        passwordFeedback = "Password updated successfully."
                                    },
                                    onError = { passwordError = it }
                                )
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Update password")
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Login & session history", style = MaterialTheme.typography.titleSmall)
                }
            }

            if (loginSessions.isEmpty()) {
                item {
                    Text(
                        "Sessions appear here each time you sign in on a device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(loginSessions, key = { it.id }) { session ->
                    LiquidGlassContainer(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.deviceName.ifBlank { "Android device" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${session.eventType.replace('_', ' ')} • v${session.appVersion} • ${formatRelativeTime(session.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteLoginSession(session.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove session", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                Text("Recent account activity (${notifications.size})", style = MaterialTheme.typography.titleSmall)
            }
            items(notifications.take(15), key = { "act_${it.id}" }) { item ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(item.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(formatRelativeTime(item.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun LegalAndHelpScreen(
    topic: String, // help | guidelines | terms | privacy_policy
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val (title, sections) = remember(topic) {
        when (topic) {
            "guidelines" -> "Community Guidelines" to listOf(
                "Respect everyone" to "Treat fellow members with kindness. Harassment, hate speech, and bullying are prohibited.",
                "Authentic content" to "Share photos, stories, and reels you have the right to post. Do not impersonate others.",
                "Safety first" to "Never share harmful, illegal, or deceptive links. External story links require HTTPS.",
                "Report concerns" to "Use the in-app Report menu on posts, reels, stories, or profiles so admins can review quickly."
            )
            "terms" -> "Terms of Service" to listOf(
                "Friends Account" to "You are responsible for safeguarding your Friends Account email and password.",
                "Your content" to "You retain ownership of content you upload. You grant FriendsBook permission to display it according to your privacy settings.",
                "Moderation" to "Accounts violating community guidelines may be suspended or removed after review."
            )
            "privacy_policy" -> "Privacy Policy" to listOf(
                "Data collected" to "FriendsBook stores your account profile, posts, stories, reels, follows, messages, and optional privacy preferences securely in Firebase.",
                "Permissions" to "Gallery access uses the zero-permission Android Photo Picker. Camera and microphone permissions are requested only when taking photos, recording voice notes, or joining calls.",
                "Your controls" to "You can export a JSON copy of your account data or permanently delete your Friends Account anytime from Settings."
            )
            else -> "Help & Support" to listOf(
                "Email verification" to "Check your Inbox and Spam/Junk folder, then tap I verified in Settings.",
                "Chat & calls" to "Direct messages sync live via Firestore. Remote peer-to-peer WebRTC call audio/video requires a TURN/STUN server configuration.",
                "Media uploads" to "Photos compress automatically for instant cross-device sharing. Full-resolution video storage requires enabling Firebase Storage in the console."
            )
        }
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
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sections) { (heading, body) ->
                LiquidGlassContainer(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
