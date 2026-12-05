package com.example.gamingteamfinder.messages.team;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adds up unread team chat messages. Plain logic so it can be unit tested.
 */
public final class TeamUnreadCounts {

    private TeamUnreadCounts() {
    }

    /** Owner side: unread messages per team the player owns. */
    @NonNull
    public static Map<String, Long> ownerUnreadByTeam(
            @NonNull List<TeamChat> chats,
            @Nullable String ownerUid
    ) {
        Map<String, Long> byTeam = new HashMap<>();

        for (TeamChat chat : chats) {
            if (!chat.isOwner(ownerUid) || chat.ownerUnreadCount <= 0) {
                continue;
            }
            Long current = byTeam.get(chat.teamId);
            byTeam.put(chat.teamId, (current == null ? 0L : current) + chat.ownerUnreadCount);
        }

        return byTeam;
    }

    /** Asker side: unread replies across all teams the player asked. */
    public static long askerUnreadTotal(
            @NonNull List<TeamChat> chats,
            @Nullable String askerUid
    ) {
        long total = 0;

        for (TeamChat chat : chats) {
            if (chat.askerUid.equals(askerUid)) {
                total += Math.max(0, chat.askerUnreadCount);
            }
        }

        return total;
    }

    /** Badge text: empty when zero, "99+" above 99. */
    @NonNull
    public static String badgeText(long count) {
        if (count <= 0) {
            return "";
        }
        return count > 99 ? "99+" : String.valueOf(count);
    }
}
