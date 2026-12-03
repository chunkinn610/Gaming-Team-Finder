package com.example.gamingteamfinder.notifications;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.firestore.DocumentSnapshot;

/**
 * Card for one pending friend request.
 * It is shown right away with placeholder text, then filled in
 * once the sender's profile has loaded.
 */
public class FriendRequestCard {

    public interface Actions {
        void onDecline(FriendRequestCard card);

        void onViewDetails(FriendRequestCard card);
    }

    private final String requestId;
    private final String fromUid;

    private final LinearLayout root;
    private final TextView nameText;
    private final TextView gameText;
    private final TextView rankRoleText;
    private final Button declineButton;
    private final Button viewDetailsButton;

    public FriendRequestCard(
            Context context,
            String requestId,
            String fromUid,
            Actions actions
    ) {
        this.requestId = requestId;
        this.fromUid = fromUid;

        root = NotificationCardStyle.newCard(context);

        nameText = new TextView(context);
        nameText.setText("Loading...");
        nameText.setTextSize(20);
        nameText.setTypeface(null, Typeface.BOLD);
        nameText.setTextColor(NotificationCardStyle.titleColor(context));
        root.addView(nameText);

        TextView requestText = new TextView(context);
        requestText.setText("sent you a friend request");
        requestText.setTextSize(14);
        requestText.setTextColor(NotificationCardStyle.subtitleColor(context));
        requestText.setPadding(0, NotificationCardStyle.dp(context, 4),
                0, NotificationCardStyle.dp(context, 12));
        root.addView(requestText);

        gameText = new TextView(context);
        gameText.setTextSize(16);
        gameText.setTypeface(null, Typeface.BOLD);
        gameText.setVisibility(View.GONE);
        root.addView(gameText);

        rankRoleText = new TextView(context);
        rankRoleText.setTextSize(14);
        rankRoleText.setPadding(0, NotificationCardStyle.dp(context, 4),
                0, NotificationCardStyle.dp(context, 16));
        rankRoleText.setVisibility(View.GONE);
        root.addView(rankRoleText);

        LinearLayout buttonRow = NotificationCardStyle.newButtonRow(context);

        declineButton = NotificationCardStyle.newRowButton(
                context, "Decline", false, false, true);
        viewDetailsButton = NotificationCardStyle.newRowButton(
                context, "View Details", true, true, false);

        declineButton.setOnClickListener(v -> actions.onDecline(this));
        viewDetailsButton.setOnClickListener(v -> actions.onViewDetails(this));

        buttonRow.addView(declineButton);
        buttonRow.addView(viewDetailsButton);
        root.addView(buttonRow);
    }

    /** Fills in the sender's info. A missing profile still shows the card. */
    public void bindSender(DocumentSnapshot userDoc) {
        nameText.setText(NotificationsRepository.displayNameOf(userDoc));

        if (userDoc == null || !userDoc.exists()) {
            gameText.setText("This player has not set up a profile yet.");
            gameText.setTypeface(null, Typeface.NORMAL);
            gameText.setVisibility(View.VISIBLE);
            rankRoleText.setVisibility(View.GONE);
            return;
        }

        gameText.setText(NotificationsRepository.valueOrNotSet(
                userDoc.getString("game")));

        rankRoleText.setText(
                NotificationsRepository.valueOrNotSet(userDoc.getString("rank"))
                        + " · "
                        + NotificationsRepository.valueOrNotSet(userDoc.getString("role"))
        );

        gameText.setVisibility(View.VISIBLE);
        rankRoleText.setVisibility(View.VISIBLE);
    }

    public void setButtonsEnabled(boolean enabled) {
        declineButton.setEnabled(enabled);
        viewDetailsButton.setEnabled(enabled);
    }

    public View getView() {
        return root;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getFromUid() {
        return fromUid;
    }
}
