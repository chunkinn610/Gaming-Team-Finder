package com.example.gamingteamfinder.teams

import android.app.Activity
import android.widget.Toast

/**
 * Where Team Details opens the team chat. The Messages area fills these in
 * when the team chat screens exist: [openOwnerChat] starts or opens the chat
 * between the viewer and the team owner, [openTeamInbox] shows the owner
 * every chat that came from this team. Until then they show a short notice.
 */
object TeamChatEntry {

    @JvmStatic
    fun openOwnerChat(activity: Activity, teamId: String, ownerId: String) {
        Toast.makeText(activity, "Team chat is coming soon", Toast.LENGTH_SHORT).show()
    }

    @JvmStatic
    fun openTeamInbox(activity: Activity, teamId: String) {
        Toast.makeText(activity, "Team inbox is coming soon", Toast.LENGTH_SHORT).show()
    }
}
