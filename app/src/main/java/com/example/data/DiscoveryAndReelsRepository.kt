package com.example.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class UserSearchPage(
    val users: List<UserProfile>,
    val lastSnapshot: DocumentSnapshot?,
    val hasMore: Boolean
)

suspend fun FriendsBookRepository.backfillMySearchMetadata(profile: UserProfile) {
    runCatching {
        val uid = auth.currentUser?.uid ?: return
        val username = profile.username.trim()
        val displayName = profile.displayName.trim()
        if (username.isBlank()) return
        val expectedPrefixes = RecommendationEngine.generateSearchPrefixes(username, displayName)
        if (profile.usernameLower == username.lowercase() &&
            profile.displayNameLower == displayName.lowercase() &&
            profile.searchPrefixes.isNotEmpty()
        ) {
            return
        }
        db.collection("users").document(uid).update(
            mapOf(
                "usernameLower" to username.lowercase(),
                "displayNameLower" to displayName.lowercase(),
                "searchPrefixes" to expectedPrefixes,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

suspend fun FriendsBookRepository.searchUsersByPrefix(
    rawQuery: String,
    pageSize: Long = 20L,
    lastSnapshot: DocumentSnapshot? = null
): Result<UserSearchPage> = runCatching {
    val q = RecommendationEngine.normalizeSearchToken(rawQuery)
    if (q.isEmpty()) {
        return@runCatching UserSearchPage(emptyList(), null, false)
    }
    var query: Query = db.collection("users")
        .whereEqualTo("privateAccount", false)
        .whereArrayContains("searchPrefixes", q)
        .limit(pageSize)
    if (lastSnapshot != null) {
        query = query.startAfter(lastSnapshot)
    }
    val snap = query.get().await()
    val results = snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .filter { !it.suspended && it.discoverable }
        .toMutableList()

    // Exact usernameLower fallback on first page in case an older doc missed searchPrefixes
    if (lastSnapshot == null && results.none { it.username.equals(q, ignoreCase = true) }) {
        runCatching {
            val exactSnap = db.collection("users")
                .whereEqualTo("privateAccount", false)
                .whereEqualTo("usernameLower", q)
                .limit(3)
                .get()
                .await()
            val exactUsers = exactSnap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { !it.suspended && it.discoverable }
            exactUsers.forEach { eu ->
                if (results.none { it.userId == eu.userId }) results.add(0, eu)
            }
        }
    }

    // Secondary exact username field fallback for legacy docs
    if (lastSnapshot == null && results.isEmpty()) {
        runCatching {
            val legacySnap = db.collection("users")
                .whereEqualTo("privateAccount", false)
                .whereEqualTo("username", q)
                .limit(3)
                .get()
                .await()
            val legacyUsers = legacySnap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { !it.suspended && it.discoverable }
            results.addAll(legacyUsers)
        }
    }

    val ranked = results.distinctBy { it.userId.ifBlank { it.id } }
        .sortedWith(
            compareByDescending<UserProfile> { it.username.equals(q, ignoreCase = true) }
                .thenByDescending { it.username.startsWith(q, ignoreCase = true) }
                .thenByDescending { it.displayName.startsWith(q, ignoreCase = true) }
                .thenByDescending { it.followersCount }
        )

    UserSearchPage(
        users = ranked,
        lastSnapshot = snap.documents.lastOrNull(),
        hasMore = snap.documents.size >= pageSize.toInt()
    )
}

suspend fun FriendsBookRepository.fetchDiscoverCreators(
    mode: String, // "new" | "popular" | "interest"
    interests: List<String> = emptyList(),
    limitCount: Long = 20L
): List<UserProfile> = runCatching {
    val base = db.collection("users").whereEqualTo("privateAccount", false)
    val query = when (mode) {
        "new" -> base.orderBy("createdAt", Query.Direction.DESCENDING).limit(limitCount)
        "popular" -> base.orderBy("followersCount", Query.Direction.DESCENDING).limit(limitCount)
        "interest" -> {
            val trimmed = interests.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            if (trimmed.isNotEmpty()) {
                base.whereArrayContainsAny("interests", trimmed).limit(limitCount)
            } else {
                base.orderBy("followersCount", Query.Direction.DESCENDING).limit(limitCount)
            }
        }
        else -> base.limit(limitCount)
    }
    query.get().await()
        .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        .filter { !it.suspended && it.discoverable }
}.getOrDefault(emptyList())

suspend fun FriendsBookRepository.toggleFollowTransactional(
    target: UserProfile,
    actor: UserProfile,
    currentlyFollowing: Boolean
): Result<Boolean> {
    var path = "follows"
    return try {
        val uid = requireUserId()
        val targetId = target.userId.ifBlank { target.id }
        if (targetId.isBlank() || uid == targetId) return Result.success(false)
        val edgeId = RecommendationEngine.followEdgeId(uid, targetId)
        val edgeRef = db.collection("follows").document(edgeId)
        path = edgeRef.path
        val status = if (target.privateAccount) "pending" else "active"

        val finalFollowing = db.runTransaction { tx ->
            val snap = tx.get(edgeRef)
            if (currentlyFollowing || snap.exists()) {
                if (snap.exists()) {
                    tx.delete(edgeRef)
                }
                false
            } else {
                tx.set(
                    edgeRef,
                    mapOf(
                        "followerId" to uid,
                        "followingId" to targetId,
                        "status" to status,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }
        }.await()

        if (finalFollowing) {
            sendNotification(
                recipientId = targetId,
                actor = actor,
                type = if (status == "pending") "follow_request" else "follow",
                text = if (status == "pending") "${actor.username} requested to follow you."
                else "${actor.username} started following you.",
                targetId = uid
            )
        }
        Result.success(finalFollowing)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.createReelPost(
    profile: UserProfile,
    postId: String,
    videoUrl: String,
    thumbnailUrl: String,
    storagePath: String,
    durationMs: Long,
    width: Int,
    height: Int,
    trimStartMs: Long,
    trimEndMs: Long,
    caption: String,
    location: String,
    hashtags: List<String>,
    audioTitle: String,
    audioId: String,
    category: String,
    visibility: String
): Result<String> {
    var path = "posts/$postId"
    return try {
        val uid = requireUserId()
        val cleanId = postId.ifBlank { db.collection("posts").document().id }
        val docRef = db.collection("posts").document(cleanId)
        path = docRef.path
        val cleanTags = hashtags
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(30)
        val mentions = FriendsBookValidators.extractMentions(caption)
        val mediaPreview = thumbnailUrl.ifBlank { BuiltInMedia.KEY_REEL_CITY }
        val aspectRatio = if (height > 0) (width.toDouble() / height.toDouble()).coerceIn(0.45, 2.2) else 0.5625
        val payload = mapOf(
            "userId" to uid,
            "authorUsername" to profile.username.ifBlank { "member" }.take(40),
            "authorDisplayName" to profile.displayName.ifBlank { "FriendsBook User" }.take(60),
            "authorAvatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(profile.avatarUrl),
            "authorVerified" to profile.verified,
            "mediaType" to "reel",
            "mediaUrls" to listOf(mediaPreview.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS)),
            "videoUrl" to videoUrl,
            "thumbnailUrl" to thumbnailUrl.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS),
            "storagePath" to storagePath.take(500),
            "durationMs" to durationMs.coerceAtLeast(0L),
            "width" to width.coerceAtLeast(0),
            "height" to height.coerceAtLeast(0),
            "aspectRatio" to aspectRatio,
            "trimStartMs" to trimStartMs.coerceAtLeast(0L),
            "trimEndMs" to trimEndMs.coerceAtLeast(0L),
            "processingStatus" to "ready",
            "caption" to caption.trim().take(2200),
            "location" to location.trim().take(100),
            "hashtags" to cleanTags,
            "mentionedUsernames" to mentions,
            "audioTitle" to audioTitle.trim().take(120),
            "audioId" to audioId.trim().take(128),
            "category" to category.trim().take(40),
            "filterName" to "Original",
            "visibility" to (visibility.takeIf { it in listOf("public", "followers", "private") } ?: "public"),
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "viewsCount" to 0L,
            "sharesCount" to 0L,
            "savesCount" to 0L,
            "uniqueViewersCount" to 0L,
            "totalWatchTimeMs" to 0L,
            "completionsCount" to 0L,
            "skipsCount" to 0L,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        db.collection("users").document(uid).update(
            mapOf(
                "postsCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(cleanId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, path)
        Result.failure(e)
    }
}

suspend fun FriendsBookRepository.logReelInteraction(
    reel: Post,
    eventType: String,
    watchDurationMs: Long = 0L,
    completionRatio: Double = 0.0
) {
    runCatching {
        val uid = auth.currentUser?.uid ?: return
        if (reel.id.isBlank() || reel.userId.isBlank()) return
        val allowed = setOf(
            "impression", "playback_start", "completion", "watch_duration",
            "like", "comment", "share", "save", "follow_after_view",
            "profile_visit", "not_interested", "report", "skip"
        )
        if (eventType !in allowed) return
        val payload = mapOf(
            "userId" to uid,
            "reelId" to reel.id,
            "creatorId" to reel.userId,
            "eventType" to eventType,
            "watchDurationMs" to watchDurationMs.coerceIn(0L, 600_000L),
            "completionRatio" to completionRatio.coerceIn(0.0, 2.0),
            "category" to reel.category.take(40),
            "hashtags" to reel.hashtags.take(20),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("reelInteractions").document().set(payload).await()
    }
}

fun FriendsBookRepository.observeMyReelInteractions(uid: String): Flow<List<ReelInteraction>> = flow {
    val path = "reelInteractions"
    emitAll(
        db.collection("reelInteractions")
            .whereEqualTo("userId", uid)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReelInteraction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

fun FriendsBookRepository.observeCreatorReelInteractions(uid: String): Flow<List<ReelInteraction>> = flow {
    val path = "reelInteractions"
    emitAll(
        db.collection("reelInteractions")
            .whereEqualTo("creatorId", uid)
            .limit(200)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReelInteraction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.logProfileVisit(targetUserId: String, source: String) {
    runCatching {
        val uid = auth.currentUser?.uid ?: return
        if (targetUserId.isBlank() || targetUserId == uid) return
        db.collection("profileVisits").document().set(
            mapOf(
                "targetUserId" to targetUserId,
                "viewerId" to uid,
                "source" to source.take(30),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

fun FriendsBookRepository.observeMyProfileVisits(uid: String): Flow<List<ProfileVisit>> = flow {
    val path = "profileVisits"
    emitAll(
        db.collection("profileVisits")
            .whereEqualTo("targetUserId", uid)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.toObjects(ProfileVisit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

fun FriendsBookRepository.observeTaggedPosts(uid: String, username: String): Flow<List<Post>> = flow {
    val clean = username.trim().removePrefix("@").lowercase()
    if (clean.isBlank()) {
        emit(emptyList())
        return@flow
    }
    val path = "posts"
    emitAll(
        db.collection("posts")
            .whereEqualTo("visibility", "public")
            .whereArrayContains("mentionedUsernames", clean)
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.archived }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.upsertAudioTrack(actor: UserProfile, title: String): String {
    val clean = title.trim().take(120)
    if (clean.isBlank()) return ""
    val normalized = clean.lowercase().replace(Regex("[^a-z0-9\\s]"), "").trim()
    if (normalized.isBlank()) return ""
    val trackId = "aud_${normalized.replace(Regex("\\s+"), "_").take(64)}"
    return runCatching {
        val uid = requireUserId()
        val ref = db.collection("audioTracks").document(trackId)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "usesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "title" to clean,
                    "normalizedTitle" to normalized,
                    "creatorId" to uid,
                    "creatorUsername" to actor.username.ifBlank { "member" }.take(40),
                    "usesCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
        trackId
    }.getOrDefault("")
}

fun FriendsBookRepository.observeAudioTracks(uid: String): Flow<List<AudioTrack>> = flow {
    val path = "audioTracks"
    emitAll(
        db.collection("audioTracks")
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.toObjects(AudioTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.usesCount }
            }
            .handleStreamError(uid, path, OperationType.LIST)
    )
}

suspend fun FriendsBookRepository.saveUserInterestsAndOnboarding(
    interests: List<String>,
    language: String,
    onboardingCompleted: Boolean = true
): Result<Unit> = runCatching {
    val uid = requireUserId()
    val clean = interests.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(20)
    val lang = language.trim().ifBlank { "en" }.take(16)
    db.collection("users").document(uid).update(
        mapOf(
            "interests" to clean,
            "language" to lang,
            "onboardingCompleted" to onboardingCompleted,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    ).await()
    db.collection("users").document(uid).collection("private").document("settings").set(
        mapOf(
            "userId" to uid,
            "interests" to clean,
            "appLanguage" to lang,
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        SetOptions.merge()
    ).await()
    Unit
}

suspend fun FriendsBookRepository.updateDiscoveryPrivacySettings(
    discoverable: Boolean? = null,
    recommendationOptOut: Boolean? = null,
    isMinorSafeMode: Boolean? = null
): Result<Unit> = runCatching {
    val uid = requireUserId()
    val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
    val settingsUpdates = mutableMapOf<String, Any>(
        "userId" to uid,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    discoverable?.let { userUpdates["discoverable"] = it }
    recommendationOptOut?.let {
        userUpdates["recommendationOptOut"] = it
        settingsUpdates["recommendationOptOut"] = it
    }
    isMinorSafeMode?.let {
        userUpdates["isMinorSafeMode"] = it
        settingsUpdates["isMinorSafeMode"] = it
    }
    if (userUpdates.size > 1) {
        db.collection("users").document(uid).update(userUpdates).await()
    }
    if (settingsUpdates.size > 2) {
        db.collection("users").document(uid).collection("private").document("settings")
            .set(settingsUpdates, SetOptions.merge()).await()
    }
    Unit
}
