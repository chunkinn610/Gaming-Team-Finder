package com.example.gamingteamfinder.messages.team;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.home.MyTeamTile;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

/**
 * Team chat unread counts for Home:
 *  - owner side: a red number on each owned team tile in My Teams
 *  - Messages badge: every unread team chat message, as the asker and as
 *    the owner, because both now show in Messages > Teams. The tile number
 *    only says which owned team the owner messages are for.
 */
public final class TeamChatBadges {

    /** Total unread team chat messages (asker and owner side). */
    public interface AskerUnreadListener {
        void onAskerUnread(long count);
    }

    private final FirebaseFirestore db;
    private final AskerUnreadListener askerListener;

    private final Map<String, View> tiles = new HashMap<>();
    private Map<String, Long> ownerUnreadByTeam = new HashMap<>();
    private long ownerUnreadTotal = 0;
    private long askerUnreadTotal = 0;

    private ListenerRegistration ownerRegistration;
    private ListenerRegistration askerRegistration;

    public TeamChatBadges(
            @NonNull FirebaseFirestore db,
            @NonNull AskerUnreadListener askerListener
    ) {
        this.db = db;
        this.askerListener = askerListener;
    }

    public void start(@Nullable String uid) {
        stop();

        if (uid == null) {
            ownerUnreadByTeam = new HashMap<>();
            ownerUnreadTotal = 0;
            askerUnreadTotal = 0;
            applyTiles();
            askerListener.onAskerUnread(0);
            return;
        }

        ownerRegistration = TeamChatRepository.listenOwnerChats(db, uid, chats -> {
            ownerUnreadByTeam = TeamUnreadCounts.ownerUnreadByTeam(chats, uid);
            ownerUnreadTotal = 0;
            for (Long count : ownerUnreadByTeam.values()) {
                ownerUnreadTotal += count;
            }
            applyTiles();
            askerListener.onAskerUnread(askerUnreadTotal + ownerUnreadTotal);
        });

        askerRegistration = TeamChatRepository.listenAskerChats(db, uid, chats -> {
            askerUnreadTotal = TeamUnreadCounts.askerUnreadTotal(chats, uid);
            askerListener.onAskerUnread(askerUnreadTotal + ownerUnreadTotal);
        });
    }

    public void stop() {
        if (ownerRegistration != null) {
            ownerRegistration.remove();
            ownerRegistration = null;
        }
        if (askerRegistration != null) {
            askerRegistration.remove();
            askerRegistration = null;
        }
    }

    /** Call when My Teams is rebuilt. */
    public void clearTiles() {
        tiles.clear();
    }

    /** Remembers an owned team tile so its number stays up to date. */
    public void addOwnedTile(@NonNull String teamId, @NonNull View tile) {
        tiles.put(teamId, tile);
        applyTile(teamId, tile);
    }

    private void applyTiles() {
        for (Map.Entry<String, View> entry : tiles.entrySet()) {
            applyTile(entry.getKey(), entry.getValue());
        }
    }

    private void applyTile(String teamId, View tile) {
        Long count = ownerUnreadByTeam.get(teamId);
        MyTeamTile.setUnreadCount(tile, count == null ? 0 : (int) Math.min(count, Integer.MAX_VALUE));
    }
}
