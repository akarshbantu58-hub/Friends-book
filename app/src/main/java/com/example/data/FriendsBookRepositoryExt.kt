package com.example.data

import android.os.Build
import com.example.BuildConfig
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

// --- FRIENDSBOOK 2.0 REPOSITORY EXTENSIONS ---

suspend fun FriendsBookRepository.recordLoginSession(eventType: String = "sign_in") {
    runCatching {
        val uid = auth.currentUser?.uid ?: return
        val device = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android device" }.take(100)
        db.collection("users").document(uid).collection("sessions").document().set(
            mapOf(
                "userId" to uid,
                "deviceName" to device,
                "appVersion" to BuildConfig.VERSION_NAME.take(40),
                "eventType" to eventType.take(32),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

fun FriendsBookRepository.observeLoginSessions(uid: String): Flow<List<LoginSession>> = flow {
    val path = "users/$uid/sessions"
    emitAll(
        db.collection("users").document(uid).collection("sessions")
            .snapshots()
            .map { snap ->
                snap.toObjects(LoginSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .take(25)
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.deleteLoginSession(sessionId: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    db.collection("users").document(uid).collection("sessions").document(sessionId).delete().await()
    Unit
}

suspend fun FriendsBookRepository.updateAccountTypeAndCategory(
    accountType: String,
    category: String
): Result<Unit> {
    var path = "users/unauthenticated"
    return try {
        val uid = requireUserId()
        path = "users/$uid"
        val validType = accountType.takeIf { it in listOf("personal", "creator", "business") } ?: "personal"
        db.collection("users").document(uid).update(
            mapOf(
                "accountType" to validType,
                "category" to category.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.updateOnlinePresence(visible: Boolean) {
    runCatching {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).update(
            mapOf(
                "onlineVisible" to visible,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

suspend fun FriendsBookRepository.toggleCloseFriend(targetUid: String, add: Boolean): Result<Unit> {
    var path = "users/unauthenticated"
    return try {
        val uid = requireUserId()
        path = "users/$uid"
        val op = if (add) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
        db.collection("users").document(uid).update(
            mapOf("closeFriendsIds" to op, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
    }
}

// --- POSTS 2.0 (Edit, Pin, Shares, Comment Like) ---

suspend fun FriendsBookRepository.editPost(
    postId: String,
    caption: String,
    location: String,
    hashtags: List<String>,
    collaboratorUsername: String = ""
): Result<Unit> {
    val path = "posts/$postId"
    return try {
        requireUserId()
        val cleanTags = hashtags.map { it.trim().removePrefix("#").lowercase() }.filter { it.isNotBlank() }.distinct().take(30)
        val mentions = FriendsBookValidators.extractMentions(caption)
        db.collection("posts").document(postId).update(
            mapOf(
                "caption" to caption.trim().take(2200),
                "location" to location.trim().take(100),
                "hashtags" to cleanTags,
                "mentionedUsernames" to mentions,
                "collaboratorUsername" to collaboratorUsername.trim().removePrefix("@").lowercase().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.togglePinPost(postId: String, pinned: Boolean): Result<Unit> {
    val path = "posts/$postId"
    return try {
        requireUserId()
        db.collection("posts").document(postId).update(
            mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.incrementShareCount(postId: String) {
    runCatching {
        requireUserId()
        db.collection("posts").document(postId).update(
            mapOf("sharesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }
}

suspend fun FriendsBookRepository.toggleCommentLike(
    postId: String,
    comment: Comment,
    currentlyLiked: Boolean
): Result<Unit> {
    val path = "posts/$postId/comments/${comment.id}"
    return try {
        val uid = requireUserId()
        val ref = db.collection("posts").document(postId).collection("comments").document(comment.id)
        if (currentlyLiked) {
            ref.update(
                mapOf(
                    "likedBy" to FieldValue.arrayRemove(uid),
                    "likesCount" to (comment.likesCount - 1).coerceAtLeast(0L)
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "likedBy" to FieldValue.arrayUnion(uid),
                    "likesCount" to FieldValue.increment(1)
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
    }
}

// --- SAVED COLLECTIONS ---

fun FriendsBookRepository.observeSavedCollections(uid: String): Flow<List<SavedCollection>> = flow {
    val path = "users/$uid/collections"
    emitAll(
        db.collection("users").document(uid).collection("collections")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.createSavedCollection(name: String): Result<String> {
    var path = "users/unauthenticated/collections"
    return try {
        val uid = requireUserId()
        val clean = name.trim().take(50)
        require(clean.isNotEmpty()) { "Enter a collection name." }
        val ref = db.collection("users").document(uid).collection("collections").document()
        path = ref.path
        ref.set(
            mapOf(
                "userId" to uid,
                "name" to clean,
                "postIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.renameSavedCollection(collectionId: String, name: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    val clean = name.trim().take(50)
    require(clean.isNotEmpty()) { "Enter a collection name." }
    db.collection("users").document(uid).collection("collections").document(collectionId)
        .update(mapOf("name" to clean, "updatedAt" to FieldValue.serverTimestamp())).await()
    Unit
}

suspend fun FriendsBookRepository.deleteSavedCollection(collectionId: String): Result<Unit> = runCatching {
    val uid = requireUserId()
    db.collection("users").document(uid).collection("collections").document(collectionId).delete().await()
    Unit
}

suspend fun FriendsBookRepository.togglePostInCollection(
    collectionId: String,
    postId: String,
    add: Boolean
): Result<Unit> = runCatching {
    val uid = requireUserId()
    val op = if (add) FieldValue.arrayUnion(postId) else FieldValue.arrayRemove(postId)
    db.collection("users").document(uid).collection("collections").document(collectionId)
        .update(mapOf("postIds" to op, "updatedAt" to FieldValue.serverTimestamp())).await()
    Unit
}

// --- STORIES 2.0 (Stickers, Polls, Archive, Views) ---

fun FriendsBookRepository.observeMyStories(uid: String): Flow<List<Story>> = flow {
    val path = "stories"
    emitAll(
        db.collection("stories")
            .whereEqualTo("userId", uid)
            .limit(60)
            .snapshots()
            .map { snap ->
                snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.createStoryRich(
    actor: UserProfile,
    mediaType: String,
    mediaKey: String,
    caption: String,
    stickerText: String,
    backgroundHex: String,
    highlightTitle: String,
    visibility: String,
    pollQuestion: String = "",
    pollOptionA: String = "",
    pollOptionB: String = "",
    questionPrompt: String = "",
    mentionUsername: String = "",
    linkUrl: String = ""
): Result<Unit> {
    var path = "stories"
    return try {
        val uid = requireUserId()
        val safeLink = linkUrl.trim().takeIf { FriendsBookValidators.isSafeHttpsUrl(it) }.orEmpty()
        val ref = db.collection("stories").document()
        path = ref.path
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "authorUsername" to actor.username.ifBlank { "member" }.take(40),
            "authorAvatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(actor.avatarUrl),
            "mediaType" to (mediaType.takeIf { it in listOf("photo", "text", "video") } ?: "photo"),
            "mediaKey" to mediaKey.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS),
            "caption" to caption.trim().take(220),
            "stickerText" to stickerText.trim().take(80),
            "backgroundHex" to backgroundHex.take(16),
            "highlightTitle" to highlightTitle.trim().take(40),
            "archived" to false,
            "pollQuestion" to pollQuestion.trim().take(120),
            "pollOptionA" to pollOptionA.trim().take(40),
            "pollOptionB" to pollOptionB.trim().take(40),
            "pollVotesA" to emptyList<String>(),
            "pollVotesB" to emptyList<String>(),
            "questionPrompt" to questionPrompt.trim().take(120),
            "mentionUsername" to mentionUsername.trim().removePrefix("@").lowercase().take(40),
            "linkUrl" to safeLink,
            "viewerIds" to emptyList<String>(),
            "visibility" to (visibility.takeIf { it in listOf("public", "close_friends") } ?: "public"),
            "viewCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
        )
        ref.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.recordStoryView(story: Story) {
    runCatching {
        val uid = auth.currentUser?.uid ?: return
        if (story.userId == uid || uid in story.viewerIds) return
        db.collection("stories").document(story.id).update(
            mapOf(
                "viewerIds" to FieldValue.arrayUnion(uid),
                "viewCount" to FieldValue.increment(1)
            )
        ).await()
    }
}

suspend fun FriendsBookRepository.voteStoryPoll(storyId: String, voteA: Boolean): Result<Unit> = runCatching {
    val uid = requireUserId()
    val ref = db.collection("stories").document(storyId)
    if (voteA) {
        ref.update(
            mapOf(
                "pollVotesA" to FieldValue.arrayUnion(uid),
                "pollVotesB" to FieldValue.arrayRemove(uid)
            )
        ).await()
    } else {
        ref.update(
            mapOf(
                "pollVotesB" to FieldValue.arrayUnion(uid),
                "pollVotesA" to FieldValue.arrayRemove(uid)
            )
        ).await()
    }
    Unit
}

suspend fun FriendsBookRepository.archiveStory(storyId: String, archived: Boolean): Result<Unit> = runCatching {
    requireUserId()
    db.collection("stories").document(storyId).update("archived", archived).await()
    Unit
}

suspend fun FriendsBookRepository.deleteStory(storyId: String): Result<Unit> = runCatching {
    requireUserId()
    db.collection("stories").document(storyId).delete().await()
    Unit
}

// --- FOLLOWS 2.0 ---

fun FriendsBookRepository.observeMyFollowers(uid: String): Flow<List<Follow>> = flow {
    val path = "follows"
    emitAll(
        db.collection("follows")
            .whereEqualTo("followingId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Follow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "active" }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.deleteFollowEdge(followId: String): Result<Unit> = runCatching {
    requireUserId()
    db.collection("follows").document(followId).delete().await()
    Unit
}

// --- MESSENGER 2.0 (Groups, Edit, Forward, Pin) ---

suspend fun FriendsBookRepository.createGroupConversation(
    actor: UserProfile,
    title: String,
    description: String,
    members: List<UserProfile>
): Result<String> {
    var path = "conversations"
    return try {
        val uid = requireUserId()
        val memberUids = (listOf(uid) + members.map { it.userId }).distinct().take(50)
        require(memberUids.size >= 2) { "Select at least one member for the group." }
        val names = buildMap {
            put(uid, actor.username.ifBlank { "member" })
            members.forEach { put(it.userId, it.username.ifBlank { "member" }) }
        }
        val ref = db.collection("conversations").document()
        path = ref.path
        ref.set(
            mapOf(
                "memberUids" to memberUids,
                "participantNames" to names,
                "adminUids" to listOf(uid),
                "title" to title.trim().ifBlank { "Group Chat" }.take(80),
                "groupDescription" to description.trim().take(200),
                "groupChat" to true,
                "lastMessage" to "${actor.username} created the group",
                "unreadBy" to memberUids.filter { it != uid },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.updateGroupDetails(
    conversationId: String,
    title: String,
    description: String
): Result<Unit> = runCatching {
    requireUserId()
    db.collection("conversations").document(conversationId).update(
        mapOf(
            "title" to title.trim().ifBlank { "Group Chat" }.take(80),
            "groupDescription" to description.trim().take(200),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    ).await()
    Unit
}

suspend fun FriendsBookRepository.addMemberToGroup(conversation: Conversation, member: UserProfile): Result<Unit> = runCatching {
    requireUserId()
    val updatedNames = conversation.participantNames.toMutableMap().apply {
        put(member.userId, member.username.ifBlank { "member" })
    }
    db.collection("conversations").document(conversation.id).update(
        mapOf(
            "memberUids" to FieldValue.arrayUnion(member.userId),
            "participantNames" to updatedNames,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    ).await()
    Unit
}

suspend fun FriendsBookRepository.removeMemberFromGroup(conversation: Conversation, memberUid: String): Result<Unit> = runCatching {
    requireUserId()
    db.collection("conversations").document(conversation.id).update(
        mapOf(
            "memberUids" to FieldValue.arrayRemove(memberUid),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    ).await()
    Unit
}

suspend fun FriendsBookRepository.editMessageText(
    conversationId: String,
    messageId: String,
    newText: String
): Result<Unit> = runCatching {
    requireUserId()
    val clean = newText.trim().take(1000)
    require(clean.isNotEmpty()) { "Message cannot be empty." }
    db.collection("conversations").document(conversationId)
        .collection("messages").document(messageId)
        .update(mapOf("text" to clean, "edited" to true))
        .await()
    Unit
}

suspend fun FriendsBookRepository.pinMessage(
    conversationId: String,
    message: ChatMessage?
): Result<Unit> = runCatching {
    requireUserId()
    db.collection("conversations").document(conversationId).update(
        mapOf(
            "pinnedMessageId" to (message?.id ?: ""),
            "pinnedMessageText" to (message?.text?.take(240) ?: ""),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    ).await()
    if (message != null) {
        runCatching {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update("pinned", true).await()
        }
    }
    Unit
}

suspend fun FriendsBookRepository.forwardMessageToConversation(
    targetConversation: Conversation,
    actor: UserProfile,
    source: ChatMessage
): Result<Unit> = sendMessage(
    conversation = targetConversation,
    actor = actor,
    text = if (source.text.startsWith("Forwarded:")) source.text else "Forwarded: ${source.text}",
    messageType = if (source.messageType in listOf("text", "image", "post_share", "reel_share", "profile_share")) source.messageType else "text",
    mediaKey = source.mediaKey.ifBlank { null }
)

suspend fun FriendsBookRepository.sendSharedContentMessage(
    conversation: Conversation,
    actor: UserProfile,
    messageType: String, // post_share | reel_share | profile_share
    targetId: String,
    label: String,
    mediaKey: String = ""
): Result<Unit> {
    var path = "conversations/${conversation.id}/messages"
    return try {
        val uid = requireUserId()
        val ref = db.collection("conversations").document(conversation.id).collection("messages").document()
        path = ref.path
        val payload = mutableMapOf<String, Any?>(
            "conversationId" to conversation.id,
            "senderId" to uid,
            "senderUsername" to actor.username.ifBlank { "member" }.take(40),
            "memberUids" to conversation.memberUids,
            "text" to label.trim().take(400),
            "messageType" to messageType,
            "sharedTargetId" to targetId.take(128),
            "mediaKey" to mediaKey.takeIf { it.isNotBlank() }?.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS),
            "readBy" to listOf(uid),
            "unsent" to false,
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        ref.set(payload).await()
        val others = conversation.memberUids.filter { it != uid }
        db.collection("conversations").document(conversation.id).update(
            mapOf(
                "lastMessage" to label.take(120),
                "unreadBy" to others,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, path)
        Result.failure(e)
    }
}

// --- VERIFICATION & ADMIN MODERATION ---

suspend fun FriendsBookRepository.submitVerificationRequest(
    actor: UserProfile,
    category: String,
    note: String
): Result<Unit> = runCatching {
    val uid = requireUserId()
    val ref = db.collection("verificationRequests").document(uid)
    ref.set(
        mapOf(
            "userId" to uid,
            "username" to actor.username.ifBlank { "member" }.take(40),
            "category" to category.trim().take(40),
            "note" to note.trim().take(400),
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp()
        )
    ).await()
    db.collection("users").document(uid).update(
        mapOf("verificationRequested" to true, "updatedAt" to FieldValue.serverTimestamp())
    ).await()
    Unit
}

fun FriendsBookRepository.observeVerificationRequests(uid: String): Flow<List<VerificationRequest>> = flow {
    val path = "verificationRequests"
    emitAll(
        db.collection("verificationRequests")
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.reviewVerificationRequest(
    request: VerificationRequest,
    approve: Boolean
): Result<Unit> = runCatching {
    val adminUid = requireUserId()
    val nextStatus = if (approve) "approved" else "rejected"
    db.collection("verificationRequests").document(request.id).update("status", nextStatus).await()
    if (approve) {
        db.collection("users").document(request.userId).update(
            mapOf("verified" to true, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }
    logModerationAction(adminUid, "verification_$nextStatus", "user", request.userId, request.category)
    Unit
}

suspend fun FriendsBookRepository.setUserSuspended(targetUid: String, suspended: Boolean, reason: String): Result<Unit> = runCatching {
    val adminUid = requireUserId()
    db.collection("users").document(targetUid).update(
        mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
    ).await()
    logModerationAction(adminUid, if (suspended) "suspend_user" else "restore_user", "user", targetUid, reason)
    Unit
}

fun FriendsBookRepository.observeModerationLogs(uid: String): Flow<List<ModerationLog>> = flow {
    val path = "moderationLogs"
    emitAll(
        db.collection("moderationLogs")
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .take(50)
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.logModerationAction(
    adminId: String,
    action: String,
    targetType: String,
    targetId: String,
    reason: String
) {
    runCatching {
        db.collection("moderationLogs").document().set(
            mapOf(
                "adminId" to adminId,
                "action" to action.take(60),
                "targetType" to targetType.take(30),
                "targetId" to targetId.take(128),
                "reason" to reason.take(240),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

// --- PERSONAL DATA EXPORT ---

fun buildUserDataExportJson(
    profile: UserProfile?,
    settings: UserPrivateSettings,
    myPosts: List<Post>,
    savedPosts: List<SavedPost>,
    collections: List<SavedCollection>,
    follows: List<Follow>,
    notifications: List<NotificationItem>
): String {
    val root = JSONObject()
    root.put("exportedAt", System.currentTimeMillis())
    root.put("platform", "FriendsBook")
    if (profile != null) {
        root.put(
            "profile",
            JSONObject()
                .put("userId", profile.userId)
                .put("username", profile.username)
                .put("displayName", profile.displayName)
                .put("bio", profile.bio)
                .put("website", profile.website)
                .put("accountType", profile.accountType)
                .put("category", profile.category)
                .put("privateAccount", profile.privateAccount)
                .put("verified", profile.verified)
        )
    }
    root.put(
        "privacy",
        JSONObject()
            .put("commentControl", settings.commentControl)
            .put("messagePermission", settings.messagePermission)
            .put("mentionPermission", settings.mentionPermission)
            .put("tagPermission", settings.tagPermission)
            .put("showReadReceipts", settings.showReadReceipts)
            .put("showOnlineStatus", settings.showOnlineStatus)
            .put("searchable", settings.searchable)
            .put("blockedCount", settings.blockedUserIds.size)
            .put("mutedCount", settings.mutedUserIds.size)
            .put("restrictedCount", settings.restrictedUserIds.size)
    )
    root.put("posts", JSONArray().apply {
        myPosts.forEach { p ->
            put(
                JSONObject()
                    .put("id", p.id)
                    .put("type", p.mediaType)
                    .put("caption", p.caption)
                    .put("likes", p.likesCount)
                    .put("comments", p.commentsCount)
                    .put("shares", p.sharesCount)
            )
        }
    })
    root.put("savedPostsCount", savedPosts.size)
    root.put("collections", JSONArray().apply {
        collections.forEach { c -> put(JSONObject().put("name", c.name).put("items", c.postIds.size)) }
    })
    root.put("followingCount", follows.count { it.status == "active" })
    root.put("notificationsCount", notifications.size)
    return root.toString(2)
}
