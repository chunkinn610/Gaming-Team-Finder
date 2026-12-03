package com.example.gamingteamfinder.teams.lfg

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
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

    @Test
    fun readsADocumentWithMissingFields() {
        val doc = mock(DocumentSnapshot::class.java)
        `when`(doc.id).thenReturn("uid123")
        `when`(doc.getString(anyString())).thenReturn(null)
        `when`(doc.getString("displayName")).thenReturn("  ")
        `when`(doc.getLong(anyString())).thenReturn(null)
        `when`(doc.getTimestamp(anyString(), any())).thenReturn(null)

        val result = LfgPost.from(doc)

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
        val doc = mock(DocumentSnapshot::class.java)
        `when`(doc.id).thenReturn("uid123")
        `when`(doc.getString("ownerId")).thenReturn("uid123")
        `when`(doc.getString("displayName")).thenReturn("Kien")
        `when`(doc.getString("game")).thenReturn("League of Legends")
        `when`(doc.getString("status")).thenReturn(LfgPost.STATUS_ENDED)
        `when`(doc.getLong("playersNeeded")).thenReturn(3L)
        `when`(doc.getTimestamp(anyString(), any())).thenReturn(expiresAt)

        val result = LfgPost.from(doc)

        assertEquals("Kien", result.displayName)
        assertEquals("League of Legends", result.game)
        assertEquals(3L, result.playersNeeded)
        assertTrue(result.endedByOwner)
        assertFalse(result.isActive(now))
    }
}
