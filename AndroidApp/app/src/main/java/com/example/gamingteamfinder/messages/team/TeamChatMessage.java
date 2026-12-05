package com.example.gamingteamfinder.messages.team;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Date;

/** One message in a team chat. */
public final class TeamChatMessage {

    @NonNull public final String id;
    @Nullable public final String senderUid;
    @NonNull public final String text;
    @Nullable public final Date createdAt;

    public TeamChatMessage(
            @NonNull String id,
            @Nullable String senderUid,
            @Nullable String text,
            @Nullable Date createdAt
    ) {
        this.id = id;
        this.senderUid = senderUid;
        this.text = text == null ? "" : text;
        this.createdAt = createdAt;
    }
}
