package com.example.gamingteamfinder.notifications;

import android.util.Log;
import android.view.View;
import android.widget.TextView;

import com.google.firebase.firestore.ListenerRegistration;

/**
 * Keeps a badge showing the number of pending notifications:
 * friend requests to the user plus join requests for teams they own.
 */
public class NotificationBadgeCounter {

    private static final String TAG = "NotificationBadge";

    private final NotificationsRepository repository = new NotificationsRepository();
    private final TextView badge;

    private ListenerRegistration friendRequestsListener;
    private ListenerRegistration teamRequestsListener;

    private int friendRequestCount = 0;
    private int teamRequestCount = 0;

    public NotificationBadgeCounter(TextView badge) {
        this.badge = badge;
    }

    /** Starts counting for this user. Call stop() when the screen is hidden. */
    public void start(String uid) {
        stop();

        friendRequestCount = 0;
        teamRequestCount = 0;
        badge.setVisibility(View.GONE);

        if (uid == null) {
            return;
        }

        friendRequestsListener = repository.listenFriendRequests(uid, (snapshot, error) -> {
            if (error != null || snapshot == null) {
                Log.e(TAG, "Failed to count friend requests", error);
                friendRequestCount = 0;
            } else {
                int count = 0;
                for (com.google.firebase.firestore.DocumentSnapshot doc
                        : snapshot.getDocuments()) {
                    String fromUid = doc.getString("fromUid");
                    if (fromUid != null && !fromUid.isEmpty()) {
                        count++;
                    }
                }
                friendRequestCount = count;
            }
            updateBadge();
        });

        teamRequestsListener = repository.listenTeamJoinRequests(uid, (snapshot, error) -> {
            if (error != null || snapshot == null) {
                Log.e(TAG, "Failed to count team join requests", error);
                teamRequestCount = 0;
            } else {
                int count = 0;
                for (com.google.firebase.firestore.DocumentSnapshot doc
                        : snapshot.getDocuments()) {
                    if (doc.getString("teamId") != null
                            && doc.getString("requesterId") != null) {
                        count++;
                    }
                }
                teamRequestCount = count;
            }
            updateBadge();
        });
    }

    public void stop() {
        if (friendRequestsListener != null) {
            friendRequestsListener.remove();
            friendRequestsListener = null;
        }

        if (teamRequestsListener != null) {
            teamRequestsListener.remove();
            teamRequestsListener = null;
        }
    }

    private void updateBadge() {
        int total = friendRequestCount + teamRequestCount;

        if (total <= 0) {
            badge.setVisibility(View.GONE);
            return;
        }

        badge.setText(total > 99 ? "99+" : String.valueOf(total));
        badge.setVisibility(View.VISIBLE);
    }
}
