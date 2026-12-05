package com.example.gamingteamfinder.friends;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.gamingteamfinder.PlayerDetailActivity;
import com.example.gamingteamfinder.messages.safety.PlayerSafetyDialogs;
import com.example.gamingteamfinder.notifications.FriendRequestCard;
import com.example.gamingteamfinder.notifications.NotificationsRepository;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Requests tab on the Friends screen. Lists pending friend requests with
 * the same cards and actions as Notifications: Decline here, or View Details
 * to accept from the player's profile. Updates in real time while started.
 */
public final class FriendRequestsSection {

    private static final String TAG = "FriendRequestsSection";

    private final Activity activity;
    private final NotificationsRepository repository = new NotificationsRepository();
    private final LinearLayout container;
    private final TextView emptyText;
    private final TextView badge;

    private ListenerRegistration listener;
    private Map<String, FriendRequestCard> cards = new LinkedHashMap<>();

    public FriendRequestsSection(
            Activity activity,
            LinearLayout container,
            TextView emptyText,
            TextView badge
    ) {
        this.activity = activity;
        this.container = container;
        this.emptyText = emptyText;
        this.badge = badge;
    }

    public void start(String uid) {
        stop();
        emptyText.setText("Loading...");
        emptyText.setVisibility(View.VISIBLE);

        listener = repository.listenFriendRequests(uid, (snapshot, error) -> {
            if (error != null || snapshot == null) {
                Log.e(TAG, "Failed to load friend requests", error);
                container.removeAllViews();
                cards.clear();
                emptyText.setText("Couldn't load friend requests. Please try again.");
                emptyText.setVisibility(View.VISIBLE);
                updateBadge(0);
                return;
            }

            Map<String, FriendRequestCard> updated = new LinkedHashMap<>();
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                String fromUid = doc.getString("fromUid");
                if (fromUid == null || fromUid.isEmpty()) {
                    continue;
                }
                FriendRequestCard card = cards.get(doc.getId());
                if (card == null) {
                    card = createCard(doc.getId(), fromUid);
                }
                updated.put(doc.getId(), card);
            }
            cards = updated;

            container.removeAllViews();
            for (FriendRequestCard card : updated.values()) {
                container.addView(card.getView());
            }

            emptyText.setText("No friend requests right now.");
            emptyText.setVisibility(updated.isEmpty() ? View.VISIBLE : View.GONE);
            updateBadge(updated.size());
        });
    }

    public void stop() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    private void updateBadge(int count) {
        badge.setText(count > 9 ? "9+" : String.valueOf(count));
        badge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    private FriendRequestCard createCard(String requestId, String fromUid) {
        FriendRequestCard card = new FriendRequestCard(activity, requestId, fromUid,
                new FriendRequestCard.Actions() {
                    @Override
                    public void onDecline(FriendRequestCard c) {
                        decline(c);
                    }

                    @Override
                    public void onViewDetails(FriendRequestCard c) {
                        Intent intent = new Intent(activity, PlayerDetailActivity.class);
                        intent.putExtra("PLAYER_UID", c.getFromUid());
                        intent.putExtra("REQUEST_ID", c.getRequestId());
                        intent.putExtra("FROM_NOTIFICATION", true);
                        activity.startActivity(intent);
                    }

                    @Override
                    public void onDeclineAndBlock(FriendRequestCard c) {
                        // Blocking also declines this pending request;
                        // the listener removes the card on its own
                        PlayerSafetyDialogs.confirmBlock(activity, c.getFromUid(),
                                c.getSenderName(), () -> { });
                    }
                });

        repository.getUser(fromUid)
                .addOnSuccessListener(card::bindSender)
                .addOnFailureListener(e -> card.bindSender(null));

        return card;
    }

    private void decline(FriendRequestCard card) {
        card.setButtonsEnabled(false);
        repository.declineFriendRequest(card.getRequestId())
                .addOnSuccessListener(unused ->
                        // The listener removes the card on its own.
                        Toast.makeText(activity, "Request declined.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> {
                    card.setButtonsEnabled(true);
                    Toast.makeText(activity, "Failed to decline request.",
                            Toast.LENGTH_SHORT).show();
                });
    }
}
