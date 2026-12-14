package com.example.gamingteamfinder.messages.team;

import androidx.annotation.Nullable;

import java.util.Date;

/**
 * Decides when the Message owner chat screen should save "read".
 *
 * A write is needed only when this player has unread messages, and only
 * once for each chat update (each new message moves updatedAt). So the
 * same unread state is never written twice, and a write that failed is
 * not retried on every snapshot (that could loop), only when a new
 * message arrives. Plain logic so it can be unit tested.
 */
public final class TeamChatReadMarker {

    private boolean marked = false;
    @Nullable
    private Date markedUpdate;

    /** @return true when a read write is needed for this chat state */
    public boolean shouldMark(@Nullable TeamChat chat, @Nullable String uid) {
        if (chat == null || uid == null || chat.unreadFor(uid) <= 0) {
            return false;
        }
        if (marked && same(markedUpdate, chat.updatedAt)) {
            return false;
        }
        marked = true;
        markedUpdate = chat.updatedAt;
        return true;
    }

    private static boolean same(@Nullable Date a, @Nullable Date b) {
        return a == null ? b == null : a.equals(b);
    }
}
