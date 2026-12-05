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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Friends | Teams switch on the Messages screen. The Teams tab shows
 * every team chat of the player in one list, newest first:
 *  - players who asked about a team you own ("Your team · <team>")
 *  - team owners you messaged ("Owner of <team>")
 * The team inbox on Team Details still shows the owner's chats too.
 */
public final class MessagesTeamsTab {

    private final Activity activity;
    private final TextView tabFriends;
    private final TextView tabTeams;
    private final View friendsList;
    private final View teamsList;
    private final LinearLayout teamsContainer;

    private ListenerRegistration askerListener;
    private ListenerRegistration ownerListener;

    private List<TeamChat> askerChats = new ArrayList<>();
    private List<TeamChat> ownerChats = new ArrayList<>();
    private boolean askerLoaded = false;
    private boolean ownerLoaded = false;
    private final Map<String, String> ownerNames = new HashMap<>();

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
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        askerLoaded = false;
        ownerLoaded = false;

        askerListener = TeamChatRepository.listenAskerChats(db, uid, chats -> {
            askerChats = chats;
            askerLoaded = true;
            render(uid);
        });

        ownerListener = TeamChatRepository.listenOwnerChats(db, uid, chats -> {
            ownerChats = chats;
            ownerLoaded = true;
            render(uid);
        });
    }

    public void stop() {
        if (askerListener != null) {
            askerListener.remove();
            askerListener = null;
        }
        if (ownerListener != null) {
            ownerListener.remove();
            ownerListener = null;
        }
    }

    private void select(boolean teams) {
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

    private void render(String uid) {

        if (activity.isFinishing() || activity.isDestroyed()
                || !askerLoaded || !ownerLoaded) {
            return;
        }

        long unread = TeamUnreadCounts.askerUnreadTotal(askerChats, uid);
        for (Long count : TeamUnreadCounts.ownerUnreadByTeam(ownerChats, uid).values()) {
            unread += count;
        }
        tabTeams.setText(unread > 0 ? "Teams (" + TeamUnreadCounts.badgeText(unread) + ")" : "Teams");

        teamsContainer.removeAllViews();

        if (askerChats.isEmpty() && ownerChats.isEmpty()) {
            showMessage("No team chats yet. Players who message your team show up here, "
                    + "and so do teams you message with Message owner.");
            return;
        }

        // One list, newest first: chats about your teams and chats you started
        List<TeamChat> all = new ArrayList<>(ownerChats);
        all.addAll(askerChats);
        Collections.sort(all, (a, b) -> {
            if (a.updatedAt == null && b.updatedAt == null) return 0;
            if (a.updatedAt == null) return 1;
            if (b.updatedAt == null) return -1;
            return b.updatedAt.compareTo(a.updatedAt);
        });

        for (TeamChat chat : all) {
            if (chat.isOwner(uid)) {
                // Someone asked about your team
                teamsContainer.addView(TeamChatRow.create(
                        activity, chat, uid,
                        chat.askerName,
                        "Your team · " + chat.teamName,
                        v -> TeamChatLauncher.openAsOwner(activity, chat)
                ));
            } else {
                // You asked this team's owner
                String ownerName = ownerName(chat.ownerUid, uid);
                teamsContainer.addView(TeamChatRow.create(
                        activity, chat, uid,
                        ownerName,
                        "Owner of " + chat.teamName,
                        v -> TeamChatLauncher.openAsAsker(
                                activity, chat.teamId, chat.teamName, chat.ownerUid, ownerName)
                ));
            }
        }
    }

    // Owner names are not stored in the chat, so load them once
    private String ownerName(String ownerUid, String uid) {
        String name = ownerNames.get(ownerUid);
        if (name != null) {
            return name;
        }
        ownerNames.put(ownerUid, "Team owner");
        FirebaseFirestore.getInstance().collection("users").document(ownerUid).get()
                .addOnSuccessListener(document -> {
                    String loaded = document.getString("displayName");
                    if (loaded != null && !loaded.trim().isEmpty()) {
                        ownerNames.put(ownerUid, loaded.trim());
                        render(uid);
                    }
                });
        return "Team owner";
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
