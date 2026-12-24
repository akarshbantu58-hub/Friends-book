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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiUiState
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.Note
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineDivider
import com.example.ui.components.StoryAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.ActionBlue
import com.example.ui.theme.DmIncomingDark
import com.example.ui.theme.DmIncomingLight
import com.example.ui.theme.DmOutgoingDark
import com.example.ui.theme.DmOutgoingLight
import com.example.viewmodel.FriendsBookViewModel

@Composable
fun DirectMessagesScreen(
    viewModel: FriendsBookViewModel,
    initialConversationId: String? = null,
    onBack: () -> Unit
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val profiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val currentProfileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val currentProfile = (currentProfileState as? UiState.Success)?.data

    var selectedConvId by remember(initialConversationId) { mutableStateOf(initialConversationId) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }

    val selectedConversation = conversations.firstOrNull { it.id == selectedConvId }

    BackHandler {
        if (selectedConversation != null) selectedConvId = null else onBack()
    }

    if (selectedConversation != null) {
        ChatThreadView(
            conversation = selectedConversation,
            viewModel = viewModel,
            onBack = { selectedConvId = null }
        )
        return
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
                text = currentProfile?.username ?: "Messages",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showNewChatDialog = true }) {
                Icon(Icons.Outlined.Edit, contentDescription = "New message")
            }
        }

        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Horizontal Notes tray
            item(key = "notes_tray") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "my_note") {
                        val myNote = notes.firstOrNull { it.userId == viewModel.uid }
                        NoteBubbleItem(
                            username = "Your note",
                            avatarUrl = currentProfile?.avatarUrl ?: "",
                            noteText = myNote?.text ?: "Share a thought...",
                            isPlaceholder = myNote == null,
                            onClick = { showNoteDialog = true }
                        )
                    }
                    items(notes.filter { it.userId != viewModel.uid }, key = { it.id }) { note ->
                        NoteBubbleItem(
                            username = note.username,
                            avatarUrl = note.avatarUrl,
                            noteText = note.text,
                            isPlaceholder = false,
                            onClick = {
                                val target = profiles.firstOrNull { it.userId == note.userId }
                                if (target != null) {
                                    viewModel.startConversation(target) { id -> selectedConvId = id }
                                }
                            }
                        )
                    }
                }
                HairlineDivider()
            }

            item(key = "messages_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Messages",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "New chat",
                        style = MaterialTheme.typography.labelLarge,
                        color = ActionBlue,
                        modifier = Modifier.clickable { showNewChatDialog = true }
                    )
                }
            }

            if (conversations.isEmpty()) {
                item(key = "dm_empty") {
                    EmptyStateView(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = "Your inbox is quiet",
                        subtitle = "Share a note or start a real-time conversation with someone on FriendsBook.",
                        actionLabel = "Start a Chat",
                        onAction = { showNewChatDialog = true }
                    )
                }
            } else {
                items(conversations, key = { it.id }) { conv ->
                    val unread = viewModel.uid in conv.unreadBy
                    val displayName = conv.participantNames.entries
                        .firstOrNull { it.key != viewModel.uid }?.value
                        ?: conv.title.ifBlank { "Conversation" }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedConvId = conv.id }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StoryAvatar(
                            avatarUrl = "",
                            username = displayName,
                            size = 50.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${conv.lastMessage} • ${formatRelativeTime(conv.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unread) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (unread) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(ActionBlue)
                            )
                        }
                    }
                }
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
                    Text("Share", color = ActionBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewChatDialog) {
        val candidates = profiles.filter { it.userId != viewModel.uid }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("New Message") },
            text = {
                if (candidates.isEmpty()) {
                    Text(
                        "No other public creators found yet. Sign in with a second account to test live two-way messaging!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        candidates.forEach { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.startConversation(user) { id ->
                                            selectedConvId = id
                                            showNewChatDialog = false
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StoryAvatar(user.avatarUrl, user.username, 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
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
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Close") }
            }
        )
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
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = 1.dp,
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            Text(
                text = noteText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onBackground,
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
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit
) {
    val messages by remember(conversation.id) { viewModel.observeMessages(conversation.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val aiReplies by viewModel.aiRepliesState.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var replyToText by remember { mutableStateOf<String?>(null) }

    val partnerName = conversation.participantNames.entries
        .firstOrNull { it.key != viewModel.uid }?.value
        ?: conversation.title.ifBlank { "Chat" }

    val isDark = MaterialTheme.colorScheme.background == Color.Black

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            StoryAvatar(avatarUrl = "", username = partnerName, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = partnerName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val last = messages.lastOrNull()?.text ?: "Hey, how's your week going?"
                    viewModel.suggestReplies(last)
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "AI suggested replies",
                    tint = ActionBlue
                )
            }
        }

        HairlineDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    isMine = msg.senderId == viewModel.uid,
                    isDark = isDark,
                    onReply = { replyToText = msg.text },
                    onReact = { emoji -> viewModel.reactToMessage(conversation.id, msg.id, emoji) },
                    onUnsend = { viewModel.unsendMessage(conversation.id, msg.id) }
                )
            }
        }

        // AI suggested reply chips
        if (aiReplies is AiUiState.Success) {
            val suggestions = (aiReplies as AiUiState.Success<List<String>>).data
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestions) { chip ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { input = chip }
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (replyToText != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Message...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                enabled = input.isNotBlank(),
                onClick = {
                    viewModel.sendMessage(conversation, input, replyToText = replyToText)
                    input = ""
                    replyToText = null
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (input.isNotBlank()) ActionBlue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isMine: Boolean,
    isDark: Boolean,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onUnsend: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val bg = when {
        message.unsent -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        isMine -> if (isDark) DmOutgoingDark else DmOutgoingLight
        else -> if (isDark) DmIncomingDark else DmIncomingLight
    }
    val fg = when {
        message.unsent -> MaterialTheme.colorScheme.onSurfaceVariant
        isMine -> Color.White
        else -> MaterialTheme.colorScheme.onBackground
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Box {
            Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                if (!message.replyToText.isNullOrBlank()) {
                    Text(
                        text = "↩ ${message.replyToText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = bg,
                    modifier = Modifier
                        .widthIn(max = 270.dp)
                        .clickable { if (!message.unsent) menuOpen = true }
                ) {
                    Text(
                        text = message.text,
                        color = fg,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontStyle = if (message.unsent) FontStyle.Italic else FontStyle.Normal
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
                if (message.reactionEmoji.isNotBlank()) {
                    Text(
                        text = message.reactionEmoji,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text("React ❤️") },
                    onClick = { menuOpen = false; onReact("❤️") }
                )
                DropdownMenuItem(
                    text = { Text("React 🔥") },
                    onClick = { menuOpen = false; onReact("🔥") }
                )
                DropdownMenuItem(
                    text = { Text("Reply") },
                    onClick = { menuOpen = false; onReply() }
                )
                if (isMine) {
                    DropdownMenuItem(
                        text = { Text("Unsend", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { menuOpen = false; onUnsend() }
                    )
                }
            }
        }
    }
}
