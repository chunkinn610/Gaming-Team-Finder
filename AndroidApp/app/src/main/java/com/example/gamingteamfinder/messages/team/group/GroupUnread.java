package com.example.gamingteamfinder.messages.team.group;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.messages.team.TeamChatMessage;

import java.util.Date;
import java.util.List;

/**
 * Counts unread team group chat messages. Plain logic so it can be unit tested.
 */
public final class GroupUnread {

    private GroupUnread() {
    }

    /**
     * Messages from other players sent after lastReadAt. A player who never
     * opened the chat (lastReadAt null) has every message from others unread.
     * Messages still waiting for their server time are not counted yet.
     */
    public static long count(
            @NonNull List<TeamChatMessage> messages,
            @Nullable String myUid,
            @Nullable Date lastReadAt
    ) {
        long unread = 0;

        for (TeamChatMessage message : messages) {
            if (message.createdAt == null
                    || (myUid != null && myUid.equals(message.senderUid))) {
                continue;
            }
            if (lastReadAt == null || message.createdAt.after(lastReadAt)) {
                unread++;
            }
        }

        return unread;
    }

    /** Newest message in the list (by time), or null when there is none. */
    @Nullable
    public static TeamChatMessage latest(@NonNull List<TeamChatMessage> messages) {
        TeamChatMessage latest = null;

        for (TeamChatMessage message : messages) {
            if (latest == null) {
                latest = message;
            } else if (message.createdAt == null) {
                // Just sent, server time not back yet: it is the newest
                latest = message;
            } else if (latest.createdAt != null && message.createdAt.after(latest.createdAt)) {
                latest = message;
            }
        }

        return latest;
    }
}
