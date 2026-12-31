package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Streaming(val partialText: String) : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val website: String = "",
    val avatarUrl: String = "",
    val accountType: String = "personal", // personal | creator | business
    val category: String = "",
    val pinnedPostIds: List<String> = emptyList(),
    val closeFriendsIds: List<String> = emptyList(),
    val suspended: Boolean = false,
    val verificationRequested: Boolean = false,
    val onlineVisible: Boolean = true,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    val privateAccount: Boolean = false,
    val verified: Boolean = false,
    val postsCount: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val role: String = "user",
    val usernameLower: String = "",
    val displayNameLower: String = "",
    val searchPrefixes: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val language: String = "en",
    val discoverable: Boolean = true,
    val recommendationOptOut: Boolean = false,
    val isMinorSafeMode: Boolean = false,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val commentControl: String = "everyone",
    val messagePermission: String = "everyone",
    val mentionPermission: String = "everyone",
    val tagPermission: String = "everyone",
    val storyAudience: String = "public",
    val showReadReceipts: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val searchable: Boolean = true,
    val appLanguage: String = "en",
    val hiddenWords: List<String> = emptyList(),
    val blockedUserIds: List<String> = emptyList(),
    val mutedUserIds: List<String> = emptyList(),
    val restrictedUserIds: List<String> = emptyList(),
    val hiddenPostIds: List<String> = emptyList(),
    val notInterestedPostIds: List<String> = emptyList(),
    val savedAudioTitles: List<String> = emptyList(),
    val recentlyViewedReelIds: List<String> = emptyList(),
    val recentlyViewedProfileIds: List<String> = emptyList(),
    val archivedConversationIds: List<String> = emptyList(),
    val mutedConversationIds: List<String> = emptyList(),
    val pinnedConversationIds: List<String> = emptyList(),
    val pushLikes: Boolean = true,
    val pushComments: Boolean = true,
    val pushFollows: Boolean = true,
    val pushMessages: Boolean = true,
    val notInterestedUserIds: List<String> = emptyList(),
    val fcmTokens: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val recentSearchHistory: List<String> = emptyList(),
    val recommendationOptOut: Boolean = false,
    val isMinorSafeMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val caption: String = "",
    val mediaType: String = "photo",
    val mediaKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val postIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoginSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val appVersion: String = "",
    val eventType: String = "sign_in",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerified: Boolean = false,
    val mediaType: String = "photo",
    val mediaUrls: List<String> = emptyList(),
    val caption: String = "",
    val location: String = "",
    val hashtags: List<String> = emptyList(),
    val mentionedUsernames: List<String> = emptyList(),
    val collaboratorUsername: String = "",
    val audioTitle: String = "",
    val filterName: String = "Original",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val storagePath: String = "",
    val hlsPath: String = "",
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val aspectRatio: Double = 0.5625,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val processingStatus: String = "ready",
    val audioId: String = "",
    val category: String = "",
    val savesCount: Long = 0L,
    val uniqueViewersCount: Long = 0L,
    val totalWatchTimeMs: Long = 0L,
    val completionsCount: Long = 0L,
    val skipsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelInteraction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reelId: String = "",
    val creatorId: String = "",
    val eventType: String = "impression",
    val watchDurationMs: Long = 0L,
    val completed: Boolean = false,
    val source: String = "reels",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileVisit(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val viewerId: String = "",
    val source: String = "explore",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AudioTrack(
    @DocumentId val id: String = "",
    val title: String = "",
    val creatorId: String = "",
    val creatorUsername: String = "",
    val usesCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postVisibility: String = "public",
    val userId: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val replyToCommentId: String = "",
    val likedBy: List<String> = emptyList(),
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val mediaType: String = "photo",
    val mediaKey: String = "",
    val caption: String = "",
    val stickerText: String = "",
    val backgroundHex: String = "#1D1D1F",
    val highlightTitle: String = "",
    val archived: Boolean = false,
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollVotesA: List<String> = emptyList(),
    val pollVotesB: List<String> = emptyList(),
    val questionPrompt: String = "",
    val mentionUsername: String = "",
    val linkUrl: String = "",
    val viewerIds: List<String> = emptyList(),
    val visibility: String = "public",
    val viewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Follow(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val adminUids: List<String> = emptyList(),
    val title: String = "",
    val groupDescription: String = "",
    val groupAvatarUrl: String = "",
    val pinnedMessageId: String = "",
    val pinnedMessageText: String = "",
    val groupChat: Boolean = false,
    val lastMessage: String = "",
    val unreadBy: List<String> = emptyList(),
    val typingBy: Map<String, Boolean> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderUsername: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val mediaKey: String = "",
    val replyToText: String = "",
    val reactionEmoji: String = "",
    val sharedTargetId: String = "",
    val edited: Boolean = false,
    val forwarded: Boolean = false,
    val pinned: Boolean = false,
    val readBy: List<String> = emptyList(),
    val unsent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorAvatarUrl: String = "",
    val type: String = "like",
    val text: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Draft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "post",
    val caption: String = "",
    val location: String = "",
    val hashtags: List<String> = emptyList(),
    val filterName: String = "Original",
    val audioTitle: String = "",
    val mediaKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Note(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Report(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val category: String = "",
    val note: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CreatorAnalyticsSummary(
    val rangeLabel: String = "All Time",
    val totalPosts: Int = 0,
    val totalReels: Int = 0,
    val totalLikes: Long = 0L,
    val totalComments: Long = 0L,
    val totalViews: Long = 0L,
    val totalShares: Long = 0L,
    val followersCount: Long = 0L,
    val engagementRatePercent: Double = 0.0,
    val topPosts: List<Post> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerUsername: String = "",
    val calleeId: String = "",
    val calleeUsername: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val callType: String = "video",
    val status: String = "ringing",
    val callerMuted: Boolean = false,
    val calleeMuted: Boolean = false,
    val callerCameraOn: Boolean = true,
    val calleeCameraOn: Boolean = true,
    val offerSdp: String = "",
    val answerSdp: String = "",
    val answeredAt: Timestamp? = null,
    val endedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IceCandidateDoc(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val candidate: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

object FriendsBookValidators {
    const val STORY_TTL_MS = 24L * 60L * 60L * 1000L

    fun isSafeHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > 240) return false
        return trimmed.startsWith("https://") && !trimmed.contains(" ") && trimmed.contains(".")
    }

    fun isStoryActive(story: Story, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (story.archived) return false
        val createdMs = story.createdAt?.toDate()?.time ?: return true
        return (nowMillis - createdMs) <= STORY_TTL_MS
    }

    fun extractMentions(caption: String): List<String> =
        Regex("@([a-zA-Z0-9._]{3,30})")
            .findAll(caption)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .take(20)
            .toList()

    fun computeAnalytics(
        posts: List<Post>,
        followersCount: Long,
        rangeDays: Int?,
        nowMillis: Long = System.currentTimeMillis()
    ): CreatorAnalyticsSummary {
        val filtered = if (rangeDays == null) {
            posts
        } else {
            val cutoff = nowMillis - rangeDays.toLong() * 24L * 60L * 60L * 1000L
            posts.filter { (it.createdAt?.toDate()?.time ?: nowMillis) >= cutoff }
        }
        val likes = filtered.sumOf { it.likesCount }
        val comments = filtered.sumOf { it.commentsCount }
        val views = filtered.sumOf { it.viewsCount }
        val shares = filtered.sumOf { it.sharesCount }
        val interactions = likes + comments + shares
        val denominator = when {
            views > 0L -> views.toDouble()
            followersCount > 0L -> followersCount.toDouble()
            filtered.isNotEmpty() -> (filtered.size * 10).toDouble()
            else -> 0.0
        }
        val rate = if (denominator > 0.0) (interactions.toDouble() / denominator) * 100.0 else 0.0
        val label = when (rangeDays) {
            7 -> "Last 7 Days"
            30 -> "Last 30 Days"
            else -> "All Time"
        }
        return CreatorAnalyticsSummary(
            rangeLabel = label,
            totalPosts = filtered.count { it.mediaType != "reel" },
            totalReels = filtered.count { it.mediaType == "reel" },
            totalLikes = likes,
            totalComments = comments,
            totalViews = views,
            totalShares = shares,
            followersCount = followersCount,
            engagementRatePercent = rate,
            topPosts = filtered.sortedByDescending { it.likesCount + it.commentsCount * 2 + it.sharesCount * 3 }.take(5)
        )
    }
}

object BuiltInMedia {
    const val KEY_COASTAL = "drawable:img_feed_coastal"
    const val KEY_STUDIO = "drawable:img_feed_studio"
    const val KEY_REEL_CITY = "drawable:img_reel_city"
    const val KEY_AUTH_HERO = "drawable:img_auth_hero"

    val presetPhotos = listOf(
        KEY_COASTAL to "Coastal Terrace",
        KEY_STUDIO to "Morning Studio",
        KEY_AUTH_HERO to "Rooftop Friends",
        KEY_REEL_CITY to "City Twilight"
    )

    @DrawableRes
    fun resolveDrawable(key: String?): Int? = when (key) {
        KEY_COASTAL -> R.drawable.img_feed_coastal_1798127334922
        KEY_STUDIO -> R.drawable.img_feed_studio_1798127336302
        KEY_REEL_CITY -> R.drawable.img_reel_city_1798127336142
        KEY_AUTH_HERO -> R.drawable.img_auth_hero_1798127335645
        else -> null
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

object AdminConfig {
    const val PRIMARY_ADMIN_EMAIL = "bantuakarsh46@gmail.com"
}
