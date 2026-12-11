package com.example.gamingteamfinder.messages.team.group;

import android.content.Context;
import android.content.Intent;

import com.example.gamingteamfinder.teams.TeamScreenLinks;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Opens a team group chat. */
public final class TeamGroupChatLauncher {

    public static final String EXTRA_TEAM_ID = "TEAM_ID";
    public static final String EXTRA_TEAM_NAME = "TEAM_NAME";

    private TeamGroupChatLauncher() {
    }

    public static void open(
            @NonNull Context context,
            @NonNull String teamId,
            @Nullable String teamName
    ) {
        open(context, teamId, teamName, false);
    }

    /** Same, telling the chat whether Team Details opened it (see TeamScreenLinks). */
    public static void open(
            @NonNull Context context,
            @NonNull String teamId,
            @Nullable String teamName,
            boolean fromTeamDetails
    ) {
        Intent intent = new Intent(context, TeamGroupChatActivity.class);
        intent.putExtra(EXTRA_TEAM_ID, teamId);
        intent.putExtra(EXTRA_TEAM_NAME, teamName);
        intent.putExtra(TeamScreenLinks.EXTRA_FROM_TEAM_DETAILS, fromTeamDetails);
        context.startActivity(intent);
    }
}
