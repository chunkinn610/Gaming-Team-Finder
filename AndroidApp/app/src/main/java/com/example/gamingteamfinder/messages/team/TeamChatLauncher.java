package com.example.gamingteamfinder.messages.team;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Entry points for "Message owner" screens. Team Details and Home use
 * these instead of building Intents by hand.
 */
public final class TeamChatLauncher {

    public static final String EXTRA_TEAM_ID = "TEAM_ID";
    public static final String EXTRA_TEAM_NAME = "TEAM_NAME";
    public static final String EXTRA_OWNER_UID = "OWNER_UID";
    public static final String EXTRA_ASKER_UID = "ASKER_UID";
    public static final String EXTRA_OTHER_NAME = "OTHER_NAME";

    private TeamChatLauncher() {
    }

    /** "Message owner" button: a player who is not in the team asks the owner. */
    public static void openAsAsker(
            @NonNull Context context,
            @NonNull String teamId,
            @Nullable String teamName,
            @NonNull String ownerUid,
            @Nullable String ownerName
    ) {
        Intent intent = new Intent(context, TeamChatActivity.class);
        intent.putExtra(EXTRA_TEAM_ID, teamId);
        intent.putExtra(EXTRA_TEAM_NAME, teamName);
        intent.putExtra(EXTRA_OWNER_UID, ownerUid);
        intent.putExtra(EXTRA_OTHER_NAME, ownerName);
        context.startActivity(intent);
    }

    /** Owner opens one asker's chat from the team inbox. */
    public static void openAsOwner(
            @NonNull Context context,
            @NonNull TeamChat chat
    ) {
        Intent intent = new Intent(context, TeamChatActivity.class);
        intent.putExtra(EXTRA_TEAM_ID, chat.teamId);
        intent.putExtra(EXTRA_TEAM_NAME, chat.teamName);
        intent.putExtra(EXTRA_OWNER_UID, chat.ownerUid);
        intent.putExtra(EXTRA_ASKER_UID, chat.askerUid);
        intent.putExtra(EXTRA_OTHER_NAME, chat.askerName);
        context.startActivity(intent);
    }

    /** Message icon at the top right of Team Details (owner only). */
    public static void openInbox(
            @NonNull Context context,
            @NonNull String teamId,
            @Nullable String teamName
    ) {
        Intent intent = new Intent(context, TeamInboxActivity.class);
        intent.putExtra(EXTRA_TEAM_ID, teamId);
        intent.putExtra(EXTRA_TEAM_NAME, teamName);
        context.startActivity(intent);
    }
}
