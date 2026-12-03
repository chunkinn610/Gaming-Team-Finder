package com.example.gamingteamfinder.teams.lfg

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/**
 * A short "looking for group" post. Each player has at most one post,
 * stored at lfgPosts/{ownerId}. It is active until expiresAt (2 hours) or
 * until the owner ends it (status "ended"). Other players then see it greyed
 * out for about a minute before it disappears. Posts are never deleted.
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
    val createdAt: Timestamp? = null,
    /** "active", or "ended" when the owner pressed End Post. */
    val status: String = STATUS_ACTIVE
) {
    /** True when the owner ended the post with End Post. */
    val endedByOwner: Boolean
        get() = status == STATUS_ENDED

    fun isActive(now: Timestamp = Timestamp.now()): Boolean =
        !endedByOwner && expiresAt != null && expiresAt > now

    /** When this player may publish a new post (15 minutes after the post ended). */
    fun nextPostAllowedAtMillis(): Long =
        (expiresAt?.toDate()?.time ?: 0L) + COOLDOWN_MINUTES * 60_000

    companion object {
        const val COLLECTION = "lfgPosts"
        const val STATUS_ACTIVE = "active"
        const val STATUS_ENDED = "ended"

        /** How long other players still see an ended post (greyed out). */
        const val ENDED_SHOWN_SECONDS = 60L
        const val NOTE_MAX_LENGTH = 150
        val GAMES = listOf("League of Legends", "Valorant")
        val MODES = listOf("Ranked", "Casual")
        val PLAYERS_NEEDED = listOf(1L, 2L, 3L, 4L)

        /** How long a post stays up. Firestore rules allow at most 2 hours. */
        const val POST_DURATION_HOURS = 2L

        /** Wait after a post ends before a new one. Also checked by Firestore rules. */
        const val COOLDOWN_MINUTES = 15L

        fun from(doc: DocumentSnapshot): LfgPost = fromFields(
            id = doc.id,
            text = { doc.getString(it) },
            number = { doc.getLong(it) },
            // ESTIMATE: right after End Post the server time is still pending;
            // use the phone's estimate so the post shows as ended at once.
            time = { doc.getTimestamp(it, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )

        /**
         * Builds a post from field readers, filling in defaults for missing
         * fields. Used by [from], and by unit tests without Firestore.
         */
        fun fromFields(
            id: String,
            text: (String) -> String?,
            number: (String) -> Long?,
            time: (String) -> Timestamp?
        ): LfgPost = LfgPost(
            ownerId = text("ownerId") ?: id,
            displayName = text("displayName").orEmpty().ifBlank { "Player" },
            game = text("game").orEmpty(),
            gameMode = text("gameMode").orEmpty(),
            rank = text("rank").orEmpty(),
            role = text("role").orEmpty(),
            playersNeeded = number("playersNeeded") ?: 1L,
            note = text("note").orEmpty(),
            expiresAt = time("expiresAt"),
            createdAt = time("createdAt"),
            status = text("status") ?: STATUS_ACTIVE
        )
    }
}
