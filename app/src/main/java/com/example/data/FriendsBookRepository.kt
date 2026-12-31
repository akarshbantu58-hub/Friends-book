package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FriendsBookRepository(internal val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        getFirestore(context) ?: FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        @Volatile
        private var cacheConfigured = false

        fun getFirestore(context: Context): FirebaseFirestore? = try {
            val instance = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            if (!cacheConfigured) {
                synchronized(this) {
                    if (!cacheConfigured) {
                        runCatching {
                            instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                                .build()
                        }
                        cacheConfigured = true
                    }
                }
            }
            instance
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }

    internal val auth = Firebase.auth

    internal fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to your Friends Account to continue.")

    internal fun <T> Flow<T>.handleStreamError(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- USER PROFILES & SETTINGS ---

    suspend fun isUsernameAvailable(username: String, excludeUid: String? = null): Boolean {
        val clean = normalizeFriendsUsername(username)
        if (validateFriendsUsername(clean) != null) return false
        val reservationSnap = db.collection("usernames").document(clean).get().await()
        if (reservationSnap.exists()) {
            val ownerId = reservationSnap.getString("userId")
            return excludeUid != null && ownerId == excludeUid
        }
        val legacySnap = db.collection("users")
            .whereEqualTo("privateAccount", false)
            .whereEqualTo("username", clean)
            .limit(1)
            .get()
            .await()
        if (!legacySnap.isEmpty) {
            val existingUid = legacySnap.documents.first().id
            return excludeUid != null && existingUid == excludeUid
        }
        return true
    }

    suspend fun reserveUsername(uid: String, username: String): Result<String> {
        val clean = normalizeFriendsUsername(username)
        validateFriendsUsername(clean)?.let { return Result.failure(IllegalArgumentException(it)) }
        return try {
            val ref = db.collection("usernames").document(clean)
            val snap = ref.get().await()
            if (snap.exists() && snap.getString("userId") != uid) {
                return Result.failure(IllegalStateException("That username is already taken. Choose another."))
            }
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "username" to clean,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(clean)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "usernames/$clean")
            Result.failure(IllegalStateException("That username is already taken or unavailable."))
        }
    }

    suspend fun releaseUsername(uid: String, username: String) {
        val clean = normalizeFriendsUsername(username)
        if (validateFriendsUsername(clean) != null) return
        runCatching {
            val ref = db.collection("usernames").document(clean)
            val snap = ref.get().await()
            if (snap.exists() && snap.getString("userId") == uid) {
                ref.delete().await()
            }
        }
    }

    suspend fun ensureUserProfile(preferredUsername: String? = null): Result<UserProfile> {
        var path = "users/unauthenticated"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    // Ensure legacy or freshly created profile owns its /usernames reservation.
                    runCatching { reserveUsername(uid, existing.username) }
                    return Result.success(existing)
                }
            }
            val candidateRaw = preferredUsername?.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "member"
            val normalizedCandidate = normalizeFriendsUsername(candidateRaw)
                .replace(Regex("[^a-z0-9._]"), "")
                .take(30)
                .let { if (it.length >= 3) it else "${it.ifBlank { "member" }}_${uid.takeLast(4).lowercase()}" }
                .take(30)

            val finalUsername = if (reserveUsername(uid, normalizedCandidate).isSuccess) {
                normalizedCandidate
            } else {
                val fallback = "${normalizedCandidate.take(24)}_${uid.takeLast(5).lowercase()}".take(30)
                reserveUsername(uid, fallback).getOrDefault(fallback)
            }
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: finalUsername).take(50)

            val profileMap = mapOf(
                "userId" to uid,
                "username" to finalUsername,
                "displayName" to displayName,
                "usernameLower" to finalUsername.lowercase(),
                "displayNameLower" to displayName.lowercase(),
                "searchPrefixes" to RecommendationEngine.generateSearchPrefixes(finalUsername, displayName),
                "interests" to emptyList<String>(),
                "language" to "en",
                "discoverable" to true,
                "recommendationOptOut" to false,
                "isMinorSafeMode" to false,
                "onboardingCompleted" to false,
                "bio" to "Sharing moments on FriendsBook",
                "website" to "",
                "avatarUrl" to (user.photoUrl?.toString() ?: ""),
                "privateAccount" to false,
                "verified" to false,
                "postsCount" to 0L,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "role" to "user",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(profileMap).await()

            val settingsMap = mapOf(
                "userId" to uid,
                "email" to (user.email ?: ""),
                "commentControl" to "everyone",
                "messagePermission" to "everyone",
                "hiddenWords" to emptyList<String>(),
                "blockedUserIds" to emptyList<String>(),
                "mutedUserIds" to emptyList<String>(),
                "restrictedUserIds" to emptyList<String>(),
                "pushLikes" to true,
                "pushComments" to true,
                "pushFollows" to true,
                "pushMessages" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.collection("private").document("settings").set(settingsMap).await()

            val created = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(id = uid, userId = uid, username = finalUsername, displayName = displayName)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observePublicProfiles(uid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("privateAccount", false)
                .limit(40)
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observePrivateSettings(uid: String): Flow<UserPrivateSettings> = flow {
        val path = "users/$uid/private/settings"
        emitAll(
            db.collection("users").document(uid).collection("private").document("settings")
                .snapshots()
                .map { snap ->
                    snap.toObject(UserPrivateSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserPrivateSettings(userId = uid)
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    suspend fun updateProfile(
        username: String,
        displayName: String,
        bio: String,
        website: String,
        privateAccount: Boolean,
        avatarUrl: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanUser = normalizeFriendsUsername(username)
            validateFriendsUsername(cleanUser)?.let { throw IllegalArgumentException(it) }
            require(displayName.trim().length in 1..50) { "Display name must be 1–50 characters." }
            path = "users/$uid"

            val userRef = db.collection("users").document(uid)
            val currentSnap = userRef.get().await()
            val previousUsername = currentSnap.getString("username")?.let(::normalizeFriendsUsername)

            if (previousUsername != cleanUser) {
                if (!isUsernameAvailable(cleanUser, excludeUid = uid)) {
                    throw IllegalStateException("That username is already taken. Choose another.")
                }
                reserveUsername(uid, cleanUser).getOrThrow()
            }

            val updates = mutableMapOf<String, Any>(
                "username" to cleanUser,
                "displayName" to displayName.trim(),
                "usernameLower" to cleanUser.lowercase(),
                "displayNameLower" to displayName.trim().lowercase(),
                "searchPrefixes" to RecommendationEngine.generateSearchPrefixes(cleanUser, displayName.trim()),
                "bio" to bio.trim().take(160),
                "website" to website.trim().take(120),
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarUrl != null) {
                updates["avatarUrl"] = avatarUrl.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS)
            }
            userRef.update(updates).await()

            if (!previousUsername.isNullOrBlank() && previousUsername != cleanUser) {
                releaseUsername(uid, previousUsername)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(uid: String, username: String?) {
        val userRef = db.collection("users").document(uid)
        val resolvedUsername = username?.takeIf { it.isNotBlank() }
            ?: runCatching { userRef.get().await().getString("username") }.getOrNull()
        if (!resolvedUsername.isNullOrBlank()) {
            releaseUsername(uid, resolvedUsername)
        }
        runCatching { userRef.collection("private").document("settings").delete().await() }
        runCatching { userRef.delete().await() }
    }

    suspend fun updatePrivateSettings(updates: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated/private/settings"
        return try {
            val uid = requireUserId()
            path = "users/$uid/private/settings"
            val payload = updates.toMutableMap().apply {
                put("userId", uid)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val docRef = db.collection("users").document(uid).collection("private").document("settings")
            docRef.set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- POSTS & REELS ---

    fun observePublicPosts(uid: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.archived }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeUserPosts(uid: String, targetUid: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("userId", targetUid)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeSavedPosts(uid: String): Flow<List<SavedPost>> = flow {
        val path = "users/$uid/saved"
        emitAll(
            db.collection("users").document(uid).collection("saved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun createPost(
        profile: UserProfile,
        mediaType: String,
        mediaUrls: List<String>,
        caption: String,
        location: String,
        hashtags: List<String>,
        audioTitle: String,
        filterName: String,
        visibility: String
    ): Result<String> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            require(mediaUrls.isNotEmpty()) { "Please select at least one photo or video." }
            val docRef = db.collection("posts").document()
            path = docRef.path
            val cleanTags = hashtags
                .map { it.trim().removePrefix("#").lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(30)
            val payload = mapOf(
                "userId" to uid,
                "authorUsername" to profile.username.ifBlank { "member" }.take(40),
                "authorDisplayName" to profile.displayName.ifBlank { "FriendsBook User" }.take(60),
                "authorAvatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(profile.avatarUrl),
                "authorVerified" to profile.verified,
                "mediaType" to (mediaType.takeIf { it in listOf("photo", "carousel", "reel") } ?: "photo"),
                "mediaUrls" to mediaUrls.take(10).map { it.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS) },
                "caption" to caption.trim().take(2200),
                "location" to location.trim().take(100),
                "hashtags" to cleanTags,
                "audioTitle" to audioTitle.trim().take(120),
                "filterName" to filterName.trim().ifBlank { "Original" }.take(40),
                "visibility" to (visibility.takeIf { it in listOf("public", "followers", "private") } ?: "public"),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "viewsCount" to 0L,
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
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var path = "posts/$postId"
        return try {
            val uid = requireUserId()
            db.collection("posts").document(postId).delete().await()
            try {
                db.collection("users").document(uid).update(
                    mapOf(
                        "postsCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Admin deleting another user's post skips owner decrement safely.
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, actor: UserProfile, currentlyLiked: Boolean): Result<Boolean> {
        var path = "posts/${post.id}/likes"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
            val postRef = db.collection("posts").document(post.id)
            path = likeRef.path
            if (currentlyLiked) {
                likeRef.delete().await()
                val nextCount = (post.likesCount - 1).coerceAtLeast(0L)
                postRef.update(
                    mapOf("likesCount" to nextCount, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                Result.success(false)
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                postRef.update(
                    mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                if (post.userId != uid) {
                    sendNotification(
                        recipientId = post.userId,
                        actor = actor,
                        type = "like",
                        text = "${actor.username} liked your ${post.mediaType}.",
                        targetId = post.id
                    )
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun isPostLikedByUser(postId: String, uid: String): Boolean {
        return try {
            db.collection("posts").document(postId).collection("likes").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun toggleSavePost(post: Post, currentlySaved: Boolean): Result<Boolean> {
        var path = "users/unauthenticated/saved/${post.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("saved").document(post.id)
            path = ref.path
            if (currentlySaved) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "caption" to post.caption.take(2200),
                        "mediaType" to post.mediaType,
                        "mediaKey" to (post.mediaUrls.firstOrNull() ?: "").take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeComments(uid: String, postId: String, visibility: String = "public"): Flow<List<Comment>> = flow {
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", visibility)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun addComment(post: Post, actor: UserProfile, text: String, replyToCommentId: String? = null): Result<Unit> {
        var path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 500) { "Comment must be 1–500 characters." }
            val ref = db.collection("posts").document(post.id).collection("comments").document()
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "postId" to post.id,
                "postVisibility" to post.visibility,
                "userId" to uid,
                "authorUsername" to actor.username.ifBlank { "member" }.take(40),
                "authorAvatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(actor.avatarUrl),
                "text" to trimmed,
                "replyToCommentId" to replyToCommentId?.takeIf { it.isNotBlank() },
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            db.collection("posts").document(post.id).update(
                mapOf("commentsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (post.userId != uid) {
                sendNotification(
                    recipientId = post.userId,
                    actor = actor,
                    type = if (replyToCommentId.isNullOrBlank()) "comment" else "reply",
                    text = "${actor.username} commented: \"${trimmed.take(80)}\"",
                    targetId = post.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- STORIES ---

    fun observeStories(uid: String): Flow<List<Story>> = flow {
        val path = "stories"
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun createStory(
        actor: UserProfile,
        mediaType: String,
        mediaKey: String,
        caption: String,
        stickerText: String,
        backgroundHex: String,
        highlightTitle: String,
        visibility: String
    ): Result<Unit> {
        var path = "stories"
        return try {
            val uid = requireUserId()
            val ref = db.collection("stories").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "authorUsername" to actor.username.ifBlank { "member" }.take(40),
                "authorAvatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(actor.avatarUrl),
                "mediaType" to (mediaType.takeIf { it in listOf("photo", "text", "video") } ?: "photo"),
                "mediaKey" to mediaKey.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS),
                "caption" to caption.trim().take(220),
                "stickerText" to stickerText.trim().take(80),
                "backgroundHex" to backgroundHex.take(16),
                "highlightTitle" to highlightTitle.trim().take(40),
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

    suspend fun reactToStory(story: Story, actor: UserProfile, reaction: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (story.userId != uid) {
                sendNotification(
                    recipientId = story.userId,
                    actor = actor,
                    type = "story_reaction",
                    text = "${actor.username} reacted $reaction to your story.",
                    targetId = story.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- FOLLOWS ---

    fun observeMyFollows(uid: String): Flow<List<Follow>> = flow {
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Follow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeIncomingFollowRequests(uid: String): Flow<List<Follow>> = flow {
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followingId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Follow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "pending" }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun toggleFollow(target: UserProfile, actor: UserProfile, currentlyFollowing: Boolean): Result<Boolean> {
        var path = "follows"
        return try {
            val uid = requireUserId()
            if (uid == target.userId) return Result.success(false)
            val edgeId = "${uid}_${target.userId}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val ref = db.collection("follows").document(edgeId)
            path = ref.path
            if (currentlyFollowing) {
                ref.delete().await()
                Result.success(false)
            } else {
                val status = if (target.privateAccount) "pending" else "active"
                ref.set(
                    mapOf(
                        "followerId" to uid,
                        "followingId" to target.userId,
                        "status" to status,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                sendNotification(
                    recipientId = target.userId,
                    actor = actor,
                    type = if (status == "pending") "follow_request" else "follow",
                    text = if (status == "pending") "${actor.username} requested to follow you."
                    else "${actor.username} started following you.",
                    targetId = uid
                )
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFollowRequest(followId: String): Result<Unit> {
        val path = "follows/$followId"
        return try {
            requireUserId()
            db.collection("follows").document(followId).update("status", "active").await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DIRECT MESSAGES & NOTES ---

    fun observeNotes(uid: String): Flow<List<Note>> = flow {
        val path = "notes"
        emitAll(
            db.collection("notes")
                .whereEqualTo("visibility", "public")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Note::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun publishNote(actor: UserProfile, text: String): Result<Unit> {
        var path = "notes"
        return try {
            val uid = requireUserId()
            val cleaned = text.trim()
            require(cleaned.isNotEmpty() && cleaned.length <= 60) { "Note must be 1–60 characters." }
            val ref = db.collection("notes").document(uid)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "username" to actor.username.ifBlank { "member" }.take(40),
                    "avatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(actor.avatarUrl),
                    "text" to cleaned,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun createOrGetConversation(
        actor: UserProfile,
        otherUser: UserProfile
    ): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            require(otherUser.userId.isNotBlank() && otherUser.userId != uid) {
                "You can't start a message thread with yourself."
            }
            val sorted = listOf(uid, otherUser.userId).sorted()
            val convId = "dm_${sorted[0].take(20)}_${sorted[1].take(20)}"
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val ref = db.collection("conversations").document(convId)
            path = ref.path
            val exists = try {
                ref.get().await().exists()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) false else throw e
            }
            if (!exists) {
                ref.set(
                    mapOf(
                        "memberUids" to sorted,
                        "participantNames" to mapOf(
                            uid to actor.username.ifBlank { "member" },
                            otherUser.userId to otherUser.username.ifBlank { "friend" }
                        ),
                        "title" to otherUser.username.ifBlank { "Chat" }.take(80),
                        "groupChat" to false,
                        "lastMessage" to "Started a conversation",
                        "unreadBy" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        actor: UserProfile,
        text: String,
        messageType: String = "text",
        replyToText: String? = null,
        mediaKey: String? = null
    ): Result<Unit> {
        var path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val validMedia = mediaKey?.takeIf { it.isNotBlank() }?.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS)
            val resolvedType = if (validMedia != null && messageType == "text") "image" else messageType
            val cleaned = text.trim()
            val finalText = when {
                cleaned.isNotEmpty() -> cleaned.take(1000)
                resolvedType == "image" && validMedia != null -> "Photo"
                else -> throw IllegalArgumentException("Message must be 1–1000 characters.")
            }
            val ref = db.collection("conversations").document(conversation.id).collection("messages").document()
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderUsername" to actor.username.ifBlank { "member" }.take(40),
                "memberUids" to conversation.memberUids,
                "text" to finalText,
                "messageType" to resolvedType,
                "mediaKey" to validMedia,
                "replyToText" to replyToText?.take(240),
                "readBy" to listOf(uid),
                "unsent" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            val others = conversation.memberUids.filter { it != uid }
            val preview = if (resolvedType == "image" && cleaned.isEmpty()) "Photo" else if (resolvedType == "image") "Photo: ${finalText.take(80)}" else finalText.take(120)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessage" to preview,
                    "unreadBy" to others,
                    "typingBy.$uid" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            others.forEach { recipientId ->
                sendNotification(
                    recipientId = recipientId,
                    actor = actor,
                    type = "message",
                    text = if (resolvedType == "image") "${actor.username} sent a photo." else "${actor.username} sent: ${finalText.take(60)}",
                    targetId = conversation.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversationId: String, messages: List<ChatMessage>) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "unreadBy" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val unreadMessages = messages.filter { it.senderId != uid && uid !in it.readBy }.takeLast(20)
            unreadMessages.forEach { msg ->
                runCatching {
                    db.collection("conversations").document(conversationId)
                        .collection("messages").document(msg.id)
                        .update("readBy", FieldValue.arrayUnion(uid))
                        .await()
                }
            }
        } catch (_: Exception) {
            // Non-fatal read receipt update
        }
    }

    suspend fun setTyping(conversationId: String, isTyping: Boolean) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "typingBy.$uid" to isTyping,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-fatal typing status update
        }
    }

    suspend fun reactToMessage(conversationId: String, messageId: String, emoji: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update("reactionEmoji", emoji.take(16))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unsendMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(mapOf("unsent" to true, "text" to "Message unsent"))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val path = "conversations/$conversationId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logCallEvent(
        conversationId: String,
        memberUids: List<String>,
        actor: UserProfile,
        callType: String,
        status: String,
        durationSeconds: Int
    ): Result<Unit> {
        if (conversationId.isBlank() || memberUids.size < 2) return Result.success(Unit)
        val path = "conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val label = if (callType == "video") "Video call" else "Voice call"
            val summary = when (status) {
                "missed" -> "Missed ${label.lowercase()}"
                "declined" -> "Declined ${label.lowercase()}"
                "ended" -> if (durationSeconds > 0) {
                    val m = durationSeconds / 60
                    val s = durationSeconds % 60
                    "$label · ${String.format(java.util.Locale.US, "%02d:%02d", m, s)}"
                } else {
                    "$label · Ended"
                }
                else -> label
            }
            val ref = db.collection("conversations").document(conversationId).collection("messages").document()
            val payload = mapOf(
                "conversationId" to conversationId,
                "senderId" to uid,
                "senderUsername" to actor.username.ifBlank { "member" }.take(40),
                "memberUids" to memberUids,
                "text" to summary,
                "messageType" to "call",
                "mediaKey" to (if (callType == "video") "video" else "audio"),
                "readBy" to listOf(uid),
                "unsent" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            val others = memberUids.filter { it != uid }
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "lastMessage" to summary,
                    "unreadBy" to if (status in listOf("missed", "declined")) others else emptyList<String>(),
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

    // --- NOTIFICATIONS ---

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    internal suspend fun sendNotification(
        recipientId: String,
        actor: UserProfile,
        type: String,
        text: String,
        targetId: String
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            if (recipientId.isBlank() || recipientId == uid) return
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to uid,
                    "actorUsername" to actor.username.ifBlank { "member" }.take(40),
                    "actorAvatarUrl" to MediaCodecUtil.safeDenormalizedAvatar(actor.avatarUrl),
                    "type" to type,
                    "text" to text.take(240),
                    "targetId" to targetId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DRAFTS ---

    fun observeDrafts(uid: String): Flow<List<Draft>> = flow {
        val path = "drafts"
        emitAll(
            db.collection("drafts")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Draft::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun saveDraft(
        mode: String,
        caption: String,
        location: String,
        hashtags: List<String>,
        filterName: String,
        audioTitle: String,
        mediaKey: String
    ): Result<Unit> {
        var path = "drafts"
        return try {
            val uid = requireUserId()
            val ref = db.collection("drafts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "mode" to (mode.takeIf { it in listOf("post", "story", "reel") } ?: "post"),
                    "caption" to caption.take(2200),
                    "location" to location.take(100),
                    "hashtags" to hashtags.take(30),
                    "filterName" to filterName.take(40),
                    "audioTitle" to audioTitle.take(120),
                    "mediaKey" to mediaKey.take(MediaCodecUtil.MAX_FIRESTORE_MEDIA_CHARS),
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteDraft(draftId: String): Result<Unit> {
        val path = "drafts/$draftId"
        return try {
            requireUserId()
            db.collection("drafts").document(draftId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- REPORTS & ADMIN ---

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to (targetType.takeIf { it in listOf("post", "user", "comment", "message") } ?: "post"),
                    "targetId" to targetId.take(128),
                    "reason" to reason.trim().ifBlank { "Community guidelines" }.take(120),
                    "details" to details.trim().take(500),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp()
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

    fun observeAdminReports(uid: String): Flow<List<Report>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Report::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update("status", status).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Opt-in showcase content creator (writes real Firestore docs owned by current user).
    suspend fun seedStarterShowcase(profile: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            createPost(
                profile = profile,
                mediaType = "photo",
                mediaUrls = listOf(BuiltInMedia.KEY_COASTAL),
                caption = "Slow afternoon espresso overlooking the coast. Light felt unreal today.",
                location = "Amalfi Coast",
                hashtags = listOf("travel", "coastal", "goldenhour", "friendsbook"),
                audioTitle = "",
                filterName = "Warm",
                visibility = "public"
            )
            createPost(
                profile = profile,
                mediaType = "photo",
                mediaUrls = listOf(BuiltInMedia.KEY_STUDIO),
                caption = "Morning pour-over and 35mm rolls before heading out into the city.",
                location = "Studio North",
                hashtags = listOf("minimal", "coffee", "analog", "morninglight"),
                audioTitle = "",
                filterName = "Clarendon",
                visibility = "public"
            )
            createPost(
                profile = profile,
                mediaType = "reel",
                mediaUrls = listOf(BuiltInMedia.KEY_REEL_CITY),
                caption = "Blue hour above the skyline — rooftop lights just flickered on.",
                location = "Downtown Terrace",
                hashtags = listOf("reels", "citylights", "twilight", "rooftop"),
                audioTitle = "Midnight Echoes • FriendsBook Audio",
                filterName = "Noir",
                visibility = "public"
            )
            createStory(
                actor = profile,
                mediaType = "photo",
                mediaKey = BuiltInMedia.KEY_AUTH_HERO,
                caption = "Golden hour with the crew",
                stickerText = "Weekend Vibes",
                backgroundHex = "#1A1A1D",
                highlightTitle = "Moments",
                visibility = "public"
            )
            publishNote(profile, "Golden hour rooftop hang tonight?")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/seed")
            Result.failure(e)
        }
    }

    // --- REAL-TIME VOICE & VIDEO CALL SIGNALING ---

    fun observeIncomingCalls(uid: String): Flow<List<CallSession>> = flow {
        val path = "calls"
        emitAll(
            db.collection("calls")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.calleeId == uid && it.status == "ringing" }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeCall(uid: String, callId: String): Flow<CallSession?> = flow {
        val path = "calls/$callId"
        emitAll(
            db.collection("calls").document(callId)
                .snapshots()
                .map { it.toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    suspend fun createCall(
        caller: UserProfile,
        calleeId: String,
        calleeUsername: String,
        conversationId: String?,
        callType: String
    ): Result<CallSession> {
        var path = "calls"
        return try {
            val uid = requireUserId()
            require(calleeId.isNotBlank() && calleeId != uid) { "Invalid call recipient." }
            val resolvedType = if (callType == "audio") "audio" else "video"
            val docRef = db.collection("calls").document()
            path = docRef.path
            val members = listOf(uid, calleeId).sorted()
            val payload = mutableMapOf<String, Any?>(
                "callerId" to uid,
                "callerUsername" to caller.username.ifBlank { "member" }.take(40),
                "calleeId" to calleeId.take(128),
                "calleeUsername" to calleeUsername.ifBlank { "friend" }.take(40),
                "conversationId" to conversationId?.takeIf { it.isNotBlank() }?.take(128),
                "memberUids" to members,
                "callType" to resolvedType,
                "status" to "ringing",
                "callerMuted" to false,
                "calleeMuted" to false,
                "callerCameraOn" to (resolvedType == "video"),
                "calleeCameraOn" to (resolvedType == "video"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            val session = CallSession(
                id = docRef.id,
                callerId = uid,
                callerUsername = caller.username.ifBlank { "member" }.take(40),
                calleeId = calleeId,
                calleeUsername = calleeUsername.ifBlank { "friend" }.take(40),
                conversationId = conversationId.orEmpty(),
                memberUids = members,
                callType = resolvedType,
                status = "ringing",
                callerMuted = false,
                calleeMuted = false,
                callerCameraOn = resolvedType == "video",
                calleeCameraOn = resolvedType == "video"
            )
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptCall(callId: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to "accepted",
                    "answeredAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            val valid = status.takeIf { it in listOf("ringing", "accepted", "declined", "ended", "missed") } ?: "ended"
            val updates = mutableMapOf<String, Any>(
                "status" to valid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (valid in listOf("declined", "ended", "missed")) {
                updates["endedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("calls").document(callId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallMediaState(
        callId: String,
        isCaller: Boolean,
        muted: Boolean,
        cameraOn: Boolean
    ): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            val updates = if (isCaller) {
                mapOf(
                    "callerMuted" to muted,
                    "callerCameraOn" to cameraOn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "calleeMuted" to muted,
                    "calleeCameraOn" to cameraOn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("calls").document(callId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCallSdp(callId: String, isOffer: Boolean, sdp: String): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            val field = if (isOffer) "offerSdp" else "answerSdp"
            db.collection("calls").document(callId).update(
                mapOf(field to sdp.take(100_000), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addIceCandidate(
        callId: String,
        memberUids: List<String>,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int
    ): Result<Unit> {
        val path = "calls/$callId/candidates"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "senderId" to uid,
                "memberUids" to memberUids,
                "candidate" to candidate.take(4000),
                "sdpMid" to sdpMid?.take(64),
                "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("calls").document(callId).collection("candidates").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeIceCandidates(uid: String, callId: String): Flow<List<IceCandidateDoc>> = flow {
        val path = "calls/$callId/candidates"
        emitAll(
            db.collection("calls").document(callId).collection("candidates")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(IceCandidateDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }
}
