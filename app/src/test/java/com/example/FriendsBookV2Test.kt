package com.example

import com.example.data.FriendsBookValidators
import com.example.data.Post
import com.example.data.Story
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class FriendsBookV2Test {

    @Test
    fun safeHttpsUrlAllowsOnlyHttps() {
        assertTrue(FriendsBookValidators.isSafeHttpsUrl("https://friendsbook.app/profile"))
        assertTrue(FriendsBookValidators.isSafeHttpsUrl("https://example.com/path?a=1"))
        assertFalse(FriendsBookValidators.isSafeHttpsUrl("http://insecure.example.com"))
        assertFalse(FriendsBookValidators.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(FriendsBookValidators.isSafeHttpsUrl("data:text/html,hi"))
        assertFalse(FriendsBookValidators.isSafeHttpsUrl(""))
        assertFalse(FriendsBookValidators.isSafeHttpsUrl("https://bad url.com"))
    }

    @Test
    fun storyExpirationEnforces24HourTtlAndArchiveFlag() {
        val nowMs = 1_700_000_000_000L
        val oneHourAgo = Timestamp(Date(nowMs - 3_600_000L))
        val twentyFiveHoursAgo = Timestamp(Date(nowMs - FriendsBookValidators.STORY_TTL_MS - 3_600_000L))

        val active = Story(id = "s1", archived = false, createdAt = oneHourAgo)
        val archived = Story(id = "s2", archived = true, createdAt = oneHourAgo)
        val expired = Story(id = "s3", archived = false, createdAt = twentyFiveHoursAgo)
        val pendingTimestamp = Story(id = "s4", archived = false, createdAt = null)

        assertTrue(FriendsBookValidators.isStoryActive(active, nowMillis = nowMs))
        assertFalse(FriendsBookValidators.isStoryActive(archived, nowMillis = nowMs))
        assertFalse(FriendsBookValidators.isStoryActive(expired, nowMillis = nowMs))
        assertTrue(FriendsBookValidators.isStoryActive(pendingTimestamp, nowMillis = nowMs))
    }

    @Test
    fun extractMentionsFindsUniqueLowercaseHandles() {
        val mentions = FriendsBookValidators.extractMentions(
            "Shot with @Alex_Studio and @maya.photo! Thanks again @alex_studio #sunset"
        )
        assertEquals(listOf("alex_studio", "maya.photo"), mentions)
    }

    @Test
    fun computeAnalyticsFiltersByDateWindowAndComputesRates() {
        val nowMs = 1_700_000_000_000L
        val recentPost = Post(
            id = "p1",
            mediaType = "photo",
            likesCount = 20,
            commentsCount = 5,
            viewsCount = 100,
            sharesCount = 5,
            createdAt = Timestamp(Date(nowMs - 2L * 86_400_000L))
        )
        val olderReel = Post(
            id = "p2",
            mediaType = "reel",
            likesCount = 40,
            commentsCount = 10,
            viewsCount = 200,
            sharesCount = 10,
            createdAt = Timestamp(Date(nowMs - 20L * 86_400_000L))
        )

        val allTime = FriendsBookValidators.computeAnalytics(
            posts = listOf(recentPost, olderReel),
            followersCount = 500L,
            rangeDays = null,
            nowMillis = nowMs
        )
        assertEquals(1, allTime.totalPosts)
        assertEquals(1, allTime.totalReels)
        assertEquals(60L, allTime.totalLikes)
        assertEquals(15L, allTime.totalComments)
        assertEquals(300L, allTime.totalViews)
        assertEquals(15L, allTime.totalShares)
        assertEquals(30.0, allTime.engagementRatePercent, 0.01)

        val sevenDays = FriendsBookValidators.computeAnalytics(
            posts = listOf(recentPost, olderReel),
            followersCount = 500L,
            rangeDays = 7,
            nowMillis = nowMs
        )
        assertEquals(1, sevenDays.totalPosts)
        assertEquals(0, sevenDays.totalReels)
        assertEquals(20L, sevenDays.totalLikes)
        assertEquals(100L, sevenDays.totalViews)
    }
}
