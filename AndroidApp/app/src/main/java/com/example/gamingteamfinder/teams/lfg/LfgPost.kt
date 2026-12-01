package com.example.gamingteamfinder.teams.lfg

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/**
 * A short "looking for group" post. Each player has at most one post,
 * stored at lfgPosts/{ownerId}, and it disappears after expiresAt.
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
    val expiresAt: Timestamp?
) {
    fun isActive(now: Timestamp = Timestamp.now()): Boolean =
        expiresAt != null && expiresAt > now

    companion object {
        const val COLLECTION = "lfgPosts"
        const val NOTE_MAX_LENGTH = 150
        val GAMES = listOf("League of Legends", "Valorant")
        val MODES = listOf("Ranked", "Casual")
        val PLAYERS_NEEDED = listOf(1L, 2L, 3L, 4L)

        /** How long a post stays up, in hours. Firestore rules allow at most 6. */
        val DURATIONS_HOURS = listOf(1L, 2L, 3L, 6L)

        fun from(doc: DocumentSnapshot): LfgPost = LfgPost(
            ownerId = doc.getString("ownerId") ?: doc.id,
            displayName = doc.getString("displayName").orEmpty().ifBlank { "Player" },
            game = doc.getString("game").orEmpty(),
            gameMode = doc.getString("gameMode").orEmpty(),
            rank = doc.getString("rank").orEmpty(),
            role = doc.getString("role").orEmpty(),
            playersNeeded = doc.getLong("playersNeeded") ?: 1L,
            note = doc.getString("note").orEmpty(),
            expiresAt = doc.getTimestamp("expiresAt")
        )
    }
}
