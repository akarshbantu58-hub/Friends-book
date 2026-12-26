package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.signOutFromFriendsBook
import com.example.ui.components.DeveloperCreditBadge
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FriendsBookViewModel
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun SettingsScreen(
    viewModel: FriendsBookViewModel,
    initialSection: String = "menu",
    onBack: () -> Unit,
    onSignedOut: () -> Unit
) {
    val scope = rememberCoroutineScope()

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPosts.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val publicPosts = (publicPostsState as? UiState.Success)?.data ?: emptyList()
    val accountEmail by viewModel.accountEmail.collectAsStateWithLifecycle()
    val isEmailVerified by viewModel.isEmailVerified.collectAsStateWithLifecycle()
    val isVerifiedAdmin by viewModel.isVerifiedAdminState.collectAsStateWithLifecycle()
    val verificationNotice by viewModel.verificationNotice.collectAsStateWithLifecycle()
    val verificationError by viewModel.verificationError.collectAsStateWithLifecycle()
    val isVerificationBusy by viewModel.isVerificationBusy.collectAsStateWithLifecycle()

    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var deleteInProgress by remember { mutableStateOf(false) }
    val signOutInFlight = remember { AtomicBoolean(false) }

    BackHandler {
        if (section != "menu" && initialSection == "menu") section = "menu" else onBack()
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
            IconButton(
                onClick = {
                    if (section != "menu" && initialSection == "menu") section = "menu" else onBack()
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = when (section) {
                    "edit_profile" -> "Edit profile"
                    "privacy" -> "Privacy & safety"
                    "admin" -> "Admin dashboard"
                    else -> "Settings & activity"
                },
                style = MaterialTheme.typography.titleLarge
            )
        }
        HairlineDivider()

        when (section) {
            "edit_profile" -> {
                var username by remember(profile) { mutableStateOf(profile?.username ?: "") }
                var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
                var bio by remember(profile) { mutableStateOf(profile?.bio ?: "") }
                var website by remember(profile) { mutableStateOf(profile?.website ?: "") }
                var isPrivate by remember(profile) { mutableStateOf(profile?.privateAccount ?: false) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio (max 160 chars)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = website,
                        onValueChange = { website = it },
                        label = { Text("Website") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Private account", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.updateProfile(username, displayName, bio, website, isPrivate) {
                                if (initialSection == "edit_profile") onBack() else section = "menu"
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Save changes")
                    }
                }
            }

            "privacy" -> {
                var hiddenWordInput by remember { mutableStateOf("") }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text("Comment controls", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("everyone", "following", "off").forEach { opt ->
                                val selected = privateSettings.commentControl == opt
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            viewModel.updatePrivateSettings(mapOf("commentControl" to opt))
                                        }
                                ) {
                                    Text(
                                        opt.replaceFirstChar { it.uppercase() },
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Message permissions", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("everyone", "following", "off").forEach { opt ->
                                val selected = privateSettings.messagePermission == opt
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            viewModel.updatePrivateSettings(mapOf("messagePermission" to opt))
                                        }
                                ) {
                                    Text(
                                        opt.replaceFirstChar { it.uppercase() },
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Notification preferences", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        ToggleRow("Likes", privateSettings.pushLikes) {
                            viewModel.updatePrivateSettings(mapOf("pushLikes" to it))
                        }
                        ToggleRow("Comments & replies", privateSettings.pushComments) {
                            viewModel.updatePrivateSettings(mapOf("pushComments" to it))
                        }
                        ToggleRow("Follows & requests", privateSettings.pushFollows) {
                            viewModel.updatePrivateSettings(mapOf("pushFollows" to it))
                        }
                        ToggleRow("Direct messages", privateSettings.pushMessages) {
                            viewModel.updatePrivateSettings(mapOf("pushMessages" to it))
                        }
                    }

                    item {
                        Text("Hidden words", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = hiddenWordInput,
                                onValueChange = { hiddenWordInput = it },
                                placeholder = { Text("Add word to filter") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                enabled = hiddenWordInput.isNotBlank(),
                                onClick = {
                                    val next = (privateSettings.hiddenWords + hiddenWordInput.trim().lowercase()).distinct()
                                    viewModel.updatePrivateSettings(mapOf("hiddenWords" to next))
                                    hiddenWordInput = ""
                                }
                            ) {
                                Text("Add", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (privateSettings.hiddenWords.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Filtered: ${privateSettings.hiddenWords.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            "admin" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminStatCard("Users", publicProfiles.size.toString(), Modifier.weight(1f))
                            AdminStatCard("Posts", publicPosts.size.toString(), Modifier.weight(1f))
                            AdminStatCard("Reports", adminReports.count { it.status == "pending" }.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Text("Moderation Reports", style = MaterialTheme.typography.titleMedium)
                    }
                    if (adminReports.isEmpty()) {
                        item {
                            Text(
                                "No reports queued right now.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(adminReports, key = { it.id }) { report ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${report.targetType.uppercase()} • ${report.reason}",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = report.status.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (report.status == "resolved") SuccessGreen else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    if (report.details.isNotBlank()) {
                                        Text(report.details, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (report.status != "resolved") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { viewModel.updateReportStatus(report.id, "reviewed") }) {
                                                Text("Mark reviewed")
                                            }
                                            TextButton(onClick = { viewModel.updateReportStatus(report.id, "resolved") }) {
                                                Text("Resolve", color = SuccessGreen)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            alpha = 0.88f,
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isEmailVerified) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread,
                                        contentDescription = if (isEmailVerified) "Verified email" else "Unverified email",
                                        tint = if (isEmailVerified) SuccessGreen else WarningAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Friends Account",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isEmailVerified) "Verified" else "Unverified",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isEmailVerified) SuccessGreen else WarningAmber
                                    )
                                }
                                Text(
                                    text = buildString {
                                        if (accountEmail.isNotBlank()) append(accountEmail)
                                        profile?.username?.takeIf { it.isNotBlank() }?.let { handle ->
                                            if (isNotEmpty()) append(" • ")
                                            append("@$handle")
                                        }
                                    }.ifBlank { "Signed in" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val activeBannerText = when {
                                    !verificationError.isNullOrBlank() -> verificationError
                                    !verificationNotice.isNullOrBlank() -> verificationNotice
                                    !isEmailVerified -> "Check your Inbox and Spam/Junk folder for the verification link, then tap I verified."
                                    else -> null
                                }
                                if (!activeBannerText.isNullOrBlank()) {
                                    val isError = !verificationError.isNullOrBlank()
                                    val containerColor = when {
                                        isError -> MaterialTheme.colorScheme.errorContainer
                                        isEmailVerified -> SuccessGreen.copy(alpha = 0.14f)
                                        else -> WarningAmber.copy(alpha = 0.14f)
                                    }
                                    val textColor = when {
                                        isError -> MaterialTheme.colorScheme.onErrorContainer
                                        isEmailVerified -> SuccessGreen
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = containerColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_verification_message")
                                    ) {
                                        Text(
                                            text = activeBannerText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                                if (!isEmailVerified) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = !isVerificationBusy,
                                            onClick = { viewModel.resendVerificationEmail() },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("settings_resend_verification_button")
                                        ) {
                                            if (isVerificationBusy) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text("Resend email", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            enabled = !isVerificationBusy,
                                            onClick = { viewModel.refreshVerificationStatus() },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("settings_refresh_verification_button")
                                        ) {
                                            Text("I verified", maxLines = 1)
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = { viewModel.sendPasswordResetForCurrentUser() },
                                    modifier = Modifier.testTag("settings_password_reset_button")
                                ) {
                                    Text("Send password reset email", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            alpha = 0.88f,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                SettingsRow(Icons.Outlined.PersonOutline, "Edit profile") { section = "edit_profile" }
                                SettingsRow(Icons.Outlined.Lock, "Privacy, comments & hidden words") { section = "privacy" }
                                SettingsRow(Icons.Outlined.Notifications, "Notification preferences") { section = "privacy" }
                                SettingsRow(Icons.Outlined.Flag, "Report a problem or abuse") { showReportDialog = true }
                                if (isVerifiedAdmin) {
                                    SettingsRow(Icons.Outlined.AdminPanelSettings, "Admin Dashboard") { section = "admin" }
                                }
                            }
                        }
                    }

                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            alpha = 0.88f,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Dark Liquid Glass Mode", style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            "Accent Theme · Champagne Amber",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FriendsBookColors.BrandAmber
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val selected = themeMode == mode
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.setThemeMode(mode) }
                                        ) {
                                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = mode.label,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            alpha = 0.88f,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            signOutFromFriendsBook(
                                                scope = scope,
                                                onSignOutComplete = onSignedOut,
                                                inFlightGuard = signOutInFlight
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("settings_logout_button"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "Log out",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            deletePassword = ""
                                            deleteError = null
                                            showDeleteDialog = true
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("settings_delete_account_button"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "Delete Friends Account",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }

                    item {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DeveloperCreditBadge()
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetLabel = "FriendsBook issue",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                viewModel.submitReport("user", viewModel.uid, reason, details)
                showReportDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!deleteInProgress) showDeleteDialog = false },
            title = { Text("Delete Friends Account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently removes your Friends Account, reserved username, and private settings. Enter your password to confirm.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = {
                            deletePassword = it
                            deleteError = null
                        },
                        label = { Text("Current password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !deleteInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_password_field")
                    )
                    if (!deleteError.isNullOrBlank()) {
                        Text(
                            text = deleteError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !deleteInProgress,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        deleteError = null
                        deleteInProgress = true
                        viewModel.deleteAccount(
                            password = deletePassword,
                            onDeleted = {
                                deleteInProgress = false
                                showDeleteDialog = false
                                onSignedOut()
                            },
                            onError = { msg ->
                                deleteInProgress = false
                                deleteError = msg
                            }
                        )
                    },
                    modifier = Modifier.testTag("delete_account_confirm_button")
                ) {
                    if (deleteInProgress) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Delete")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleteInProgress,
                    onClick = { showDeleteDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
