package com.example.gamingteamfinder.messages;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.ConversationActivity;

/**
 * Opens a 1-on-1 chat with another player.
 * Uses the same extras that FriendsActivity passes to ConversationActivity.
 */
public final class ChatLauncher {

    public static final String EXTRA_FRIEND_UID = "FRIEND_UID";
    public static final String EXTRA_FRIEND_NAME = "FRIEND_NAME";

    private ChatLauncher() {
    }

    public static void openChat(
            @NonNull Context context,
            @NonNull String playerUid,
            @Nullable String playerName
    ) {

        Intent intent = new Intent(context, ConversationActivity.class);
        intent.putExtra(EXTRA_FRIEND_UID, playerUid);
        intent.putExtra(EXTRA_FRIEND_NAME, playerName);
        context.startActivity(intent);
    }
}
