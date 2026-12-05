package com.example.gamingteamfinder.teams

import android.app.Activity
import com.example.gamingteamfinder.messages.team.TeamChatLauncher

/**
 * Where Team Details opens the team chat: [openOwnerChat] starts or opens
 * the chat between the viewer and the team owner, [openTeamInbox] shows
 * the owner every chat that came from this team.
 */
object TeamChatEntry {

    @JvmStatic
    fun openOwnerChat(activity: Activity, teamId: String, ownerId: String) {
        TeamChatLauncher.openAsAsker(activity, teamId, null, ownerId, null)
    }

    @JvmStatic
    fun openTeamInbox(activity: Activity, teamId: String) {
        TeamChatLauncher.openInbox(activity, teamId, null)
    }
}
