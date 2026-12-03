package com.example.gamingteamfinder.notifications;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.firestore.DocumentReference;

/**
 * Card for one pending request to join a team the user owns.
 * The player and team names are filled in after they load.
 */
public class TeamJoinRequestCard {

    public interface Actions {
        void onRespond(TeamJoinRequestCard card, boolean accept);

        void onViewProfile(TeamJoinRequestCard card);
    }

    private final DocumentReference requestRef;
    private final String teamId;
    private final String requesterId;

    private final LinearLayout root;
    private final TextView messageText;
    private final Button denyButton;
    private final Button profileButton;
    private final Button acceptButton;

    private String playerName = "A player";
    private String teamName = "your team";

    public TeamJoinRequestCard(
            Context context,
            DocumentReference requestRef,
            String teamId,
            String requesterId,
            Actions actions
    ) {
        this.requestRef = requestRef;
        this.teamId = teamId;
        this.requesterId = requesterId;

        root = NotificationCardStyle.newCard(context);

        messageText = new TextView(context);
        messageText.setText("Loading...");
        messageText.setTextSize(17);
        messageText.setTextColor(NotificationCardStyle.titleColor(context));
        messageText.setPadding(0, 0, 0, NotificationCardStyle.dp(context, 12));
        root.addView(messageText);

        LinearLayout buttonRow = NotificationCardStyle.newButtonRow(context);

        denyButton = NotificationCardStyle.newRowButton(
                context, "Deny", false, false, true);
        profileButton = NotificationCardStyle.newRowButton(
                context, "Profile", false, true, true);
        acceptButton = NotificationCardStyle.newRowButton(
                context, "Accept", true, true, false);

        denyButton.setOnClickListener(v -> actions.onRespond(this, false));
        acceptButton.setOnClickListener(v -> actions.onRespond(this, true));
        profileButton.setOnClickListener(v -> actions.onViewProfile(this));

        buttonRow.addView(denyButton);
        buttonRow.addView(profileButton);
        buttonRow.addView(acceptButton);
        root.addView(buttonRow);
    }

    public void setPlayerName(String name) {
        playerName = name;
        updateMessage();
    }

    public void setTeamName(String name) {
        teamName = (name == null || name.trim().isEmpty()) ? "Unnamed Team" : name;
        updateMessage();
    }

    private void updateMessage() {
        messageText.setText(playerName + " wants to join " + teamName);
    }

    public void setButtonsEnabled(boolean enabled) {
        denyButton.setEnabled(enabled);
        profileButton.setEnabled(enabled);
        acceptButton.setEnabled(enabled);
    }

    public View getView() {
        return root;
    }

    public DocumentReference getRequestRef() {
        return requestRef;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getRequesterId() {
        return requesterId;
    }
}
