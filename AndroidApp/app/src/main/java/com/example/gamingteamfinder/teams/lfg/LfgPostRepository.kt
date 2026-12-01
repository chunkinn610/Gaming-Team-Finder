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

    /** Listens to posts that have not expired yet, soonest to expire first. */
    fun listenToActivePosts(
        onPosts: (List<LfgPost>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        db.collection(LfgPost.COLLECTION)
            .whereGreaterThan("expiresAt", Timestamp.now())
            .orderBy("expiresAt", Query.Direction.ASCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                val now = Timestamp.now()
                onPosts(
                    snapshot?.documents.orEmpty()
                        .map { LfgPost.from(it) }
                        .filter { it.isActive(now) }
                )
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
        durationHours: Long,
        note: String
    ): Task<Void?> =
        db.collection("users").document(ownerId).get()
            .continueWithTask { task ->
                val profile = task.result
                val profileGame = profile?.getString("game").orEmpty()
                // Only show rank and role when the profile is for the same game.
                val sameGame = profileGame.equals(game, ignoreCase = true)
                val expiresAt = Timestamp(
                    Date(System.currentTimeMillis() + durationHours * 60 * 60 * 1000)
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
                    "createdAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiresAt
                )
                db.collection(LfgPost.COLLECTION).document(ownerId).set(data)
            }

    fun delete(ownerId: String): Task<Void?> =
        db.collection(LfgPost.COLLECTION).document(ownerId).delete()
}
