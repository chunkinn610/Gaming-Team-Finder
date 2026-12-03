package com.example.gamingteamfinder.teams.lfg

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.util.Date

/** Reads and writes LFG posts (lfgPosts/{ownerId}). */
object LfgPostRepository {

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    /** Listens to posts that have not ended yet, soonest to end first. */
    fun listenToActivePosts(
        onPosts: (List<LfgPost>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection(LfgPost.COLLECTION)
            .whereGreaterThan("expiresAt", Timestamp.now())
            .orderBy("expiresAt", Query.Direction.ASCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                onPosts(snapshot?.documents.orEmpty().map { LfgPost.from(it) })
            }
    }

    /** Listens to the player's own post (null when they never posted). */
    fun listenToOwnPost(ownerId: String, onPost: (LfgPost?) -> Unit): ListenerRegistration =
        db.collection(LfgPost.COLLECTION).document(ownerId)
            .addSnapshotListener { doc, _ ->
                onPost(if (doc != null && doc.exists()) LfgPost.from(doc) else null)
            }

    /**
     * Creates the player's post, replacing their previous one.
     * Name, rank and role come from the player's profile.
     */
    fun publish(
        ownerId: String,
        game: String,
        gameMode: String,
        playersNeeded: Long,
        note: String
    ): Task<Void?> =
        db.collection("users").document(ownerId).get()
            .continueWithTask { task ->
                val profile = task.result
                val profileGame = profile?.getString("game").orEmpty()
                // Only show rank and role when the profile is for the same game.
                val sameGame = profileGame.equals(game, ignoreCase = true)
                val expiresAt = Timestamp(
                    Date(System.currentTimeMillis() + LfgPost.POST_DURATION_HOURS * 60 * 60 * 1000)
                )
                val data = hashMapOf<String, Any>(
                    "ownerId" to ownerId,
                    "displayName" to (profile?.getString("displayName") ?: "Player").take(40),
                    "game" to game,
                    "gameMode" to gameMode,
                    "rank" to (if (sameGame) profile?.getString("rank").orEmpty() else "").take(40),
                    "role" to (if (sameGame) profile?.getString("role").orEmpty() else "").take(40),
                    "playersNeeded" to playersNeeded,
                    "note" to note.trim().take(LfgPost.NOTE_MAX_LENGTH),
                    "status" to LfgPost.STATUS_ACTIVE,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiresAt
                )
                db.collection(LfgPost.COLLECTION).document(ownerId).set(data)
            }

    /**
     * Ends the player's active post now. Firestore rules require the server
     * time and status "ended", so other phones see it ended right away.
     */
    fun endPost(ownerId: String): Task<Void?> =
        db.collection(LfgPost.COLLECTION).document(ownerId)
            .update(
                "expiresAt", FieldValue.serverTimestamp(),
                "status", LfgPost.STATUS_ENDED
            )
}
