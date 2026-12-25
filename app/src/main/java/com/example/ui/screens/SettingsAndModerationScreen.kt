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
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.signOutFromFriendsBook
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.ActionBlue
import com.example.ui.theme.HeartRed
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.FriendsBookViewModel
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun SettingsScreen(
    viewModel: FriendsBookViewModel,
    initialSection: String = "menu",
    onBack: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPosts.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val publicPosts = (publicPostsState as? UiState.Success)?.data ?: emptyList()

    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var showReportDialog by remember { mutableStateOf(false) }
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
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ActionBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Save changes", color = Color.White)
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
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) ActionBlue else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable {
                                        viewModel.updatePrivateSettings(mapOf("commentControl" to opt))
                                    }
                                ) {
                                    Text(
                                        opt.replaceFirstChar { it.uppercase() },
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) ActionBlue else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable {
                                        viewModel.updatePrivateSettings(mapOf("messagePermission" to opt))
                                    }
                                ) {
                                    Text(
                                        opt.replaceFirstChar { it.uppercase() },
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                                Text("Add", color = ActionBlue)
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
                                            color = if (report.status == "resolved") SuccessGreen else HeartRed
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
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    item {
                        SettingsRow(Icons.Outlined.PersonOutline, "Edit profile") { section = "edit_profile" }
                        SettingsRow(Icons.Outlined.Lock, "Privacy, comments & hidden words") { section = "privacy" }
                        SettingsRow(Icons.Outlined.Notifications, "Notification preferences") { section = "privacy" }
                        SettingsRow(Icons.Outlined.Flag, "Report a problem or abuse") { showReportDialog = true }
                        if (viewModel.isVerifiedAdmin) {
                            SettingsRow(Icons.Outlined.AdminPanelSettings, "Admin Dashboard") { section = "admin" }
                        }
                        HairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Appearance", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = themeMode == mode
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) ActionBlue else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.setThemeMode(mode) }
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp)
                                    )
                                }
                            }
                        }
                        HairlineDivider(modifier = Modifier.padding(vertical = 12.dp))
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    signOutFromFriendsBook(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut,
                                        inFlightGuard = signOutInFlight
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = HeartRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Log out",
                                color = HeartRed,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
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
