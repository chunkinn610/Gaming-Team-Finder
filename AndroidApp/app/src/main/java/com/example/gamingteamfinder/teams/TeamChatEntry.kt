package com.example.gamingteamfinder.teams

import android.app.Activity
import com.example.gamingteamfinder.messages.team.TeamChatLauncher
import com.example.gamingteamfinder.messages.team.group.TeamGroupChatLauncher

/**
 * Where Team Details opens team chats: [openOwnerChat] starts or opens
 * the chat between a player outside the team and the team owner,
 * [openGroupChat] opens the team group chat (owner and members).
 */
object TeamChatEntry {

    @JvmStatic
    fun openOwnerChat(activity: Activity, teamId: String, ownerId: String) {
        if (TeamScreenLinks.backToChat(activity, TeamScreenLinks.CHAT_OWNER)) return
        TeamChatLauncher.openAsAsker(activity, teamId, null, ownerId, null, true)
    }

    @JvmStatic
    fun openGroupChat(activity: Activity, teamId: String, teamName: String?) {
        if (TeamScreenLinks.backToChat(activity, TeamScreenLinks.CHAT_GROUP)) return
        TeamGroupChatLauncher.open(activity, teamId, teamName, true)
    }
}
