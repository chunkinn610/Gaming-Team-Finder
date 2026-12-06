package com.example.gamingteamfinder.messages.team.group;

import android.content.Context;
import android.content.Intent;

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
        Intent intent = new Intent(context, TeamGroupChatActivity.class);
        intent.putExtra(EXTRA_TEAM_ID, teamId);
        intent.putExtra(EXTRA_TEAM_NAME, teamName);
        context.startActivity(intent);
    }
}
