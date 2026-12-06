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
        TeamChatLauncher.openAsAsker(activity, teamId, null, ownerId, null)
    }

    @JvmStatic
    fun openGroupChat(activity: Activity, teamId: String, teamName: String?) {
        TeamGroupChatLauncher.open(activity, teamId, teamName)
    }
}
