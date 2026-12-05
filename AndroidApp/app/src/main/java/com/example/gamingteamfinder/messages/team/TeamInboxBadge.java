package com.example.gamingteamfinder.messages.team;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

/**
 * Red number on the team inbox icon in Team Details (owner only).
 */
public final class TeamInboxBadge {

    private TeamInboxBadge() {
    }

    @NonNull
    public static ListenerRegistration listen(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull String ownerUid,
            @NonNull TextView badge
    ) {
        return TeamChatRepository.listenTeamInbox(db, teamId, ownerUid, chats -> {
            Long count = TeamUnreadCounts.ownerUnreadByTeam(chats, ownerUid).get(teamId);
            String text = TeamUnreadCounts.badgeText(count == null ? 0 : count);
            badge.setText(text);
            badge.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }
}
