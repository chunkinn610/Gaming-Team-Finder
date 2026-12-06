package com.example.gamingteamfinder.teams;

import android.app.Activity;
import android.content.Intent;

import com.example.gamingteamfinder.teamDetails.TeamDetailsActivity;

/**
 * Keeps Team Details and the team chats from piling up on top of each other.
 *
 * When one screen opens the other, it says so in the intent. Going back the
 * same way (for example "View team" in a chat that was opened from Team
 * Details) then simply closes the current screen instead of opening another
 * copy, so Back still takes the player out in one or two taps.
 */
public final class TeamScreenLinks {

    /** Set on a chat opened from Team Details. */
    public static final String EXTRA_FROM_TEAM_DETAILS = "FROM_TEAM_DETAILS";

    /** Set on Team Details opened from a chat: CHAT_GROUP or CHAT_OWNER. */
    public static final String EXTRA_FROM_CHAT = "FROM_TEAM_CHAT";

    public static final String CHAT_GROUP = "group";
    public static final String CHAT_OWNER = "owner";

    private TeamScreenLinks() {
    }

    /**
     * "View team" in a chat: goes back when the chat was opened from that
     * team's details, otherwise opens Team Details.
     */
    public static void openTeamFromChat(Activity chat, String teamId, String chatKind) {
        Intent current = chat.getIntent();
        if (current.getBooleanExtra(EXTRA_FROM_TEAM_DETAILS, false)) {
            chat.finish();
            return;
        }
        Intent intent = new Intent(chat, TeamDetailsActivity.class);
        intent.putExtra("TEAM_ID", teamId);
        intent.putExtra(EXTRA_FROM_CHAT, chatKind);
        chat.startActivity(intent);
    }

    /**
     * Team Details: true (and closes it) when it was opened from this kind
     * of chat, so the caller should not open the chat again.
     */
    public static boolean backToChat(Activity teamDetails, String chatKind) {
        if (chatKind.equals(teamDetails.getIntent().getStringExtra(EXTRA_FROM_CHAT))) {
            teamDetails.finish();
            return true;
        }
        return false;
    }
}
