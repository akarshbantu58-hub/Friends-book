package com.example.data

import com.google.firebase.Timestamp
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min

object FriendsBookInterests {
    val catalog = listOf(
        "Photography", "Travel", "Music", "Tech",
        "Art", "Fitness", "Food", "Design",
        "Film", "Gaming", "Nature", "Fashion",
        "Comedy", "Sports", "Lifestyle", "Education"
    )
}

data class RecommendationWeights(
    val mutualConnections: Double = 0.25,
    val sharedInterests: Double = 0.20,
    val similarFollowing: Double = 0.20,
    val engagement: Double = 0.15,
    val profileRelevance: Double = 0.10,
    val freshnessAndDiversity: Double = 0.10
)

data class SuggestedUserResult(
    val profile: UserProfile,
    val score: Double,
    val mutualCount: Int,
    val mutualPreviewNames: List<String>,
    val sharedInterests: List<String>,
    val reason: String,
    val bucket: String // "mutual" | "interest" | "popular" | "new" | "active"
)

data class VideoValidationResult(
    val valid: Boolean,
    val errorMessage: String? = null
)

data class ReelAnalyticsSummary(
    val rangeLabel: String = "All Time",
    val totalReels: Int = 0,
    val totalViews: Long = 0L,
    val uniqueViewers: Int = 0,
    val totalWatchTimeMs: Long = 0L,
    val avgWatchDurationMs: Long = 0L,
    val completionRatePercent: Double = 0.0,
    val totalLikes: Long = 0L,
    val totalComments: Long = 0L,
    val totalShares: Long = 0L,
    val totalSaves: Long = 0L,
    val profileVisits: Int = 0,
    val followersCount: Long = 0L,
    val topReels: List<Post> = emptyList()
)

object RecommendationEngine {

    const val MAX_PREFIX_COUNT = 60
    const val MAX_REEL_DURATION_MS = 180_000L
    const val MAX_REEL_SIZE_BYTES = 100L * 1024L * 1024L
    const val MIN_TRIM_DURATION_MS = 500L

    private val SUPPORTED_VIDEO_MIME_TYPES = setOf(
        "video/mp4",
        "video/quicktime",
        "video/webm",
        "video/3gpp",
        "video/x-matroska"
    )

    fun normalizeSearchToken(raw: String): String =
        raw.trim()
            .removePrefix("@")
            .removePrefix("#")
            .lowercase()
            .replace(Regex("[^a-z0-9._\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun generateSearchPrefixes(
        username: String,
        displayName: String,
        maxCount: Int = MAX_PREFIX_COUNT
    ): List<String> {
        val prefixes = LinkedHashSet<String>()
        val cleanUser = username.trim().removePrefix("@").lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
        val cleanDisplay = displayName.trim().lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .trim()

        // Full username prefixes (length 1..18)
        for (i in 1..min(cleanUser.length, 18)) {
            prefixes.add(cleanUser.substring(0, i))
            if (prefixes.size >= maxCount) return prefixes.toList()
        }

        // Sub-tokens inside username (e.g., john.doe -> doe)
        cleanUser.split('.', '_').filter { it.length >= 2 }.forEach { token ->
            for (i in 1..min(token.length, 12)) {
                prefixes.add(token.substring(0, i))
                if (prefixes.size >= maxCount) return prefixes.toList()
            }
        }

        // Display name whole & word prefixes
        if (cleanDisplay.isNotEmpty()) {
            val collapsed = cleanDisplay.replace(Regex("\\s+"), " ")
            for (i in 1..min(collapsed.length, 16)) {
                prefixes.add(collapsed.substring(0, i))
                if (prefixes.size >= maxCount) return prefixes.toList()
            }
            collapsed.split(' ').filter { it.length >= 2 }.forEach { word ->
                for (i in 2..min(word.length, 12)) {
                    prefixes.add(word.substring(0, i))
                    if (prefixes.size >= maxCount) return prefixes.toList()
                }
            }
        }
        return prefixes.toList()
    }

    fun computeSuggestedUsers(
        currentUser: UserProfile,
        privateSettings: UserPrivateSettings,
        candidates: List<UserProfile>,
        myFollowingIds: Set<String>,
        myFollowerIds: Set<String>,
        candidateMutualCounts: Map<String, Int> = emptyMap(),
        candidateMutualPreviews: Map<String, List<String>> = emptyMap(),
        engagedCreatorIds: Set<String> = emptySet(),
        blockedByCandidateIds: Set<String> = emptySet(),
        followingInterestsCount: Map<String, Int> = emptyMap(),
        weights: RecommendationWeights = RecommendationWeights(),
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 25
    ): List<SuggestedUserResult> {
        val myUid = currentUser.userId.ifBlank { currentUser.id }
        val myInterests = currentUser.interests.map { it.lowercase().trim() }.filter { it.isNotEmpty() }.toSet()
        val blockedSet = privateSettings.blockedUserIds.toSet()
        val mutedSet = privateSettings.mutedUserIds.toSet()
        val restrictedSet = privateSettings.restrictedUserIds.toSet()
        val notInterestedSet = privateSettings.notInterestedUserIds.toSet()

        val eligible = candidates.filter { user ->
            val cid = user.userId.ifBlank { user.id }
            cid.isNotBlank() &&
                cid != myUid &&
                cid !in myFollowingIds &&
                cid !in blockedSet &&
                cid !in blockedByCandidateIds &&
                cid !in mutedSet &&
                cid !in restrictedSet &&
                cid !in notInterestedSet &&
                !user.suspended &&
                user.discoverable &&
                !user.privateAccount &&
                user.username.isNotBlank()
        }.distinctBy { it.userId.ifBlank { it.id } }

        val maxFollowers = eligible.maxOfOrNull { it.followersCount }?.coerceAtLeast(1L) ?: 1L
        val maxPosts = eligible.maxOfOrNull { it.postsCount }?.coerceAtLeast(1L) ?: 1L

        val scored = eligible.map { candidate ->
            val cid = candidate.userId.ifBlank { candidate.id }
            val mutualCount = candidateMutualCounts[cid] ?: if (cid in myFollowerIds) 1 else 0
            val mutualScore = (mutualCount.toDouble() / 5.0).coerceIn(0.0, 1.0)

            val candidateInterests = candidate.interests.map { it.lowercase().trim() }.filter { it.isNotEmpty() }.toSet()
            val shared = if (myInterests.isNotEmpty() && candidateInterests.isNotEmpty()) {
                myInterests.intersect(candidateInterests).toList().sorted()
            } else {
                emptyList()
            }
            val sharedInterestScore = if (myInterests.isEmpty()) 0.0 else {
                (shared.size.toDouble() / min(myInterests.size, 3).coerceAtLeast(1)).coerceIn(0.0, 1.0)
            }

            // Similar following patterns approximated via interests shared with people I follow
            val patternHits = candidateInterests.sumOf { followingInterestsCount[it] ?: 0 }
            val similarFollowScore = if (patternHits > 0) {
                (ln(1.0 + patternHits) / ln(6.0)).coerceIn(0.0, 1.0)
            } else if (cid in myFollowerIds) {
                0.75
            } else {
                0.0
            }

            val engagementScore = when {
                cid in engagedCreatorIds -> 1.0
                candidate.followersCount > 0L -> (ln(1.0 + candidate.followersCount.toDouble()) / ln(1.0 + maxFollowers.toDouble())).coerceIn(0.0, 1.0)
                else -> 0.1
            }

            val profileComplete = (
                (if (candidate.avatarUrl.isNotBlank()) 0.30 else 0.0) +
                    (if (candidate.bio.isNotBlank()) 0.25 else 0.0) +
                    (if (candidate.postsCount > 0L) 0.25 else 0.0) +
                    (if (candidate.verified) 0.10 else 0.0) +
                    (0.10 * (candidate.postsCount.toDouble() / maxPosts.toDouble()))
                ).coerceIn(0.0, 1.0)

            val createdMs = candidate.createdAt?.toDate()?.time ?: nowMillis
            val lastActiveMs = candidate.lastActiveAt?.toDate()?.time ?: createdMs
            val ageDays = ((nowMillis - createdMs).coerceAtLeast(0L)).toDouble() / 86_400_000.0
            val activeDays = ((nowMillis - lastActiveMs).coerceAtLeast(0L)).toDouble() / 86_400_000.0
            val freshnessScore = (0.55 * exp(-activeDays / 14.0) + 0.45 * exp(-ageDays / 45.0)).coerceIn(0.0, 1.0)

            val total = (
                weights.mutualConnections * mutualScore +
                    weights.sharedInterests * sharedInterestScore +
                    weights.similarFollowing * similarFollowScore +
                    weights.engagement * engagementScore +
                    weights.profileRelevance * profileComplete +
                    weights.freshnessAndDiversity * freshnessScore
                ).coerceIn(0.0, 1.0)

            val previewNames = candidateMutualPreviews[cid].orEmpty()
            val reason: String
            val bucket: String
            when {
                mutualCount > 0 -> {
                    bucket = "mutual"
                    reason = when {
                        previewNames.isNotEmpty() && mutualCount > 1 -> "Followed by ${previewNames.first()} + ${mutualCount - 1} mutual"
                        previewNames.isNotEmpty() -> "Followed by ${previewNames.first()}"
                        cid in myFollowerIds -> "Follows you"
                        else -> "$mutualCount mutual connection${if (mutualCount == 1) "" else "s"}"
                    }
                }
                shared.isNotEmpty() -> {
                    bucket = "interest"
                    reason = "Shares ${shared.take(2).joinToString(" & ") { it.replaceFirstChar { c -> c.uppercase() } }}"
                }
                ageDays <= 21.0 -> {
                    bucket = "new"
                    reason = "New on FriendsBook"
                }
                candidate.followersCount >= 5L || candidate.verified -> {
                    bucket = "popular"
                    reason = "Popular creator"
                }
                else -> {
                    bucket = "active"
                    reason = "Recently active"
                }
            }

            SuggestedUserResult(
                profile = candidate,
                score = total,
                mutualCount = mutualCount,
                mutualPreviewNames = previewNames,
                sharedInterests = shared,
                reason = reason,
                bucket = bucket
            )
        }

        // Light diversity pass: avoid clustering identical category/bucket strictly at the top
        val sorted = scored.sortedByDescending { it.score }
        val result = ArrayList<SuggestedUserResult>(min(sorted.size, limit))
        val deferred = ArrayList<SuggestedUserResult>()
        for (item in sorted) {
            if (result.size >= limit) break
            val prevBucket = result.lastOrNull()?.bucket
            val prevPrevBucket = result.getOrNull(result.size - 2)?.bucket
            if (prevBucket == item.bucket && prevPrevBucket == item.bucket) {
                deferred.add(item)
            } else {
                result.add(item)
            }
        }
        for (item in deferred) {
            if (result.size >= limit) break
            result.add(item)
        }
        return result
    }

    fun rankReels(
        reels: List<Post>,
        currentUser: UserProfile,
        privateSettings: UserPrivateSettings,
        myFollowingIds: Set<String>,
        interactions: List<ReelInteraction>,
        selectedTab: String = "For You", // "For You" | "Following" | "New Creators" | "Interests"
        sessionSeed: Long = 0L,
        nowMillis: Long = System.currentTimeMillis(),
        maxConsecutiveSameCreator: Int = 2
    ): List<Post> {
        val blocked = privateSettings.blockedUserIds.toSet()
        val muted = privateSettings.mutedUserIds.toSet()
        val hidden = privateSettings.hiddenPostIds.toSet()
        val notInterestedPosts = privateSettings.notInterestedPostIds.toSet()
        val notInterestedUsers = privateSettings.notInterestedUserIds.toSet()
        val myInterests = (currentUser.interests + privateSettings.interests)
            .map { it.lowercase().trim() }.filter { it.isNotEmpty() }.toSet()

        val negativeReelIds = interactions
            .filter { it.eventType == "not_interested" || it.eventType == "report" }
            .map { it.reelId }.toSet()
        val skippedReelIds = interactions
            .filter { it.eventType == "skip" }
            .map { it.reelId }.toSet()
        val positiveReelIds = interactions
            .filter { it.eventType in setOf("like", "save", "share", "completion", "follow_after_view", "comment") }
            .map { it.reelId }.toSet()
        val impressionCountByReel = interactions
            .filter { it.eventType == "impression" }
            .groupingBy { it.reelId }.eachCount()
        val engagedCreatorCounts = interactions
            .filter { it.eventType in setOf("like", "save", "share", "completion", "follow_after_view", "profile_visit") }
            .groupingBy { it.creatorId }.eachCount()

        val filtered = reels.filter { post ->
            !post.archived &&
                post.id !in hidden &&
                post.id !in notInterestedPosts &&
                post.id !in negativeReelIds &&
                post.userId !in blocked &&
                post.userId !in muted &&
                post.userId !in notInterestedUsers
        }

        val tabFiltered = when (selectedTab) {
            "Following" -> filtered.filter { it.userId in myFollowingIds || it.userId == currentUser.userId }
            "New Creators" -> filtered.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            "Interests" -> if (myInterests.isEmpty()) filtered else {
                val matched = filtered.filter { post ->
                    val tags = post.hashtags.map { it.lowercase() }.toSet()
                    post.category.lowercase() in myInterests || tags.intersect(myInterests).isNotEmpty()
                }
                if (matched.isNotEmpty()) matched else filtered
            }
            else -> filtered
        }

        if (privateSettings.recommendationOptOut) {
            return tabFiltered.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

        val scored = tabFiltered.map { post ->
            val tags = post.hashtags.map { it.lowercase() }.toSet()
            val cat = post.category.lowercase()
            val interestMatch = if (myInterests.isEmpty()) 0.25 else {
                val hits = tags.intersect(myInterests).size + (if (cat.isNotBlank() && cat in myInterests) 1 else 0)
                (hits.toDouble() / 2.0).coerceIn(0.0, 1.0)
            }
            val followBoost = if (post.userId in myFollowingIds) 0.22 else 0.0
            val creatorAffinity = ((engagedCreatorCounts[post.userId] ?: 0).toDouble() / 4.0).coerceIn(0.0, 1.0) * 0.16

            val engagementRaw = post.likesCount * 2.0 + post.commentsCount * 3.0 + post.sharesCount * 4.0 +
                post.savesCount * 3.5 + post.completionsCount * 2.5
            val engagementNorm = (ln(1.0 + engagementRaw) / ln(101.0)).coerceIn(0.0, 1.0)

            val createdMs = post.createdAt?.toDate()?.time ?: nowMillis
            val ageHours = ((nowMillis - createdMs).coerceAtLeast(0L)).toDouble() / 3_600_000.0
            val freshness = exp(-ageHours / 96.0).coerceIn(0.0, 1.0)

            val skipPenalty = if (post.id in skippedReelIds && post.id !in positiveReelIds) 0.28 else 0.0
            val repeatDecay = ((impressionCountByReel[post.id] ?: 0).coerceAtMost(5) * 0.06)
            val newCreatorBoost = if (selectedTab == "New Creators" && ageHours <= 168.0) 0.18 else 0.0
            val sessionJitter = ((((post.id.hashCode().toLong() xor sessionSeed) and 0x7FFL).toDouble() / 2048.0) * 0.04)

            val total = (
                0.22 * interestMatch +
                    followBoost +
                    creatorAffinity +
                    0.22 * engagementNorm +
                    0.18 * freshness +
                    newCreatorBoost +
                    sessionJitter -
                    skipPenalty -
                    repeatDecay
                ).coerceIn(0.0, 1.0)
            post to total
        }.sortedByDescending { it.second }.map { it.first }

        return applyCreatorDiversityCap(scored, maxConsecutiveSameCreator)
    }

    fun applyCreatorDiversityCap(reels: List<Post>, maxConsecutive: Int = 2): List<Post> {
        if (maxConsecutive <= 0 || reels.size <= maxConsecutive) return reels
        val remaining = ArrayDeque(reels)
        val result = ArrayList<Post>(reels.size)
        var guard = reels.size * 3
        while (remaining.isNotEmpty() && guard-- > 0) {
            val tailCreators = result.takeLast(maxConsecutive).map { it.userId }
            val violateCap = tailCreators.size == maxConsecutive && tailCreators.distinct().size == 1
            if (!violateCap) {
                result.add(remaining.removeFirst())
            } else {
                val blockedCreator = tailCreators.first()
                val nextDifferent = remaining.firstOrNull { it.userId != blockedCreator }
                if (nextDifferent != null) {
                    remaining.remove(nextDifferent)
                    result.add(nextDifferent)
                } else {
                    result.add(remaining.removeFirst())
                }
            }
        }
        result.addAll(remaining)
        return result
    }

    fun validateVideoUpload(
        durationMs: Long,
        sizeBytes: Long,
        mimeType: String?,
        trimStartMs: Long,
        trimEndMs: Long
    ): VideoValidationResult {
        if (!mimeType.isNullOrBlank() && mimeType.lowercase() !in SUPPORTED_VIDEO_MIME_TYPES) {
            return VideoValidationResult(false, "Unsupported format ($mimeType). Use MP4, MOV, or WebM.")
        }
        if (sizeBytes > MAX_REEL_SIZE_BYTES) {
            val mb = sizeBytes / (1024L * 1024L)
            return VideoValidationResult(false, "Video is ${mb} MB. Maximum allowed size is 100 MB.")
        }
        if (durationMs > MAX_REEL_DURATION_MS) {
            return VideoValidationResult(false, "Video exceeds the 3-minute Reel limit.")
        }
        if (trimStartMs < 0L) {
            return VideoValidationResult(false, "Trim start cannot be negative.")
        }
        val effectiveEnd = if (trimEndMs > 0L) trimEndMs else durationMs
        if (durationMs > 0L && effectiveEnd > durationMs) {
            return VideoValidationResult(false, "Trim end cannot exceed video duration.")
        }
        if (durationMs > 0L && (effectiveEnd - trimStartMs) < MIN_TRIM_DURATION_MS) {
            return VideoValidationResult(false, "Reel must be at least 0.5 seconds long.")
        }
        return VideoValidationResult(true)
    }

    fun computeReelAnalyticsSummary(
        posts: List<Post>,
        interactions: List<ReelInteraction>,
        profileVisits: List<ProfileVisit>,
        followersCount: Long,
        rangeDays: Int?,
        nowMillis: Long = System.currentTimeMillis()
    ): ReelAnalyticsSummary {
        val cutoff = rangeDays?.let { nowMillis - it.toLong() * 86_400_000L }
        val reels = posts.filter { it.mediaType == "reel" }.filter { post ->
            cutoff == null || (post.createdAt?.toDate()?.time ?: nowMillis) >= cutoff
        }
        val reelIds = reels.map { it.id }.toSet()
        val scopedEvents = interactions.filter { ev ->
            (cutoff == null || (ev.createdAt?.toDate()?.time ?: nowMillis) >= cutoff) &&
                (reelIds.isEmpty() || ev.reelId in reelIds)
        }
        val scopedVisits = profileVisits.filter { v ->
            cutoff == null || (v.createdAt?.toDate()?.time ?: nowMillis) >= cutoff
        }

        val playbackStarts = scopedEvents.count { it.eventType == "playback_start" }
        val completions = scopedEvents.count { it.eventType == "completion" }
        val eventWatchMs = scopedEvents.sumOf { it.watchDurationMs.coerceAtLeast(0L) }
        val docViews = reels.sumOf { it.viewsCount }
        val docWatchMs = reels.sumOf { it.totalWatchTimeMs }
        val docCompletions = reels.sumOf { it.completionsCount }

        val totalViews = maxOf(docViews, playbackStarts.toLong())
        val uniqueViewers = scopedEvents
            .filter { it.eventType in setOf("impression", "playback_start", "completion", "watch_duration") }
            .map { it.userId }
            .filter { it.isNotBlank() }
            .distinct()
            .size
        val totalWatchMs = maxOf(docWatchMs, eventWatchMs)
        val totalCompletions = maxOf(docCompletions, completions.toLong())
        val avgWatchMs = if (totalViews > 0L) totalWatchMs / totalViews else 0L
        val completionRate = if (totalViews > 0L) {
            ((totalCompletions.toDouble() / totalViews.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val likes = reels.sumOf { it.likesCount }
        val comments = reels.sumOf { it.commentsCount }
        val shares = reels.sumOf { it.sharesCount }
        val saves = maxOf(
            reels.sumOf { it.savesCount },
            scopedEvents.count { it.eventType == "save" }.toLong()
        )
        val label = when (rangeDays) {
            7 -> "Last 7 Days"
            30 -> "Last 30 Days"
            else -> "All Time"
        }

        return ReelAnalyticsSummary(
            rangeLabel = label,
            totalReels = reels.size,
            totalViews = totalViews,
            uniqueViewers = uniqueViewers,
            totalWatchTimeMs = totalWatchMs,
            avgWatchDurationMs = avgWatchMs,
            completionRatePercent = completionRate,
            totalLikes = likes,
            totalComments = comments,
            totalShares = shares,
            totalSaves = saves,
            profileVisits = scopedVisits.size,
            followersCount = followersCount,
            topReels = reels.sortedByDescending {
                it.viewsCount + it.likesCount * 3 + it.sharesCount * 5 + it.completionsCount * 4
            }.take(5)
        )
    }

    fun followEdgeId(followerId: String, followingId: String): String =
        "${followerId}_${followingId}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    fun formatDuration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        return if (m > 0) String.format(java.util.Locale.US, "%d:%02d", m, s)
        else String.format(java.util.Locale.US, "0:%02d", s)
    }
}
