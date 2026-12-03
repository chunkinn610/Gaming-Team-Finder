package com.example.gamingteamfinder.teams.lfg

import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class LfgPostTest {

    private val now = Timestamp(Date(1_800_000_000_000L))

    private fun post(expiresAt: Timestamp?, status: String = LfgPost.STATUS_ACTIVE) = LfgPost(
        ownerId = "owner",
        displayName = "Player",
        game = "Valorant",
        gameMode = "Ranked",
        rank = "Gold",
        role = "Duelist",
        playersNeeded = 2L,
        note = "",
        expiresAt = expiresAt,
        status = status
    )

    private fun minutesFromNow(minutes: Long) =
        Timestamp(Date(now.toDate().time + minutes * 60_000))

    @Test
    fun postIsActiveUntilItExpires() {
        assertTrue(post(minutesFromNow(30)).isActive(now))
        assertFalse(post(minutesFromNow(-1)).isActive(now))
        assertFalse(post(null).isActive(now))
    }

    @Test
    fun endedPostIsNotActive() {
        val ended = post(minutesFromNow(30), LfgPost.STATUS_ENDED)
        assertTrue(ended.endedByOwner)
        assertFalse(ended.isActive(now))
    }

    @Test
    fun nextPostIsAllowedFifteenMinutesAfterTheEnd() {
        val expiresAt = minutesFromNow(10)
        assertEquals(
            expiresAt.toDate().time + 15 * 60_000,
            post(expiresAt).nextPostAllowedAtMillis()
        )
    }

    /** Reads a post from plain maps, the way [LfgPost.from] reads a document. */
    private fun postFrom(
        id: String,
        texts: Map<String, String> = emptyMap(),
        numbers: Map<String, Long> = emptyMap(),
        times: Map<String, Timestamp> = emptyMap()
    ) = LfgPost.fromFields(id, { texts[it] }, { numbers[it] }, { times[it] })

    @Test
    fun readsADocumentWithMissingFields() {
        val result = postFrom("uid123", texts = mapOf("displayName" to "  "))

        assertEquals("uid123", result.ownerId)
        assertEquals("Player", result.displayName)
        assertEquals("", result.game)
        assertEquals(1L, result.playersNeeded)
        assertEquals(LfgPost.STATUS_ACTIVE, result.status)
        assertNull(result.expiresAt)
        assertFalse(result.isActive(now))
    }

    @Test
    fun readsAFullDocument() {
        val expiresAt = minutesFromNow(60)
        val result = postFrom(
            "uid123",
            texts = mapOf(
                "ownerId" to "uid123",
                "displayName" to "Kien",
                "game" to "League of Legends",
                "status" to LfgPost.STATUS_ENDED
            ),
            numbers = mapOf("playersNeeded" to 3L),
            times = mapOf("expiresAt" to expiresAt)
        )

        assertEquals("Kien", result.displayName)
        assertEquals("League of Legends", result.game)
        assertEquals(3L, result.playersNeeded)
        assertEquals(expiresAt, result.expiresAt)
        assertTrue(result.endedByOwner)
        assertFalse(result.isActive(now))
    }
}
