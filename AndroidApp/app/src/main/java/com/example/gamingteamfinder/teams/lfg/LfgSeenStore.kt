package com.example.gamingteamfinder.teams.lfg

import android.content.Context

/**
 * Remembers on this phone when the player last opened the LFG screen,
 * so the Home badge only counts posts made after that.
 */
object LfgSeenStore {
    private const val PREFS = "lfg_seen"

    fun markSeen(context: Context, uid: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(uid, System.currentTimeMillis())
            .apply()
    }

    fun lastSeenMillis(context: Context, uid: String): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(uid, 0L)
}
