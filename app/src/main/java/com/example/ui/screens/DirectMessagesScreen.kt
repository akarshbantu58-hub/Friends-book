package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallMissed
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiUiState
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.MediaCodecUtil
import com.example.data.Note
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.MediaImage
import com.example.ui.components.StoryAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.isDarkSurface
import com.example.ui.theme.DmIncomingDark
import com.example.ui.theme.DmIncomingLight
import com.example.ui.theme.DmOutgoingDark
import com.example.ui.theme.DmOutgoingLight
import com.example.ui.theme.FriendsBookColors
import com.example.viewmodel.FriendsBookViewModel
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val QUICK_REACTIONS = listOf("❤️", "😂", "😮", "😢", "🙏", "🔥")

@Composable
fun DirectMessagesScreen(
    viewModel: FriendsBookViewModel,
    initialConversationId: String? = null,
    showBackArrow: Boolean = true,
    onThreadOpenChange: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val profiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val myFollows by viewModel.myFollows.collectAsStateWithLifecycle()
    val currentProfileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val currentProfile = (currentProfileState as? UiState.Success)?.data

    val followedIds = remember(myFollows) {
        myFollows.filter { it.status == "active" }.map { it.followingId }.toSet()
    }

    var selectedConvId by remember(initialConversationId) { mutableStateOf(initialConversationId) }
    var acceptedRequestIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }

    val selectedConversation = conversations.firstOrNull { it.id == selectedConvId }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isTwoPane = maxWidth >= 700.dp

        LaunchedEffect(isTwoPane, selectedConversation?.id) {
            onThreadOpenChange(!isTwoPane && selectedConversation != null)
        }
        DisposableEffect(Unit) {
            onDispose { onThreadOpenChange(false) }
        }

        BackHandler(enabled = selectedConversation != null || showBackArrow) {
            if (!isTwoPane && selectedConversation != null) {
                selectedConvId = null
            } else {
                onBack()
            }
        }

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                InboxPane(
                    currentProfile = currentProfile,
                    conversations = conversations,
                    notes = notes,
                    profiles = profiles,
                    followedIds = followedIds,
                    acceptedRequestIds = acceptedRequestIds,
                    archivedIds = privateSettings.archivedConversationIds.toSet(),
                    mutedIds = privateSettings.mutedConversationIds.toSet(),
                    pinnedIds = privateSettings.pinnedConversationIds.toSet(),
                    showOnlineStatus = privateSettings.showOnlineStatus,
                    selectedConvId = selectedConversation?.id,
                    myUid = viewModel.uid,
                    showBackArrow = showBackArrow,
                    bottomPadding = 24.dp,
                    onBack = onBack,
                    onSelectConversation = { selectedConvId = it },
                    onOpenNoteDialog = { showNoteDialog = true },
                    onOpenNewChatDialog = { showNewChatDialog = true },
                    onOpenNewGroupDialog = { showNewGroupDialog = true },
                    onToggleArchive = { viewModel.toggleConversationFlag(it, "archivedConversationIds") },
                    onToggleMute = { viewModel.toggleConversationFlag(it, "mutedConversationIds") },
                    onTogglePin = { viewModel.toggleConversationFlag(it, "pinnedConversationIds") },
                    onDeleteConversation = { convId ->
                        viewModel.deleteConversation(convId)
                        if (selectedConvId == convId) selectedConvId = null
                    },
                    onStartConversation = { target ->
                        viewModel.startConversation(target) { id ->
                            acceptedRequestIds = acceptedRequestIds + id
                            selectedConvId = id
                        }
                    },
                    modifier = Modifier
                        .weight(0.37f)
                        .fillMaxHeight()
                )

                VerticalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Box(
                    modifier = Modifier
                        .weight(0.63f)
                        .fillMaxHeight()
                ) {
                    val activeConv = selectedConversation ?: conversations.firstOrNull()
                    if (activeConv != null) {
                        val partnerUid = activeConv.memberUids.firstOrNull { it != viewModel.uid }.orEmpty()
                        val isRequest = activeConv.memberUids.size == 2 &&
                            partnerUid !in followedIds &&
                            viewModel.uid in activeConv.unreadBy &&
                            activeConv.id !in acceptedRequestIds
                        ChatThreadView(
                            conversation = activeConv,
                            allConversations = conversations,
                            profiles = profiles,
                            viewModel = viewModel,
                            isPendingRequest = isRequest,
                            showBackButton = false,
                            onAcceptRequest = { acceptedRequestIds = acceptedRequestIds + activeConv.id },
                            onDeleteRequest = {
                                viewModel.deleteConversation(activeConv.id)
                                selectedConvId = null
                            },
                            onBack = { selectedConvId = null },
                            onCloseOverlay = if (showBackArrow) onBack else null
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            EmptyStateView(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = "Select a conversation",
                                subtitle = "Pick a thread from the left or start a new chat to message and call friends in real time.",
                                actionLabel = "Start a Chat",
                                onAction = { showNewChatDialog = true },
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        } else {
            if (selectedConversation != null) {
                val partnerUid = selectedConversation.memberUids.firstOrNull { it != viewModel.uid }.orEmpty()
                val isRequest = selectedConversation.memberUids.size == 2 &&
                    partnerUid !in followedIds &&
                    viewModel.uid in selectedConversation.unreadBy &&
                    selectedConversation.id !in acceptedRequestIds
                ChatThreadView(
                    conversation = selectedConversation,
                    allConversations = conversations,
                    profiles = profiles,
                    viewModel = viewModel,
                    isPendingRequest = isRequest,
                    showBackButton = true,
                    onAcceptRequest = { acceptedRequestIds = acceptedRequestIds + selectedConversation.id },
                    onDeleteRequest = {
                        viewModel.deleteConversation(selectedConversation.id)
                        selectedConvId = null
                    },
                    onBack = { selectedConvId = null }
                )
            } else {
                InboxPane(
                    currentProfile = currentProfile,
                    conversations = conversations,
                    notes = notes,
                    profiles = profiles,
                    followedIds = followedIds,
                    acceptedRequestIds = acceptedRequestIds,
                    archivedIds = privateSettings.archivedConversationIds.toSet(),
                    mutedIds = privateSettings.mutedConversationIds.toSet(),
                    pinnedIds = privateSettings.pinnedConversationIds.toSet(),
                    showOnlineStatus = privateSettings.showOnlineStatus,
                    selectedConvId = null,
                    myUid = viewModel.uid,
                    showBackArrow = showBackArrow,
                    bottomPadding = 104.dp,
                    onBack = onBack,
                    onSelectConversation = { selectedConvId = it },
                    onOpenNoteDialog = { showNoteDialog = true },
                    onOpenNewChatDialog = { showNewChatDialog = true },
                    onOpenNewGroupDialog = { showNewGroupDialog = true },
                    onToggleArchive = { viewModel.toggleConversationFlag(it, "archivedConversationIds") },
                    onToggleMute = { viewModel.toggleConversationFlag(it, "mutedConversationIds") },
                    onTogglePin = { viewModel.toggleConversationFlag(it, "pinnedConversationIds") },
                    onDeleteConversation = { viewModel.deleteConversation(it) },
                    onStartConversation = { target ->
                        viewModel.startConversation(target) { id ->
                            acceptedRequestIds = acceptedRequestIds + id
                            selectedConvId = id
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showNoteDialog) {
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Share a note") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 60) noteText = it },
                    placeholder = { Text("What's on your mind? (max 60 chars)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = noteText.isNotBlank(),
                    onClick = {
                        viewModel.publishNote(noteText)
                        showNoteDialog = false
                    }
                ) {
                    Text("Share", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewChatDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val candidates = remember(profiles, viewModel.uid, searchQuery) {
            profiles.filter { it.userId != viewModel.uid }
                .filter {
                    searchQuery.isBlank() ||
                        it.username.contains(searchQuery.trim(), ignoreCase = true) ||
                        it.displayName.contains(searchQuery.trim(), ignoreCase = true)
                }
        }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("New Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search username or name") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (candidates.isEmpty()) {
                        Text(
                            if (searchQuery.isBlank()) {
                                "No other public creators found yet. Sign in with a second account to test live two-way messaging and calls!"
                            } else {
                                "No matching friends found."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(candidates, key = { it.userId }) { user ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.startConversation(user) { id ->
                                                acceptedRequestIds = acceptedRequestIds + id
                                                selectedConvId = id
                                                showNewChatDialog = false
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StoryAvatar(user.avatarUrl, user.username, 42.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.username, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            user.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Close") }
            }
        )
    }

    if (showNewGroupDialog) {
        var groupTitle by remember { mutableStateOf("") }
        var groupDesc by remember { mutableStateOf("") }
        var selectedUids by remember { mutableStateOf<Set<String>>(emptySet()) }
        val candidates = remember(profiles, viewModel.uid) {
            profiles.filter { it.userId != viewModel.uid }
        }
        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text("New Group Chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { if (it.length <= 50) groupTitle = it },
                        label = { Text("Group name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { if (it.length <= 120) groupDesc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Select members (${selectedUids.size} selected)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier.height(200.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(candidates, key = { it.userId }) { user ->
                            val checked = user.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedUids = if (checked) selectedUids - user.userId else selectedUids + user.userId
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedUids = if (it) selectedUids + user.userId else selectedUids - user.userId
                                    }
                                )
                                StoryAvatar(user.avatarUrl, user.username, 34.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("@${user.username}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = groupTitle.isNotBlank() && selectedUids.isNotEmpty(),
                    onClick = {
                        val members = candidates.filter { it.userId in selectedUids }
                        viewModel.createGroupChat(groupTitle.trim(), groupDesc.trim(), members) { id ->
                            selectedConvId = id
                            showNewGroupDialog = false
                        }
                    }
                ) {
                    Text("Create Group", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGroupDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InboxPane(
    currentProfile: UserProfile?,
    conversations: List<Conversation>,
    notes: List<Note>,
    profiles: List<UserProfile>,
    followedIds: Set<String>,
    acceptedRequestIds: Set<String>,
    archivedIds: Set<String>,
    mutedIds: Set<String>,
    pinnedIds: Set<String>,
    showOnlineStatus: Boolean,
    selectedConvId: String?,
    myUid: String,
    showBackArrow: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onOpenNoteDialog: () -> Unit,
    onOpenNewChatDialog: () -> Unit,
    onOpenNewGroupDialog: () -> Unit,
    onToggleArchive: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onStartConversation: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Primary, 1 = Requests, 2 = Archived
    var searchQuery by remember { mutableStateOf("") }

    val (archivedConvs, activeConvs) = remember(conversations, archivedIds) {
        conversations.partition { it.id in archivedIds }
    }

    val (requestConvs, primaryConvs) = remember(activeConvs, followedIds, acceptedRequestIds, myUid, pinnedIds) {
        val (reqs, prims) = activeConvs.partition { conv ->
            val partnerUid = conv.memberUids.firstOrNull { it != myUid }.orEmpty()
            !conv.groupChat && conv.memberUids.size == 2 &&
                partnerUid !in followedIds &&
                myUid in conv.unreadBy &&
                conv.id !in acceptedRequestIds
        }
        val sortedPrims = prims.sortedWith(
            compareByDescending<Conversation> { it.id in pinnedIds }
                .thenByDescending { it.updatedAt?.seconds ?: 0L }
        )
        reqs to sortedPrims
    }

    val displayedConvs = remember(selectedTab, primaryConvs, requestConvs, archivedConvs, searchQuery, myUid) {
        val base = when (selectedTab) {
            1 -> requestConvs
            2 -> archivedConvs
            else -> primaryConvs
        }
        val q = searchQuery.trim()
        if (q.isBlank()) base
        else base.filter { conv ->
            val partnerName = if (conv.groupChat) conv.title else {
                conv.participantNames.entries.firstOrNull { it.key != myUid }?.value ?: conv.title
            }
            partnerName.contains(q, ignoreCase = true) || conv.lastMessage.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = if (showBackArrow) 6.dp else 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackArrow) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
            Text(
                text = currentProfile?.username ?: "Messages",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenNewGroupDialog, modifier = Modifier.testTag("dm_new_group_button")) {
                Icon(Icons.Outlined.GroupAdd, contentDescription = "New group chat")
            }
            IconButton(onClick = onOpenNewChatDialog, modifier = Modifier.testTag("dm_new_chat_button")) {
                Icon(Icons.Outlined.Edit, contentDescription = "New message")
            }
        }

        // Live Inbox Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search messages...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("dm_inbox_search")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            item(key = "notes_tray") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "my_note") {
                        val myNote = notes.firstOrNull { it.userId == myUid }
                        NoteBubbleItem(
                            username = "Your note",
                            avatarUrl = currentProfile?.avatarUrl ?: "",
                            noteText = myNote?.text ?: "Share a thought...",
                            isPlaceholder = myNote == null,
                            onClick = onOpenNoteDialog
                        )
                    }
                    items(notes.filter { it.userId != myUid }, key = { it.id }) { note ->
                        val noteAvatar = profiles.firstOrNull { it.userId == note.userId }?.avatarUrl ?: note.avatarUrl
                        NoteBubbleItem(
                            username = note.username,
                            avatarUrl = noteAvatar,
                            noteText = note.text,
                            isPlaceholder = false,
                            onClick = {
                                val target = profiles.firstOrNull { it.userId == note.userId }
                                if (target != null) onStartConversation(target)
                            }
                        )
                    }
                }
                HairlineDivider()
            }

            // Primary / Requests segmented strip (Instagram-style)
            item(key = "inbox_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InboxTabPill(
                        label = "Primary",
                        count = primaryConvs.count { myUid in it.unreadBy },
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("dm_tab_primary")
                    )
                    InboxTabPill(
                        label = "Requests",
                        count = requestConvs.size,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("dm_tab_requests")
                    )
                    InboxTabPill(
                        label = "Archived",
                        count = archivedConvs.size,
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("dm_tab_archived")
                    )
                }
            }

            if (displayedConvs.isEmpty()) {
                item(key = "dm_empty") {
                    EmptyStateView(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = when (selectedTab) {
                            1 -> "No message requests"
                            2 -> "No archived chats"
                            else -> "Your inbox is quiet"
                        },
                        subtitle = when (selectedTab) {
                            1 -> "Messages from people you don't follow yet will show up here."
                            2 -> "Archive any chat from its options menu to tuck it away here."
                            else -> "Share a note or start a real-time chat, group, or call with someone on FriendsBook."
                        },
                        actionLabel = if (selectedTab == 0) "Start a Chat" else null,
                        onAction = if (selectedTab == 0) onOpenNewChatDialog else null
                    )
                }
            } else {
                items(displayedConvs, key = { it.id }) { conv ->
                    val unread = myUid in conv.unreadBy
                    val isSelected = selectedConvId == conv.id
                    val isPinned = conv.id in pinnedIds
                    val isMuted = conv.id in mutedIds
                    val isArchived = conv.id in archivedIds
                    val partnerEntry = conv.participantNames.entries.firstOrNull { it.key != myUid }
                    val partnerUid = partnerEntry?.key ?: conv.memberUids.firstOrNull { it != myUid }.orEmpty()
                    val partnerProfile = profiles.firstOrNull { it.userId == partnerUid }
                    val partnerAvatar = if (conv.groupChat) conv.groupAvatarUrl else partnerProfile?.avatarUrl.orEmpty()
                    val displayName = if (conv.groupChat) conv.title.ifBlank { "Group (${conv.memberUids.size})" }
                        else partnerEntry?.value ?: conv.title.ifBlank { "Conversation" }
                    val isPartnerTyping = !conv.groupChat && conv.typingBy[partnerUid] == true
                    val isPartnerOnline = showOnlineStatus && !conv.groupChat && (partnerProfile?.onlineVisible == true)
                    val isMissedCall = conv.lastMessage.startsWith("Missed", ignoreCase = true)
                    var convMenuOpen by remember { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            FriendsBookColors.Accent.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectConversation(conv.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                StoryAvatar(
                                    avatarUrl = partnerAvatar,
                                    username = displayName,
                                    size = 52.dp
                                )
                                if (isPartnerTyping || isPartnerOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E))
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (unread || isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isPinned) {
                                        Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = FriendsBookColors.Accent, modifier = Modifier.size(13.dp))
                                    }
                                    if (isMuted) {
                                        Icon(Icons.Outlined.NotificationsOff, contentDescription = "Muted", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    text = if (isPartnerTyping) {
                                        "typing..."
                                    } else {
                                        "${conv.lastMessage} · ${formatRelativeTime(conv.updatedAt)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontStyle = if (isPartnerTyping) FontStyle.Italic else FontStyle.Normal,
                                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = when {
                                        isPartnerTyping -> FriendsBookColors.Accent
                                        isMissedCall && unread -> MaterialTheme.colorScheme.error
                                        unread -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (unread && selectedTab != 1) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(FriendsBookColors.Accent)
                                )
                            }
                            Box {
                                IconButton(onClick = { convMenuOpen = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "Conversation actions", modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(expanded = convMenuOpen, onDismissRequest = { convMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (isPinned) "Unpin" else "Pin chat") },
                                        leadingIcon = { Icon(Icons.Outlined.PushPin, null) },
                                        onClick = { convMenuOpen = false; onTogglePin(conv.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isMuted) "Unmute" else "Mute") },
                                        leadingIcon = { Icon(Icons.Outlined.NotificationsOff, null) },
                                        onClick = { convMenuOpen = false; onToggleMute(conv.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isArchived) "Unarchive" else "Archive") },
                                        leadingIcon = { Icon(Icons.Outlined.Archive, null) },
                                        onClick = { convMenuOpen = false; onToggleArchive(conv.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                        onClick = { convMenuOpen = false; onDeleteConversation(conv.id) }
                                    )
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
private fun InboxTabPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (count > 0) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f) else FriendsBookColors.Accent
                ) {
                    Text(
                        text = count.coerceAtMost(9).toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else Color(0xFF2B1700),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteBubbleItem(
    username: String,
    avatarUrl: String,
    noteText: String,
    isPlaceholder: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clickable(onClick = onClick)
    ) {
        LiquidGlassContainer(
            shape = RoundedCornerShape(14.dp),
            lightAlpha = 0.88f,
            darkAlpha = 0.88f,
            shadowElevation = 2.dp,
            modifier = Modifier.padding(bottom = 5.dp)
        ) {
            Text(
                text = noteText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
        StoryAvatar(avatarUrl = avatarUrl, username = username, size = 56.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = username,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChatThreadView(
    conversation: Conversation,
    allConversations: List<Conversation>,
    profiles: List<UserProfile>,
    viewModel: FriendsBookViewModel,
    isPendingRequest: Boolean,
    showBackButton: Boolean,
    onAcceptRequest: () -> Unit,
    onDeleteRequest: () -> Unit,
    onBack: () -> Unit,
    onCloseOverlay: (() -> Unit)? = null
) {
    val messages by remember(conversation.id) { viewModel.observeMessages(conversation.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val aiReplies by viewModel.aiRepliesState.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var replyToText by remember { mutableStateOf<String?>(null) }
    var isSendingImage by remember { mutableStateOf(false) }
    var fullscreenImageKey by remember { mutableStateOf<String?>(null) }
    var headerMenuOpen by remember { mutableStateOf(false) }
    var cameraNotice by remember { mutableStateOf<String?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var threadQuery by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editMessageText by remember { mutableStateOf("") }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showGroupInfoDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val partnerEntry = conversation.participantNames.entries.firstOrNull { it.key != viewModel.uid }
    val partnerUid = partnerEntry?.key ?: conversation.memberUids.firstOrNull { it != viewModel.uid }.orEmpty()
    val partnerProfile = profiles.firstOrNull { it.userId == partnerUid }
    val partnerName = if (conversation.groupChat) conversation.title.ifBlank { "Group Chat" }
        else partnerEntry?.value ?: partnerProfile?.username ?: conversation.title.ifBlank { "Chat" }
    val partnerAvatar = if (conversation.groupChat) conversation.groupAvatarUrl else partnerProfile?.avatarUrl.orEmpty()
    val isPartnerTyping = !conversation.groupChat && conversation.typingBy[partnerUid] == true
    val isPartnerOnline = privateSettings.showOnlineStatus && !conversation.groupChat && (partnerProfile?.onlineVisible == true)
    val isDark = isDarkSurface()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        cameraNotice = if (granted) {
            "Microphone ready. Enable Firebase Storage in Console to upload recorded voice notes."
        } else {
            "Microphone permission needed for voice notes."
        }
    }

    val visibleMessages = remember(messages, threadQuery) {
        val q = threadQuery.trim()
        if (q.isBlank()) messages
        else messages.filter { it.text.contains(q, ignoreCase = true) || it.senderUsername.contains(q, ignoreCase = true) }
    }

    val lastOutgoingIndex = remember(messages, viewModel.uid) {
        messages.indexOfLast { it.senderId == viewModel.uid && it.messageType != "call" }
    }

    // Mark conversation & incoming messages read in real time (unless pending request preview)
    LaunchedEffect(conversation.id, messages.size, isPendingRequest) {
        if (!isPendingRequest && (viewModel.uid in conversation.unreadBy || messages.any { it.senderId != viewModel.uid && viewModel.uid !in it.readBy })) {
            viewModel.markConversationRead(conversation.id, messages)
        }
    }

    // Auto-scroll to newest message or typing indicator
    LaunchedEffect(messages.size, isPartnerTyping) {
        val total = messages.size + if (isPartnerTyping) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    // Debounced typing indicator synced to Firestore
    LaunchedEffect(conversation.id, input) {
        if (input.isNotBlank()) {
            viewModel.setTyping(conversation.id, true)
            delay(2_500L)
            viewModel.setTyping(conversation.id, false)
        } else {
            viewModel.setTyping(conversation.id, false)
        }
    }

    DisposableEffect(conversation.id) {
        onDispose { viewModel.setTyping(conversation.id, false) }
    }

    // Zero-permission Photo Picker for real cross-device DM image sharing
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSendingImage = true
            cameraNotice = null
            scope.launch {
                MediaCodecUtil.encodeUriToDataUrl(context, uri, maxDimension = 640, maxRawBytes = 90_000)
                    .onSuccess { dataUrl ->
                        onAcceptRequest()
                        viewModel.sendMessage(
                            conversation = conversation,
                            text = input.trim(),
                            messageType = "image",
                            replyToText = replyToText,
                            mediaKey = dataUrl
                        )
                        input = ""
                        replyToText = null
                    }
                    .onFailure {
                        cameraNotice = "Photo is too large or unreadable. Try another."
                    }
                isSendingImage = false
            }
        }
    }

    // In-chat Camera Snap (runtime CAMERA permission)
    val cameraSnapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            isSendingImage = true
            cameraNotice = null
            scope.launch {
                MediaCodecUtil.encodeBitmapToDataUrl(bitmap, maxDimension = 640, maxRawBytes = 90_000)
                    .onSuccess { dataUrl ->
                        onAcceptRequest()
                        viewModel.sendMessage(
                            conversation = conversation,
                            text = input.trim(),
                            messageType = "image",
                            replyToText = replyToText,
                            mediaKey = dataUrl
                        )
                        input = ""
                        replyToText = null
                    }
                    .onFailure {
                        cameraNotice = "Couldn't attach captured photo."
                    }
                isSendingImage = false
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            cameraSnapLauncher.launch(null)
        } else {
            cameraNotice = "Camera permission needed to snap a photo in chat."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header (Instagram-style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            StoryAvatar(avatarUrl = partnerAvatar, username = partnerName, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = partnerName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isPartnerTyping -> "typing..."
                        conversation.groupChat -> "${conversation.memberUids.size} members"
                        isPartnerOnline -> "Online"
                        else -> "Offline"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPartnerTyping || isPartnerOnline) FriendsBookColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (conversation.groupChat) {
                IconButton(onClick = { showGroupInfoDialog = true }) {
                    Icon(Icons.Outlined.Info, contentDescription = "Group info")
                }
            }
            IconButton(
                enabled = partnerUid.isNotBlank(),
                onClick = {
                    viewModel.startCall(
                        calleeId = partnerUid,
                        calleeUsername = partnerName,
                        conversationId = conversation.id,
                        callType = "audio"
                    )
                },
                modifier = Modifier.testTag("dm_voice_call_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Call,
                    contentDescription = "Start voice call",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                enabled = partnerUid.isNotBlank(),
                onClick = {
                    viewModel.startCall(
                        calleeId = partnerUid,
                        calleeUsername = partnerName,
                        conversationId = conversation.id,
                        callType = "video"
                    )
                },
                modifier = Modifier.testTag("dm_video_call_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Videocam,
                    contentDescription = "Start video call",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Box {
                IconButton(onClick = { headerMenuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Chat options")
                }
                DropdownMenu(
                    expanded = headerMenuOpen,
                    onDismissRequest = { headerMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Search in chat") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        onClick = {
                            headerMenuOpen = false
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) threadQuery = ""
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("AI reply ideas") },
                        leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, tint = FriendsBookColors.Accent) },
                        onClick = {
                            headerMenuOpen = false
                            val last = messages.lastOrNull { it.messageType != "call" }?.text ?: "Hey, how's your week going?"
                            viewModel.suggestReplies(last)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete chat", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            headerMenuOpen = false
                            onDeleteRequest()
                        }
                    )
                }
            }
            if (onCloseOverlay != null) {
                IconButton(onClick = onCloseOverlay) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close messages")
                }
            }
        }

        HairlineDivider()

        if (showSearchBar) {
            OutlinedTextField(
                value = threadQuery,
                onValueChange = { threadQuery = it },
                placeholder = { Text("Search messages in this thread...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    IconButton(onClick = { threadQuery = ""; showSearchBar = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close search", modifier = Modifier.size(18.dp))
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        if (conversation.pinnedMessageText.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = FriendsBookColors.Accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = conversation.pinnedMessageText,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.pinMessage(conversation.id, null) }) {
                        Text("Unpin", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (isPendingRequest) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Accept message request from @$partnerName?",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = onDeleteRequest) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onAcceptRequest)
                        ) {
                            Text(
                                "Accept",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (messages.isEmpty() && !isPartnerTyping) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    StoryAvatar(avatarUrl = partnerAvatar, username = partnerName, size = 76.dp)
                    Text(partnerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Send a message, snap a photo, or start a call with $partnerName.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                items(visibleMessages.size, key = { visibleMessages[it].id }) { index ->
                    val msg = visibleMessages[index]
                    val prev = visibleMessages.getOrNull(index - 1)
                    val next = visibleMessages.getOrNull(index + 1)

                    val showDateDivider = shouldShowDateDivider(prev?.createdAt, msg.createdAt)
                    if (showDateDivider) {
                        DateDividerPill(timestamp = msg.createdAt)
                    }

                    if (msg.messageType == "call" && !msg.unsent) {
                        CallEventBubble(
                            message = msg,
                            onCallBack = {
                                if (partnerUid.isNotBlank()) {
                                    viewModel.startCall(
                                        calleeId = partnerUid,
                                        calleeUsername = partnerName,
                                        conversationId = conversation.id,
                                        callType = if (msg.mediaKey == "video") "video" else "audio"
                                    )
                                }
                            }
                        )
                    } else {
                        val isMine = msg.senderId == viewModel.uid
                        val isSameAsPrev = prev != null &&
                            !showDateDivider &&
                            prev.messageType != "call" &&
                            prev.senderId == msg.senderId
                        val isSameAsNext = next != null &&
                            !shouldShowDateDivider(msg.createdAt, next.createdAt) &&
                            next.messageType != "call" &&
                            next.senderId == msg.senderId

                        val isLastOutgoing = isMine && msg.id == messages.getOrNull(lastOutgoingIndex)?.id
                        val isSeenByPartner = privateSettings.showReadReceipts &&
                            partnerUid.isNotBlank() &&
                            partnerUid in msg.readBy

                        val bubbleShape = instagramBubbleShape(
                            isMine = isMine,
                            connectedTop = isSameAsPrev,
                            connectedBottom = isSameAsNext
                        )

                        Spacer(Modifier.height(if (isSameAsPrev) 2.dp else 10.dp))

                        ChatBubble(
                            message = msg,
                            isMine = isMine,
                            isDark = isDark,
                            bubbleShape = bubbleShape,
                            showPartnerAvatar = !isMine && !isSameAsNext,
                            partnerAvatarUrl = partnerAvatar,
                            partnerName = if (conversation.groupChat) msg.senderUsername.ifBlank { partnerName } else partnerName,
                            showReadReceipt = isLastOutgoing && !msg.unsent,
                            isSeen = isSeenByPartner,
                            onOpenImage = { key -> fullscreenImageKey = key },
                            onReply = { replyToText = if (msg.messageType == "image") "Photo" else msg.text },
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("FriendsBook message", msg.text))
                            },
                            onEdit = {
                                editingMessage = msg
                                editMessageText = msg.text
                            },
                            onPin = { viewModel.pinMessage(conversation.id, msg) },
                            onForward = { forwardingMessage = msg },
                            onReact = { emoji -> viewModel.reactToMessage(conversation.id, msg.id, emoji) },
                            onUnsend = { viewModel.unsendMessage(conversation.id, msg.id) }
                        )
                    }
                }

                if (isPartnerTyping) {
                    item(key = "typing_indicator") {
                        Spacer(Modifier.height(10.dp))
                        TypingIndicatorBubble(
                            partnerAvatarUrl = partnerAvatar,
                            partnerName = partnerName,
                            isDark = isDark
                        )
                    }
                }
            }
        }

        if (cameraNotice != null) {
            Text(
                text = cameraNotice.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        if (aiReplies is AiUiState.Success) {
            val suggestions = (aiReplies as AiUiState.Success<List<String>>).data
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestions) { chip ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { input = chip }
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (replyToText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(FriendsBookColors.Accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Replying to: $replyToText",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { replyToText = null }) {
                    Text("Cancel", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Instagram-exact Liquid Glass Composer (Camera + Input + Gallery + Heart/Send)
        LiquidGlassContainer(
            shape = CircleShape,
            lightAlpha = 0.88f,
            darkAlpha = 0.88f,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    enabled = !isSendingImage,
                    onClick = {
                        if (hasCameraPermission) {
                            cameraSnapLauncher.launch(null)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.testTag("dm_camera_snap_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "Take photo to send",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Message...") },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dm_message_input")
                )

                IconButton(
                    enabled = !isSendingImage,
                    onClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("dm_attach_image_button")
                ) {
                    if (isSendingImage) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Send gallery photo",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (input.isBlank()) {
                    IconButton(
                        enabled = !isSendingImage,
                        onClick = {
                            if (hasAudioPermission) {
                                cameraNotice = "Voice note upload requires enabling Firebase Storage in Console."
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("dm_voice_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice note",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        enabled = !isSendingImage,
                        onClick = {
                            onAcceptRequest()
                            viewModel.sendMessage(conversation, "❤️", replyToText = replyToText)
                            replyToText = null
                        },
                        modifier = Modifier.testTag("dm_quick_heart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = "Send quick heart",
                            tint = Color(0xFFEF4444)
                        )
                    }
                } else {
                    IconButton(
                        enabled = !isSendingImage,
                        onClick = {
                            onAcceptRequest()
                            viewModel.sendMessage(conversation, input, replyToText = replyToText)
                            input = ""
                            replyToText = null
                        },
                        modifier = Modifier.testTag("dm_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    fullscreenImageKey?.let { key ->
        Dialog(
            onDismissRequest = { fullscreenImageKey = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { fullscreenImageKey = null }
            ) {
                MediaImage(
                    mediaKeyOrUrl = key,
                    contentDescription = "Shared chat photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { fullscreenImageKey = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 16.dp)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close image", tint = Color.White)
                }
            }
        }
    }

    editingMessage?.let { target ->
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("Edit message") },
            text = {
                OutlinedTextField(
                    value = editMessageText,
                    onValueChange = { editMessageText = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editMessageText.isNotBlank(),
                    onClick = {
                        viewModel.editMessage(conversation.id, target.id, editMessageText.trim())
                        editingMessage = null
                    }
                ) { Text("Save", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("Cancel") }
            }
        )
    }

    forwardingMessage?.let { source ->
        AlertDialog(
            onDismissRequest = { forwardingMessage = null },
            title = { Text("Forward message") },
            text = {
                val targets = allConversations.filter { it.id != conversation.id }
                if (targets.isEmpty()) {
                    Text("No other chats available to forward to.")
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(targets, key = { it.id }) { targetConv ->
                            val label = if (targetConv.groupChat) targetConv.title.ifBlank { "Group" }
                                else targetConv.participantNames.entries.firstOrNull { it.key != viewModel.uid }?.value ?: "Chat"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.forwardMessage(targetConv, source)
                                        forwardingMessage = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardingMessage = null }) { Text("Close") }
            }
        )
    }

    if (showGroupInfoDialog && conversation.groupChat) {
        var name by remember(conversation.id) { mutableStateOf(conversation.title) }
        var desc by remember(conversation.id) { mutableStateOf(conversation.groupDescription) }
        val nonMembers = remember(profiles, conversation.memberUids) {
            profiles.filter { it.userId !in conversation.memberUids }
        }
        AlertDialog(
            onDismissRequest = { showGroupInfoDialog = false },
            title = { Text("Group Info") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { if (it.length <= 50) name = it },
                            label = { Text("Group name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = desc,
                            onValueChange = { if (it.length <= 120) desc = it },
                            label = { Text("Description") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Members (${conversation.memberUids.size})", style = MaterialTheme.typography.labelLarge)
                    }
                    items(conversation.memberUids, key = { it }) { memberUid ->
                        val label = conversation.participantNames[memberUid] ?: memberUid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (memberUid != viewModel.uid) {
                                TextButton(onClick = { viewModel.removeMemberFromGroup(conversation, memberUid) }) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    if (nonMembers.isNotEmpty()) {
                        item {
                            Text("Add members", style = MaterialTheme.typography.labelLarge)
                        }
                        items(nonMembers.take(6), key = { "add_${it.userId}" }) { user ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("@${user.username}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.addMemberToGroup(conversation, user) }) {
                                    Text("Add")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateGroupDetails(conversation.id, name.trim(), desc.trim())
                        showGroupInfoDialog = false
                    }
                ) { Text("Save", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showGroupInfoDialog = false }) { Text("Close") }
            }
        )
    }
}

private fun instagramBubbleShape(
    isMine: Boolean,
    connectedTop: Boolean,
    connectedBottom: Boolean
): Shape {
    val outer = 22.dp
    val inner = 6.dp
    return if (isMine) {
        RoundedCornerShape(
            topStart = outer,
            topEnd = if (connectedTop) inner else outer,
            bottomEnd = if (connectedBottom) inner else outer,
            bottomStart = outer
        )
    } else {
        RoundedCornerShape(
            topStart = if (connectedTop) inner else outer,
            topEnd = outer,
            bottomEnd = outer,
            bottomStart = if (connectedBottom) inner else outer
        )
    }
}

private fun shouldShowDateDivider(prev: Timestamp?, current: Timestamp?): Boolean {
    if (current == null) return false
    if (prev == null) return true
    val calPrev = Calendar.getInstance().apply { time = prev.toDate() }
    val calCur = Calendar.getInstance().apply { time = current.toDate() }
    return calPrev.get(Calendar.YEAR) != calCur.get(Calendar.YEAR) ||
        calPrev.get(Calendar.DAY_OF_YEAR) != calCur.get(Calendar.DAY_OF_YEAR)
}

@Composable
private fun DateDividerPill(timestamp: Timestamp?) {
    val label = remember(timestamp) {
        val date = timestamp?.toDate() ?: return@remember ""
        val calNow = Calendar.getInstance()
        val calMsg = Calendar.getInstance().apply { time = date }
        when {
            calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) &&
                calNow.get(Calendar.DAY_OF_YEAR) == calMsg.get(Calendar.DAY_OF_YEAR) -> "Today"
            calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) &&
                calNow.get(Calendar.DAY_OF_YEAR) - 1 == calMsg.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
            else -> SimpleDateFormat("MMM d", Locale.US).format(date)
        }
    }
    if (label.isBlank()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CallEventBubble(
    message: ChatMessage,
    onCallBack: () -> Unit
) {
    val isVideo = message.mediaKey == "video"
    val isMissed = message.text.startsWith("Missed", ignoreCase = true) ||
        message.text.startsWith("Declined", ignoreCase = true)
    val iconTint = if (isMissed) MaterialTheme.colorScheme.error else FriendsBookColors.Accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onCallBack)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isMissed -> Icons.Outlined.CallMissed
                            isVideo -> Icons.Outlined.Videocam
                            else -> Icons.Outlined.Call
                        },
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatRelativeTime(message.createdAt)} · Tap to call back",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble(
    partnerAvatarUrl: String,
    partnerName: String,
    isDark: Boolean
) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Start
    ) {
        StoryAvatar(avatarUrl = partnerAvatarUrl, username = partnerName, size = 26.dp)
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isDark) DmIncomingDark else DmIncomingLight
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val dy by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = -4f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 420, delayMillis = idx * 120),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .offset(y = dy.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage,
    isMine: Boolean,
    isDark: Boolean,
    bubbleShape: Shape,
    showPartnerAvatar: Boolean,
    partnerAvatarUrl: String,
    partnerName: String,
    showReadReceipt: Boolean,
    isSeen: Boolean,
    onOpenImage: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onForward: () -> Unit,
    onReact: (String) -> Unit,
    onUnsend: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var burstHeart by remember { mutableStateOf(false) }
    val heartScale by animateFloatAsState(
        targetValue = if (burstHeart) 1.35f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "react_pop"
    )

    LaunchedEffect(burstHeart) {
        if (burstHeart) {
            delay(260L)
            burstHeart = false
        }
    }

    val isPureHeart = !message.unsent && message.messageType == "text" && message.text.trim() == "❤️"
    val bg = when {
        message.unsent -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        isPureHeart -> Color.Transparent
        isMine -> if (isDark) DmOutgoingDark else DmOutgoingLight
        else -> if (isDark) DmIncomingDark else DmIncomingLight
    }
    val fg = when {
        message.unsent -> MaterialTheme.colorScheme.onSurfaceVariant
        isMine -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val hasImage = !message.unsent && message.messageType == "image" && message.mediaKey.isNotBlank()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            if (showPartnerAvatar) {
                StoryAvatar(avatarUrl = partnerAvatarUrl, username = partnerName, size = 26.dp)
            } else {
                Spacer(Modifier.width(26.dp))
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
            Box {
                Surface(
                    shape = bubbleShape,
                    color = bg,
                    modifier = Modifier
                        .widthIn(max = 276.dp)
                        .clip(bubbleShape)
                        .combinedClickable(
                            onClick = {
                                if (hasImage) onOpenImage(message.mediaKey)
                                else if (!message.unsent) menuOpen = true
                            },
                            onDoubleClick = {
                                if (!message.unsent) {
                                    burstHeart = true
                                    onReact("❤️")
                                }
                            },
                            onLongClick = {
                                if (!message.unsent) menuOpen = true
                            }
                        )
                ) {
                    Column {
                        if (message.replyToText.isNotBlank() && !message.unsent) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(18.dp)
                                        .clip(CircleShape)
                                        .background(if (isMine) fg.copy(alpha = 0.7f) else FriendsBookColors.Accent)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (hasImage) {
                            MediaImage(
                                mediaKeyOrUrl = message.mediaKey,
                                contentDescription = "Shared photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f)
                            )
                        }

                        if (message.forwarded && !message.unsent) {
                            Text(
                                text = "Forwarded",
                                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                color = fg.copy(alpha = 0.7f),
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp)
                            )
                        }

                        if (message.messageType == "post_share" || message.messageType == "reel_share" || message.messageType == "profile_share") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                modifier = Modifier.padding(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (message.mediaKey.isNotBlank()) {
                                        MediaImage(
                                            mediaKeyOrUrl = message.mediaKey,
                                            contentDescription = "Shared preview",
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.widthIn(max = 190.dp)) {
                                        Text(
                                            text = when (message.messageType) {
                                                "reel_share" -> "Shared reel"
                                                "profile_share" -> "Shared profile"
                                                else -> "Shared post"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = fg
                                        )
                                        Text(
                                            text = message.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fg.copy(alpha = 0.9f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else if (isPureHeart) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Heart",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier
                                    .size(44.dp)
                                    .padding(4.dp)
                            )
                        } else if (!hasImage || (message.text.isNotBlank() && message.text != "Photo")) {
                            Text(
                                text = if (message.edited && !message.unsent) "${message.text} (edited)" else message.text,
                                color = fg,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = if (message.unsent) FontStyle.Italic else FontStyle.Normal
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                // Floating Instagram-style Reaction Badge
                if (message.reactionEmoji.isNotBlank() && !message.unsent) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(if (isMine) Alignment.BottomStart else Alignment.BottomEnd)
                            .offset(x = if (isMine) (-4).dp else 4.dp, y = 10.dp)
                            .scale(heartScale)
                            .clickable { onReact("") }
                    ) {
                        Text(
                            text = message.reactionEmoji,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    // Quick emoji reaction strip
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_REACTIONS.forEach { emoji ->
                            Text(
                                text = emoji,
                                fontSize = 20.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        menuOpen = false
                                        burstHeart = true
                                        onReact(emoji)
                                    }
                                    .padding(4.dp)
                            )
                        }
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Reply") },
                        onClick = { menuOpen = false; onReply() }
                    )
                    DropdownMenuItem(
                        text = { Text("Pin message") },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, null, modifier = Modifier.size(18.dp)) },
                        onClick = { menuOpen = false; onPin() }
                    )
                    DropdownMenuItem(
                        text = { Text("Forward") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(18.dp)) },
                        onClick = { menuOpen = false; onForward() }
                    )
                    if (!hasImage && message.messageType == "text") {
                        DropdownMenuItem(
                            text = { Text("Copy") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                            onClick = { menuOpen = false; onCopy() }
                        )
                    }
                    if (isMine && message.messageType == "text") {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp)) },
                            onClick = { menuOpen = false; onEdit() }
                        )
                    }
                    if (isMine) {
                        DropdownMenuItem(
                            text = { Text("Unsend", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            },
                            onClick = { menuOpen = false; onUnsend() }
                        )
                    }
                }
            }

            if (message.reactionEmoji.isNotBlank() && !message.unsent) {
                Spacer(Modifier.height(10.dp))
            }

            if (showReadReceipt) {
                Text(
                    text = if (isSeen) "Seen" else "Sent",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSeen) FriendsBookColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, end = 4.dp)
                )
            }
        }
    }
}
