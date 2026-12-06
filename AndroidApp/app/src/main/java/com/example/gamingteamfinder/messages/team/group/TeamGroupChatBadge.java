package com.example.gamingteamfinder.messages.team.group;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.gamingteamfinder.messages.team.TeamUnreadCounts;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Red number on the team chat icon in Team Details (owner and members).
 */
public final class TeamGroupChatBadge {

    private TeamGroupChatBadge() {
    }

    /** Call stop() on the result when the screen stops. */
    @NonNull
    public static TeamGroupUnreadWatcher listen(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull String uid,
            @NonNull TextView badge
    ) {
        return new TeamGroupUnreadWatcher(db, teamId, uid, watcher -> {
            String text = TeamUnreadCounts.badgeText(watcher.unread());
            badge.setText(text);
            badge.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }
}
