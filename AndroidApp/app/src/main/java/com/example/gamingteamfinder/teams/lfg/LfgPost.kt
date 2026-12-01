package com.example.gamingteamfinder.teams.lfg

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/**
 * A short "looking for group" post. Each player has at most one post,
 * stored at lfgPosts/{ownerId}. It is shown until expiresAt (2 hours, or
 * earlier with End Post), then hidden. Posts are never deleted.
 */
data class LfgPost(
    val ownerId: String,
    val displayName: String,
    val game: String,
    val gameMode: String,
    val rank: String,
    val role: String,
    val playersNeeded: Long,
    val note: String,
    val expiresAt: Timestamp?,
    /** Null while the server time of a new post is still pending. */
    val createdAt: Timestamp? = null
) {
    fun isActive(now: Timestamp = Timestamp.now()): Boolean =
        expiresAt != null && expiresAt > now

    /** When this player may publish a new post (15 minutes after the post ended). */
    fun nextPostAllowedAtMillis(): Long =
        (expiresAt?.toDate()?.time ?: 0L) + COOLDOWN_MINUTES * 60_000

    companion object {
        const val COLLECTION = "lfgPosts"
        const val NOTE_MAX_LENGTH = 150
        val GAMES = listOf("League of Legends", "Valorant")
        val MODES = listOf("Ranked", "Casual")
        val PLAYERS_NEEDED = listOf(1L, 2L, 3L, 4L)

        /** How long a post stays up. Firestore rules allow at most 2 hours. */
        const val POST_DURATION_HOURS = 2L

        /** Wait after a post ends before a new one. Also checked by Firestore rules. */
        const val COOLDOWN_MINUTES = 15L

        fun from(doc: DocumentSnapshot): LfgPost = LfgPost(
            ownerId = doc.getString("ownerId") ?: doc.id,
            displayName = doc.getString("displayName").orEmpty().ifBlank { "Player" },
            game = doc.getString("game").orEmpty(),
            gameMode = doc.getString("gameMode").orEmpty(),
            rank = doc.getString("rank").orEmpty(),
            role = doc.getString("role").orEmpty(),
            playersNeeded = doc.getLong("playersNeeded") ?: 1L,
            note = doc.getString("note").orEmpty(),
            expiresAt = doc.getTimestamp("expiresAt"),
            createdAt = doc.getTimestamp("createdAt")
        )
    }
}
