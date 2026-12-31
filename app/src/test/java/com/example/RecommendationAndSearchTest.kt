package com.example

import com.example.data.Post
import com.example.data.ProfileVisit
import com.example.data.RecommendationEngine
import com.example.data.RecommendationWeights
import com.example.data.ReelInteraction
import com.example.data.UserPrivateSettings
import com.example.data.UserProfile
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class RecommendationAndSearchTest {

    private val nowMs = 1_767_000_000_000L

    private fun tsHoursAgo(hours: Long): Timestamp =
        Timestamp(Date(nowMs - hours * 3_600_000L))

    private fun tsDaysAgo(days: Long): Timestamp =
        Timestamp(Date(nowMs - days * 86_400_000L))

    private fun user(
        id: String,
        username: String,
        displayName: String = username,
        interests: List<String> = emptyList(),
        followers: Long = 0L,
        posts: Long = 1L,
        discoverable: Boolean = true,
        privateAccount: Boolean = false,
        suspended: Boolean = false,
        verified: Boolean = false,
        bio: String = "Creator bio",
        avatarUrl: String = "https://example.com/a.jpg",
        createdDaysAgo: Long = 30L,
        activeDaysAgo: Long = 1L
    ) = UserProfile(
        id = id,
        userId = id,
        username = username,
        displayName = displayName,
        bio = bio,
        avatarUrl = avatarUrl,
        interests = interests,
        followersCount = followers,
        postsCount = posts,
        discoverable = discoverable,
        privateAccount = privateAccount,
        suspended = suspended,
        verified = verified,
        createdAt = tsDaysAgo(createdDaysAgo),
        lastActiveAt = tsDaysAgo(activeDaysAgo)
    )

    private fun reel(
        id: String,
        userId: String,
        category: String = "Tech",
        hashtags: List<String> = emptyList(),
        likes: Long = 0L,
        comments: Long = 0L,
        shares: Long = 0L,
        saves: Long = 0L,
        views: Long = 0L,
        watchMs: Long = 0L,
        completions: Long = 0L,
        hoursAgo: Long = 12L
    ) = Post(
        id = id,
        userId = userId,
        authorUsername = "user_$userId",
        mediaType = "reel",
        category = category,
        hashtags = hashtags,
        likesCount = likes,
        commentsCount = comments,
        sharesCount = shares,
        savesCount = saves,
        viewsCount = views,
        totalWatchTimeMs = watchMs,
        completionsCount = completions,
        createdAt = tsHoursAgo(hoursAgo)
    )

    @Test
    fun normalizeSearchToken_stripsSymbolsAndCollapsesWhitespace() {
        assertEquals("john.doe", RecommendationEngine.normalizeSearchToken("  @John.Doe!  "))
        assertEquals("friendsbook reels", RecommendationEngine.normalizeSearchToken("#FriendsBook   Reels"))
        assertEquals("", RecommendationEngine.normalizeSearchToken("   !!!   "))
    }

    @Test
    fun generateSearchPrefixes_includesUsernameSubTokensAndCapsAtMax() {
        val prefixes = RecommendationEngine.generateSearchPrefixes(
            username = "@Akarsh.Dev",
            displayName = "Akarsh Bantu Photography Studio"
        )
        assertTrue(prefixes.contains("a"))
        assertTrue(prefixes.contains("akarsh"))
        assertTrue(prefixes.contains("akarsh.dev"))
        assertTrue(prefixes.contains("dev"))
        assertTrue(prefixes.contains("bantu"))
        assertTrue(prefixes.size <= RecommendationEngine.MAX_PREFIX_COUNT)
        assertTrue(prefixes.all { it == it.lowercase() })

        val bounded = RecommendationEngine.generateSearchPrefixes(
            username = "super_long_username_with_many_parts_here",
            displayName = "Alpha Beta Gamma Delta Epsilon Zeta",
            maxCount = 15
        )
        assertEquals(15, bounded.size)
    }

    @Test
    fun computeSuggestedUsers_enforcesStrictExclusionsAndBuildsReasons() {
        val me = user("me", "me", interests = listOf("Tech", "Photography"))
        val settings = UserPrivateSettings(
            blockedUserIds = listOf("blocked"),
            mutedUserIds = listOf("muted"),
            restrictedUserIds = listOf("restricted"),
            notInterestedUserIds = listOf("dismissed")
        )
        val candidates = listOf(
            me,
            user("followed", "followed"),
            user("blocked", "blocked"),
            user("blocked_by", "blocked_by"),
            user("muted", "muted"),
            user("restricted", "restricted"),
            user("dismissed", "dismissed"),
            user("suspended", "suspended", suspended = true),
            user("hidden", "hidden", discoverable = false),
            user("private_u", "private_u", privateAccount = true),
            user("mutual_u", "mutual_u", interests = listOf("Music"), followers = 5),
            user("interest_u", "interest_u", interests = listOf("Tech", "Photography"), followers = 12),
            user("new_u", "new_u", interests = emptyList(), createdDaysAgo = 3)
        )

        val results = RecommendationEngine.computeSuggestedUsers(
            currentUser = me,
            privateSettings = settings,
            candidates = candidates,
            myFollowingIds = setOf("followed"),
            myFollowerIds = setOf("mutual_u"),
            candidateMutualCounts = mapOf("mutual_u" to 3),
            candidateMutualPreviews = mapOf("mutual_u" to listOf("ananya")),
            engagedCreatorIds = setOf("interest_u"),
            blockedByCandidateIds = setOf("blocked_by"),
            followingInterestsCount = mapOf("tech" to 4, "photography" to 2),
            nowMillis = nowMs
        )

        val ids = results.map { it.profile.userId }
        assertEquals(setOf("mutual_u", "interest_u", "new_u"), ids.toSet())

        val mutual = results.first { it.profile.userId == "mutual_u" }
        assertEquals(3, mutual.mutualCount)
        assertTrue(mutual.reason.contains("ananya"))
        assertEquals("mutual", mutual.bucket)

        val interest = results.first { it.profile.userId == "interest_u" }
        assertEquals("interest", interest.bucket)
        assertTrue(interest.reason.contains("Photography") || interest.reason.contains("Tech"))
        assertEquals(listOf("photography", "tech"), interest.sharedInterests)

        val newbie = results.first { it.profile.userId == "new_u" }
        assertEquals("new", newbie.bucket)
        assertEquals("New on FriendsBook", newbie.reason)
    }

    @Test
    fun computeSuggestedUsers_respectsCustomWeights() {
        val me = user("me", "me", interests = listOf("Tech"))
        val interestMatch = user("i", "interest_match", interests = listOf("Tech"), followers = 0, posts = 0, avatarUrl = "", bio = "")
        val mutualOnly = user("m", "mutual_only", interests = emptyList(), followers = 0, posts = 0, avatarUrl = "", bio = "")

        val interestHeavy = RecommendationEngine.computeSuggestedUsers(
            currentUser = me,
            privateSettings = UserPrivateSettings(),
            candidates = listOf(interestMatch, mutualOnly),
            myFollowingIds = emptySet(),
            myFollowerIds = emptySet(),
            candidateMutualCounts = mapOf("m" to 5),
            weights = RecommendationWeights(
                mutualConnections = 0.0,
                sharedInterests = 1.0,
                similarFollowing = 0.0,
                engagement = 0.0,
                profileRelevance = 0.0,
                freshnessAndDiversity = 0.0
            ),
            nowMillis = nowMs
        )
        assertEquals("i", interestHeavy.first().profile.userId)

        val mutualHeavy = RecommendationEngine.computeSuggestedUsers(
            currentUser = me,
            privateSettings = UserPrivateSettings(),
            candidates = listOf(interestMatch, mutualOnly),
            myFollowingIds = emptySet(),
            myFollowerIds = emptySet(),
            candidateMutualCounts = mapOf("m" to 5),
            weights = RecommendationWeights(
                mutualConnections = 1.0,
                sharedInterests = 0.0,
                similarFollowing = 0.0,
                engagement = 0.0,
                profileRelevance = 0.0,
                freshnessAndDiversity = 0.0
            ),
            nowMillis = nowMs
        )
        assertEquals("m", mutualHeavy.first().profile.userId)
    }

    @Test
    fun rankReels_filtersNegativesAppliesSkipPenaltyDiversityAndOptOut() {
        val me = user("me", "me", interests = listOf("Tech"))
        val reels = listOf(
            reel("r1", "c1", category = "Tech", likes = 50, hoursAgo = 2),
            reel("r2", "c1", category = "Tech", likes = 48, hoursAgo = 3),
            reel("r3", "c1", category = "Tech", likes = 45, hoursAgo = 4),
            reel("r4", "c2", category = "Tech", likes = 40, hoursAgo = 5),
            reel("r_skip", "c3", category = "Tech", likes = 40, hoursAgo = 5),
            reel("r_neg", "c4", category = "Tech", likes = 100, hoursAgo = 1),
            reel("r_rep", "c5", category = "Tech", likes = 100, hoursAgo = 1),
            reel("r_old_food", "c6", category = "Food", likes = 1, hoursAgo = 1)
        )
        val interactions = listOf(
            ReelInteraction(userId = "me", reelId = "r_neg", creatorId = "c4", eventType = "not_interested"),
            ReelInteraction(userId = "me", reelId = "r_rep", creatorId = "c5", eventType = "report"),
            ReelInteraction(userId = "me", reelId = "r_skip", creatorId = "c3", eventType = "skip")
        )

        val ranked = RecommendationEngine.rankReels(
            reels = reels,
            currentUser = me,
            privateSettings = UserPrivateSettings(),
            myFollowingIds = emptySet(),
            interactions = interactions,
            selectedTab = "For You",
            sessionSeed = 42L,
            nowMillis = nowMs,
            maxConsecutiveSameCreator = 2
        )

        val rankedIds = ranked.map { it.id }
        assertFalse("r_neg" in rankedIds)
        assertFalse("r_rep" in rankedIds)
        assertTrue(rankedIds.indexOf("r4") < rankedIds.indexOf("r_skip"))

        // Diversity cap: never 3 consecutive items from c1 when alternatives exist
        var streak = 1
        for (i in 1 until ranked.size) {
            streak = if (ranked[i].userId == ranked[i - 1].userId) streak + 1 else 1
            assertTrue("Exceeded max consecutive creator cap at index $i", streak <= 2)
        }

        // Cold-start Interests tab filters to matching category
        val interestsOnly = RecommendationEngine.rankReels(
            reels = reels,
            currentUser = me,
            privateSettings = UserPrivateSettings(),
            myFollowingIds = emptySet(),
            interactions = interactions,
            selectedTab = "Interests",
            nowMillis = nowMs
        )
        assertFalse(interestsOnly.any { it.id == "r_old_food" })

        // Opt-out falls back strictly to reverse-chronological order
        val chronological = RecommendationEngine.rankReels(
            reels = listOf(
                reel("oldest", "c1", hoursAgo = 50, likes = 999),
                reel("newest", "c2", hoursAgo = 1, likes = 0),
                reel("middle", "c3", hoursAgo = 10, likes = 50)
            ),
            currentUser = me,
            privateSettings = UserPrivateSettings(recommendationOptOut = true),
            myFollowingIds = emptySet(),
            interactions = emptyList(),
            nowMillis = nowMs
        )
        assertEquals(listOf("newest", "middle", "oldest"), chronological.map { it.id })

        // Deterministic tie-breaking for the same session seed
        val runA = RecommendationEngine.rankReels(
            reels = reels, currentUser = me, privateSettings = UserPrivateSettings(),
            myFollowingIds = emptySet(), interactions = emptyList(), sessionSeed = 77L, nowMillis = nowMs
        ).map { it.id }
        val runB = RecommendationEngine.rankReels(
            reels = reels, currentUser = me, privateSettings = UserPrivateSettings(),
            myFollowingIds = emptySet(), interactions = emptyList(), sessionSeed = 77L, nowMillis = nowMs
        ).map { it.id }
        assertEquals(runA, runB)
    }

    @Test
    fun validateVideoUpload_checksMimeSizeDurationAndTrimWindow() {
        assertTrue(
            RecommendationEngine.validateVideoUpload(
                durationMs = 15_000L, sizeBytes = 20_000_000L, mimeType = "video/mp4",
                trimStartMs = 0L, trimEndMs = 15_000L
            ).valid
        )
        assertFalse(
            RecommendationEngine.validateVideoUpload(
                durationMs = 15_000L, sizeBytes = 1_000L, mimeType = "image/jpeg",
                trimStartMs = 0L, trimEndMs = 15_000L
            ).valid
        )
        assertFalse(
            RecommendationEngine.validateVideoUpload(
                durationMs = 15_000L,
                sizeBytes = RecommendationEngine.MAX_REEL_SIZE_BYTES + 1L,
                mimeType = "video/mp4",
                trimStartMs = 0L, trimEndMs = 15_000L
            ).valid
        )
        assertFalse(
            RecommendationEngine.validateVideoUpload(
                durationMs = RecommendationEngine.MAX_REEL_DURATION_MS + 1L,
                sizeBytes = 1_000L, mimeType = "video/mp4",
                trimStartMs = 0L, trimEndMs = 10_000L
            ).valid
        )
        assertFalse(
            RecommendationEngine.validateVideoUpload(
                durationMs = 10_000L, sizeBytes = 1_000L, mimeType = "video/mp4",
                trimStartMs = -100L, trimEndMs = 5_000L
            ).valid
        )
        assertFalse(
            RecommendationEngine.validateVideoUpload(
                durationMs = 10_000L, sizeBytes = 1_000L, mimeType = "video/mp4",
                trimStartMs = 5_000L, trimEndMs = 5_300L
            ).valid
        )
    }

    @Test
    fun computeReelAnalyticsSummary_aggregatesAndScopesByDateRange() {
        val recentReel = reel("r_new", "me", likes = 10, comments = 2, shares = 1, saves = 3, views = 2, watchMs = 6_000L, completions = 1, hoursAgo = 24)
        val oldReel = reel("r_old", "me", likes = 40, views = 10, watchMs = 50_000L, completions = 5, hoursAgo = 24 * 20)
        val events = listOf(
            ReelInteraction(userId = "u1", reelId = "r_new", creatorId = "me", eventType = "playback_start", createdAt = tsHoursAgo(5)),
            ReelInteraction(userId = "u2", reelId = "r_new", creatorId = "me", eventType = "playback_start", createdAt = tsHoursAgo(4)),
            ReelInteraction(userId = "u1", reelId = "r_new", creatorId = "me", eventType = "watch_duration", watchDurationMs = 4_000L, createdAt = tsHoursAgo(3)),
            ReelInteraction(userId = "u2", reelId = "r_new", creatorId = "me", eventType = "watch_duration", watchDurationMs = 6_000L, createdAt = tsHoursAgo(2)),
            ReelInteraction(userId = "u1", reelId = "r_new", creatorId = "me", eventType = "completion", createdAt = tsHoursAgo(1)),
            ReelInteraction(userId = "u3", reelId = "r_old", creatorId = "me", eventType = "playback_start", createdAt = tsDaysAgo(18))
        )
        val visits = listOf(
            ProfileVisit(viewerId = "u1", targetUserId = "me", source = "reel", createdAt = tsDaysAgo(2)),
            ProfileVisit(viewerId = "u3", targetUserId = "me", source = "profile", createdAt = tsDaysAgo(15))
        )

        val week = RecommendationEngine.computeReelAnalyticsSummary(
            posts = listOf(recentReel, oldReel),
            interactions = events,
            profileVisits = visits,
            followersCount = 25L,
            rangeDays = 7,
            nowMillis = nowMs
        )
        assertEquals("Last 7 Days", week.rangeLabel)
        assertEquals(1, week.totalReels)
        assertEquals(2L, week.totalViews)
        assertEquals(2, week.uniqueViewers)
        assertEquals(10_000L, week.totalWatchTimeMs)
        assertEquals(5_000L, week.avgWatchDurationMs)
        assertEquals(50.0, week.completionRatePercent, 0.01)
        assertEquals(3L, week.totalSaves)
        assertEquals(1, week.profileVisits)
        assertEquals(25L, week.followersCount)

        val all = RecommendationEngine.computeReelAnalyticsSummary(
            posts = listOf(recentReel, oldReel),
            interactions = events,
            profileVisits = visits,
            followersCount = 25L,
            rangeDays = null,
            nowMillis = nowMs
        )
        assertEquals(2, all.totalReels)
        assertEquals(12L, all.totalViews)
        assertEquals(2, all.profileVisits)
    }

    @Test
    fun followEdgeId_isDeterministicAndSanitized() {
        val id1 = RecommendationEngine.followEdgeId("user:1", "user/2")
        val id2 = RecommendationEngine.followEdgeId("user:1", "user/2")
        val reverse = RecommendationEngine.followEdgeId("user/2", "user:1")
        assertEquals(id1, id2)
        assertNotEquals(id1, reverse)
        assertFalse(id1.contains(':'))
        assertFalse(id1.contains('/'))
    }
}
