package com.example.gamingteamfinder.teams.lfg

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

/**
 * Counts active LFG posts by other players that were posted after this
 * player last opened the LFG screen. Used for the red badge on Home.
 */
class LfgBadgeCounter(private val context: Context) {

    fun interface Listener {
        fun onCount(count: Int)
    }

    private var registration: ListenerRegistration? = null

    fun start(listener: Listener) {
        stop()
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            listener.onCount(0)
            return
        }
        registration = LfgPostRepository.listenToRecentPosts(
            onPosts = { posts ->
                val lastSeen = LfgSeenStore.lastSeenMillis(context, uid)
                val count = posts.count { post ->
                    val created = post.createdAt?.toDate()?.time ?: 0L
                    post.ownerId != uid && post.isActive() && created > lastSeen
                }
                listener.onCount(count)
            },
            onError = { listener.onCount(0) }
        )
    }

    fun stop() {
        registration?.remove()
        registration = null
    }
}
