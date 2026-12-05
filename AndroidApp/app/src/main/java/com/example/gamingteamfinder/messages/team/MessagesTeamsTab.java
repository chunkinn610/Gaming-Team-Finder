package com.example.gamingteamfinder.messages.team;

import android.app.Activity;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/**
 * Friends | Teams switch on the Messages screen. The Teams tab lists the
 * team chats the player started with "Message owner". Owners read their
 * team chats in the team inbox on Team Details instead.
 */
public final class MessagesTeamsTab {

    private final Activity activity;
    private final TextView tabFriends;
    private final TextView tabTeams;
    private final View friendsList;
    private final View teamsList;
    private final LinearLayout teamsContainer;

    private ListenerRegistration listener;
    private boolean showingTeams = false;

    public MessagesTeamsTab(@NonNull Activity activity) {
        this.activity = activity;
        tabFriends = activity.findViewById(R.id.tabMessagesFriends);
        tabTeams = activity.findViewById(R.id.tabMessagesTeams);
        friendsList = activity.findViewById(R.id.friendChatsScroll);
        teamsList = activity.findViewById(R.id.teamChatsScroll);
        teamsContainer = activity.findViewById(R.id.teamChatsContainer);

        tabFriends.setOnClickListener(v -> select(false));
        tabTeams.setOnClickListener(v -> select(true));
        select(false);
    }

    public void start() {
        stop();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            showMessage("Please log in first.");
            return;
        }

        String uid = user.getUid();

        listener = TeamChatRepository.listenAskerChats(
                FirebaseFirestore.getInstance(),
                uid,
                chats -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        showChats(chats, uid);
                    }
                }
        );
    }

    public void stop() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    private void select(boolean teams) {
        showingTeams = teams;
        friendsList.setVisibility(teams ? View.GONE : View.VISIBLE);
        teamsList.setVisibility(teams ? View.VISIBLE : View.GONE);
        style(tabFriends, !teams);
        style(tabTeams, teams);
    }

    private void style(TextView tab, boolean selected) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_tab_selected);
        } else {
            tab.setBackground(null);
        }
        tab.setTextColor(ContextCompat.getColor(activity,
                selected ? R.color.gtf_on_primary : R.color.gtf_text_muted));
    }

    private void showChats(List<TeamChat> chats, String uid) {

        long unread = TeamUnreadCounts.askerUnreadTotal(chats, uid);
        tabTeams.setText(unread > 0 ? "Teams (" + TeamUnreadCounts.badgeText(unread) + ")" : "Teams");

        teamsContainer.removeAllViews();

        if (chats.isEmpty()) {
            showMessage("No team chats yet. Open a team you are not in and tap Message owner.");
            return;
        }

        for (TeamChat chat : chats) {
            teamsContainer.addView(TeamChatRow.create(
                    activity,
                    chat,
                    uid,
                    chat.teamName,
                    "Team owner",
                    v -> TeamChatLauncher.openAsAsker(
                            activity, chat.teamId, chat.teamName, chat.ownerUid, null)
            ));
        }
    }

    private void showMessage(String message) {
        teamsContainer.removeAllViews();

        TextView text = new TextView(activity);
        text.setText(message);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        text.setTextColor(ContextCompat.getColor(activity, R.color.gtf_text_muted));
        text.setGravity(Gravity.CENTER);
        text.setPadding(TeamChatRow.dp(activity, 16), TeamChatRow.dp(activity, 32),
                TeamChatRow.dp(activity, 16), 0);
        teamsContainer.addView(text);
    }
}
