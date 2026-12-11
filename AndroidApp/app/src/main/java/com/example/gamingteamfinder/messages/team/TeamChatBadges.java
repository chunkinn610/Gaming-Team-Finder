package com.example.gamingteamfinder.messages.team;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.home.MyTeamTile;
import com.example.gamingteamfinder.messages.team.group.TeamGroupWatchers;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Team chat unread counts for Home:
 *  - a red number on each team tile in My Teams: unread team group chat
 *    messages, plus (teams you own) unread Message owner messages from
 *    players outside the team
 *  - Messages badge: every unread team message, which all show in
 *    Messages > Teams: group chats plus Message owner chats (as the
 *    player who asked and as the owner)
 */
public final class TeamChatBadges {

    /** Total unread team messages for the Messages badge. */
    public interface AskerUnreadListener {
        void onAskerUnread(long count);
    }

    private final FirebaseFirestore db;
    private final AskerUnreadListener askerListener;
    private final TeamGroupWatchers groupWatchers;

    private final Map<String, View> tiles = new HashMap<>();
    private Map<String, Long> ownerUnreadByTeam = new HashMap<>();
    private long ownerUnreadTotal = 0;
    private long askerUnreadTotal = 0;

    private ListenerRegistration ownerRegistration;
    private ListenerRegistration askerRegistration;
    private ListenerRegistration teamsRegistration;

    public TeamChatBadges(
            @NonNull FirebaseFirestore db,
            @NonNull AskerUnreadListener askerListener
    ) {
        this.db = db;
        this.askerListener = askerListener;
        this.groupWatchers = new TeamGroupWatchers(db, () -> {
            applyTiles();
            notifyTotal();
        });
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
            notifyTotal();
        });

        askerRegistration = TeamChatRepository.listenAskerChats(db, uid, chats -> {
            askerUnreadTotal = TeamUnreadCounts.askerUnreadTotal(chats, uid);
            notifyTotal();
        });

        // Group chats of every team the player is in
        teamsRegistration = db.collection("teams")
                .whereArrayContains("memberIds", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        return;
                    }
                    List<String> teamIds = new ArrayList<>();
                    if (snapshot != null) {
                        for (DocumentSnapshot document : snapshot.getDocuments()) {
                            teamIds.add(document.getId());
                        }
                    }
                    groupWatchers.sync(uid, teamIds);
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
        if (teamsRegistration != null) {
            teamsRegistration.remove();
            teamsRegistration = null;
        }
        groupWatchers.stop();
    }

    private void notifyTotal() {
        askerListener.onAskerUnread(askerUnreadTotal + ownerUnreadTotal + groupWatchers.totalUnread());
    }

    /** Call when My Teams is rebuilt. */
    public void clearTiles() {
        tiles.clear();
    }

    /** Remembers a team tile so its number stays up to date. */
    public void addTeamTile(@NonNull String teamId, @NonNull View tile) {
        tiles.put(teamId, tile);
        applyTile(teamId, tile);
    }

    private void applyTiles() {
        for (Map.Entry<String, View> entry : tiles.entrySet()) {
            applyTile(entry.getKey(), entry.getValue());
        }
    }

    private void applyTile(String teamId, View tile) {
        Long outside = ownerUnreadByTeam.get(teamId);
        long count = groupWatchers.unread(teamId) + (outside == null ? 0 : outside);
        MyTeamTile.setUnreadCount(tile, (int) Math.min(count, Integer.MAX_VALUE));
    }
}
