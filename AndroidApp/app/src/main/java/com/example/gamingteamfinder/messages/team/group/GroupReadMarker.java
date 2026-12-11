package com.example.gamingteamfinder.messages.team.group;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.messages.team.TeamChatMessage;

import java.util.Date;
import java.util.List;

/**
 * Decides when the group chat screen should save "read up to now".
 * It only asks for a write when another player sent a message that is newer
 * than both the saved read time and the last time this screen asked to mark.
 * Plain logic so it can be unit tested.
 */
public final class GroupReadMarker {

    @Nullable
    private Date markedUpTo;

    /**
     * @param lastReadLoaded false until the saved read time has been loaded once
     * @param lastReadAt     the saved read time, or null if the player never opened the chat
     * @return true when a read write is needed now
     */
    public boolean shouldMark(
            @NonNull List<TeamChatMessage> messages,
            @Nullable String myUid,
            boolean lastReadLoaded,
            @Nullable Date lastReadAt
    ) {
        if (!lastReadLoaded) {
            return false;
        }

        Date newest = newestFromOthers(messages, myUid);
        if (newest == null) {
            return false;
        }
        if (lastReadAt != null && !newest.after(lastReadAt)) {
            return false;
        }
        if (markedUpTo != null && !newest.after(markedUpTo)) {
            return false;
        }

        markedUpTo = newest;
        return true;
    }

    /** Newest server time of a message sent by someone else, or null. */
    @Nullable
    static Date newestFromOthers(@NonNull List<TeamChatMessage> messages, @Nullable String myUid) {
        Date newest = null;
        for (TeamChatMessage message : messages) {
            if (message.createdAt == null
                    || (myUid != null && myUid.equals(message.senderUid))) {
                continue;
            }
            if (newest == null || message.createdAt.after(newest)) {
                newest = message.createdAt;
            }
        }
        return newest;
    }
}
