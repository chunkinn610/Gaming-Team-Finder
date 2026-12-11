package com.example.gamingteamfinder.notifications;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.gamingteamfinder.home.HomeCardText;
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

        void onDeclineAndBlock(FriendRequestCard card);
    }

    private final String requestId;
    private final String fromUid;

    private final LinearLayout root;
    private final TextView avatar;
    private final TextView nameText;
    private final TextView detailText;
    private final Button declineButton;
    private final Button viewDetailsButton;
    private final Button declineAndBlockButton;
    private String senderName;

    public FriendRequestCard(
            Context context,
            String requestId,
            String fromUid,
            Actions actions
    ) {
        this.requestId = requestId;
        this.fromUid = fromUid;

        root = NotificationCardStyle.newCard(context);

        avatar = NotificationCardStyle.newAvatar(context);
        LinearLayout text = NotificationCardStyle.addHeader(context, root, avatar);

        nameText = NotificationCardStyle.newTitle(context, "Loading...");
        text.addView(nameText);
        text.addView(NotificationCardStyle.newSubtitle(context, "sent you a friend request"));

        detailText = NotificationCardStyle.newSubtitle(context, "");
        detailText.setVisibility(View.GONE);
        text.addView(detailText);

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

        // Lets a player stop unwanted requests from someone who is not a friend
        LinearLayout blockRow = NotificationCardStyle.newButtonRow(context);
        declineAndBlockButton = NotificationCardStyle.newRowButton(
                context, "Decline & Block", false, false, false);
        declineAndBlockButton.setOnClickListener(v -> actions.onDeclineAndBlock(this));
        blockRow.addView(declineAndBlockButton);
        root.addView(blockRow);
    }

    /** Fills in the sender's info. A missing profile still shows the card. */
    public void bindSender(DocumentSnapshot userDoc) {
        String name = NotificationsRepository.displayNameOf(userDoc);
        senderName = name;
        nameText.setText(name);
        avatar.setText(HomeCardText.initials(name));

        if (userDoc == null || !userDoc.exists()) {
            detailText.setText("This player has not set up a profile yet.");
            detailText.setVisibility(View.VISIBLE);
            return;
        }

        detailText.setText(
                NotificationsRepository.valueOrNotSet(userDoc.getString("game"))
                        + " · "
                        + NotificationsRepository.valueOrNotSet(userDoc.getString("rank"))
                        + " · "
                        + NotificationsRepository.valueOrNotSet(userDoc.getString("role"))
        );
        detailText.setVisibility(View.VISIBLE);
    }

    public void setButtonsEnabled(boolean enabled) {
        declineButton.setEnabled(enabled);
        viewDetailsButton.setEnabled(enabled);
        declineAndBlockButton.setEnabled(enabled);
    }

    /** Sender's display name, or null while the profile is loading. */
    public String getSenderName() {
        return senderName;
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
