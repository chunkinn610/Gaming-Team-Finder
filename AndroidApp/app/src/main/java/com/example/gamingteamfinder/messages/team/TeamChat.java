package com.example.gamingteamfinder.messages.team;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Date;
import java.util.Map;

/**
 * One "Message owner" chat: a player who is not in a team asks the
 * team owner a question. Stored at teamChats/{teamId}_{askerUid}.
 */
public final class TeamChat {

    // The asker can send this many messages in a row until the owner
    // replies (also enforced by Firestore rules)
    public static final int MAX_ASKER_STREAK = 3;

    public static final int MAX_TEXT_LENGTH = 1000;

    @NonNull public final String id;
    @NonNull public final String teamId;
    @NonNull public final String teamName;
    @NonNull public final String ownerUid;
    @NonNull public final String askerUid;
    @NonNull public final String askerName;
    @NonNull public final String lastMessage;
    @Nullable public final String lastSenderUid;
    @Nullable public final Date updatedAt;
    public final long ownerUnreadCount;
    public final long askerUnreadCount;
    public final long askerStreak;
    // "Delete chat" (only for me): messages up to this time are hidden
    @Nullable public final Date askerDeletedAt;
    @Nullable public final Date ownerDeletedAt;

    public TeamChat(
            @NonNull String id,
            @NonNull String teamId,
            @NonNull String teamName,
            @NonNull String ownerUid,
            @NonNull String askerUid,
            @NonNull String askerName,
            @NonNull String lastMessage,
            @Nullable String lastSenderUid,
            @Nullable Date updatedAt,
            long ownerUnreadCount,
            long askerUnreadCount,
            long askerStreak
    ) {
        this(id, teamId, teamName, ownerUid, askerUid, askerName, lastMessage, lastSenderUid,
                updatedAt, ownerUnreadCount, askerUnreadCount, askerStreak, null, null);
    }

    public TeamChat(
            @NonNull String id,
            @NonNull String teamId,
            @NonNull String teamName,
            @NonNull String ownerUid,
            @NonNull String askerUid,
            @NonNull String askerName,
            @NonNull String lastMessage,
            @Nullable String lastSenderUid,
            @Nullable Date updatedAt,
            long ownerUnreadCount,
            long askerUnreadCount,
            long askerStreak,
            @Nullable Date askerDeletedAt,
            @Nullable Date ownerDeletedAt
    ) {
        this.id = id;
        this.teamId = teamId;
        this.teamName = teamName;
        this.ownerUid = ownerUid;
        this.askerUid = askerUid;
        this.askerName = askerName;
        this.lastMessage = lastMessage;
        this.lastSenderUid = lastSenderUid;
        this.updatedAt = updatedAt;
        this.ownerUnreadCount = ownerUnreadCount;
        this.askerUnreadCount = askerUnreadCount;
        this.askerStreak = askerStreak;
        this.askerDeletedAt = askerDeletedAt;
        this.ownerDeletedAt = ownerDeletedAt;
    }

    public static String chatId(@NonNull String teamId, @NonNull String askerUid) {
        return teamId + "_" + askerUid;
    }

    /**
     * Builds a chat from plain Firestore field values.
     * Dates must already be converted to java.util.Date.
     * Returns null when a required field is missing.
     */
    @Nullable
    public static TeamChat fromFields(@NonNull String id, @Nullable Map<String, Object> f) {

        if (f == null) {
            return null;
        }

        String teamId = string(f.get("teamId"));
        String ownerUid = string(f.get("ownerUid"));
        String askerUid = string(f.get("askerUid"));

        if (teamId.isEmpty() || ownerUid.isEmpty() || askerUid.isEmpty()) {
            return null;
        }

        Object updated = f.get("updatedAt");

        return new TeamChat(
                id,
                teamId,
                orDefault(string(f.get("teamName")), "Team"),
                ownerUid,
                askerUid,
                orDefault(string(f.get("askerName")), "Player"),
                string(f.get("lastMessage")),
                f.get("lastSenderUid") instanceof String ? (String) f.get("lastSenderUid") : null,
                updated instanceof Date ? (Date) updated : null,
                number(f.get("ownerUnreadCount")),
                number(f.get("askerUnreadCount")),
                number(f.get("askerStreak")),
                date(f.get("askerDeletedAt")),
                date(f.get("ownerDeletedAt"))
        );
    }

    public boolean isOwner(@Nullable String uid) {
        return ownerUid.equals(uid);
    }

    /** Unread messages for this player in this chat. */
    public long unreadFor(@Nullable String uid) {
        if (ownerUid.equals(uid)) {
            return ownerUnreadCount;
        }
        if (askerUid.equals(uid)) {
            return askerUnreadCount;
        }
        return 0;
    }

    /** When this player deleted the chat on their side, or null. */
    @Nullable
    public Date deletedAtFor(@Nullable String uid) {
        if (ownerUid.equals(uid)) {
            return ownerDeletedAt;
        }
        if (askerUid.equals(uid)) {
            return askerDeletedAt;
        }
        return null;
    }

    /**
     * True when this player deleted the chat and nothing new came after,
     * so it is hidden from their Messages list.
     */
    public boolean isDeletedFor(@Nullable String uid) {
        Date deletedAt = deletedAtFor(uid);
        return deletedAt != null && (updatedAt == null || !updatedAt.after(deletedAt));
    }

    /** True when the owner has not replied to the asker's last message yet. */
    public boolean isWaitingForOwner() {
        return askerUid.equals(lastSenderUid);
    }

    /** True when this player may send another message now. */
    public boolean canSend(@Nullable String uid) {
        if (ownerUid.equals(uid)) {
            return true;
        }
        return askerUid.equals(uid) && askerStreak < MAX_ASKER_STREAK;
    }

    private static String string(Object value) {
        return value instanceof String ? ((String) value).trim() : "";
    }

    private static Date date(Object value) {
        return value instanceof Date ? (Date) value : null;
    }

    private static String orDefault(String value, String fallback) {
        return value.isEmpty() ? fallback : value;
    }

    private static long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }
}
