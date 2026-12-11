package com.example.gamingteamfinder.messages;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

import java.util.Date;

/**
 * "Delete chat" only for me: each player has their own deletedAt time in
 * the chat document (user1DeletedAt / user2DeletedAt for friend chats,
 * askerDeletedAt / ownerDeletedAt for Message owner chats). Messages sent
 * before it are hidden on that player's side; the other player still sees
 * everything. Nothing is removed from Firestore.
 */
public final class ChatDeletion {

    private ChatDeletion() {
    }

    /** Field name of a side's deletedAt, for example "user1DeletedAt". */
    @NonNull
    public static String field(@NonNull String side) {
        return side + "DeletedAt";
    }

    /**
     * The later of two "show messages from" times (for example when the
     * friendship started and when I deleted the chat). Null means no limit.
     */
    @Nullable
    public static Date later(@Nullable Date a, @Nullable Date b) {
        if (a == null) return b;
        if (b == null) return a;
        return b.after(a) ? b : a;
    }

    @Nullable
    public static Timestamp later(@Nullable Timestamp a, @Nullable Timestamp b) {
        if (a == null) return b;
        if (b == null) return a;
        return b.compareTo(a) > 0 ? b : a;
    }

    /**
     * True when a message (or the chat's last update) was sent before I
     * deleted the chat, so it is hidden. A missing time is never hidden.
     */
    public static boolean isDeleted(@Nullable Date time, @Nullable Date deletedAt) {
        return time != null && deletedAt != null && !time.after(deletedAt);
    }
}
