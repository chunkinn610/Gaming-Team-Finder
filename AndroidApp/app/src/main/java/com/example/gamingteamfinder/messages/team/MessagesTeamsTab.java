package com.example.gamingteamfinder.messages.team;

import android.app.Activity;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.messages.team.group.TeamGroupChatLauncher;
import com.example.gamingteamfinder.messages.team.group.TeamGroupUnreadWatcher;
import com.example.gamingteamfinder.messages.team.group.TeamGroupWatchers;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Friends | Teams switch on the Messages screen. The Teams tab has three
 * sections, each newest first (empty ones are hidden):
 *  - "Team chats": one group chat for every team you are in
 *  - "Team owners you messaged" (Message owner, as the player who asked)
 *  - "Messages from players outside your team" (Message owner, as owner)
 * Private chats with players go through the Friends tab.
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
    private ListenerRegistration teamsListener;
    private final TeamGroupWatchers groupWatchers;

    private List<TeamChat> askerChats = new ArrayList<>();
    private List<TeamChat> ownerChats = new ArrayList<>();
    private boolean askerLoaded = false;
    private boolean ownerLoaded = false;
    private boolean teamsLoaded = false;
    @Nullable private String currentUid;
    /** Teams the player is in: id to name, and which ones they own. */
    private final Map<String, String> teamNames = new LinkedHashMap<>();
    private final Set<String> ownedTeams = new HashSet<>();
    private final Map<String, String> ownerNames = new HashMap<>();

    public MessagesTeamsTab(@NonNull Activity activity) {
        this.activity = activity;
        tabFriends = activity.findViewById(R.id.tabMessagesFriends);
        tabTeams = activity.findViewById(R.id.tabMessagesTeams);
        friendsList = activity.findViewById(R.id.friendChatsScroll);
        teamsList = activity.findViewById(R.id.teamChatsScroll);
        teamsContainer = activity.findViewById(R.id.teamChatsContainer);

        groupWatchers = new TeamGroupWatchers(FirebaseFirestore.getInstance(), () -> {
            if (currentUid != null) {
                render(currentUid);
            }
        });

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
        teamsLoaded = false;
        currentUid = uid;

        teamsListener = db.collection("teams")
                .whereArrayContains("memberIds", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        return;
                    }
                    teamNames.clear();
                    ownedTeams.clear();
                    if (snapshot != null) {
                        for (DocumentSnapshot document : snapshot.getDocuments()) {
                            String name = document.getString("teamName");
                            teamNames.put(document.getId(),
                                    name == null || name.trim().isEmpty() ? "Team" : name.trim());
                            if (uid.equals(document.getString("ownerId"))) {
                                ownedTeams.add(document.getId());
                            }
                        }
                    }
                    teamsLoaded = true;
                    groupWatchers.sync(uid, teamNames.keySet());
                    render(uid);
                });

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
        if (teamsListener != null) {
            teamsListener.remove();
            teamsListener = null;
        }
        groupWatchers.stop();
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

    /** One row in the Teams tab with the time it sorts by. */
    private static final class Entry {
        final Date time;
        final View view;

        Entry(@Nullable Date time, View view) {
            this.time = time;
            this.view = view;
        }
    }

    private void render(String uid) {

        if (activity.isFinishing() || activity.isDestroyed()
                || !askerLoaded || !ownerLoaded || !teamsLoaded) {
            return;
        }

        long unread = TeamUnreadCounts.askerUnreadTotal(askerChats, uid)
                + groupWatchers.totalUnread();
        for (Long count : TeamUnreadCounts.ownerUnreadByTeam(ownerChats, uid).values()) {
            unread += count;
        }
        tabTeams.setText(unread > 0 ? "Teams (" + TeamUnreadCounts.badgeText(unread) + ")" : "Teams");

        teamsContainer.removeAllViews();

        if (teamNames.isEmpty() && askerChats.isEmpty() && ownerChats.isEmpty()) {
            showMessage("No team chats yet. Join or create a team to chat with your team here. "
                    + "Teams you message with Message owner show up here too.");
            return;
        }

        // Team chats: one group chat per team you are in
        List<Entry> groups = new ArrayList<>();
        for (Map.Entry<String, String> team : teamNames.entrySet()) {
            groups.add(groupRow(team.getKey(), team.getValue(), uid));
        }
        addSection("Team chats", groups);

        // Owners you asked with Message owner
        List<Entry> asked = new ArrayList<>();
        for (TeamChat chat : askerChats) {
            // Deleted on my side and nothing new since: hidden
            if (chat.isDeletedFor(uid)) {
                continue;
            }
            String ownerName = ownerName(chat.ownerUid, uid);
            asked.add(new Entry(chat.updatedAt, TeamChatRow.create(
                    activity, chat, uid,
                    ownerName,
                    "Owner of " + chat.teamName,
                    v -> TeamChatLauncher.openAsAsker(
                            activity, chat.teamId, chat.teamName, chat.ownerUid, ownerName)
            )));
        }
        addSection("Team owners you messaged", asked);

        // Players outside your team who used Message owner on your team
        List<Entry> outside = new ArrayList<>();
        for (TeamChat chat : ownerChats) {
            if (chat.isOwner(uid) && !chat.isDeletedFor(uid)) {
                outside.add(new Entry(chat.updatedAt, TeamChatRow.create(
                        activity, chat, uid,
                        chat.askerName,
                        "Your team · " + chat.teamName,
                        v -> TeamChatLauncher.openAsOwner(activity, chat)
                )));
            }
        }
        addSection("Messages from players outside your team", outside);
    }

    /** A small title and its rows, newest first. Empty sections are hidden. */
    private void addSection(String title, List<Entry> entries) {
        if (entries.isEmpty()) {
            return;
        }

        Collections.sort(entries, (a, b) -> {
            if (a.time == null && b.time == null) return 0;
            if (a.time == null) return 1;
            if (b.time == null) return -1;
            return b.time.compareTo(a.time);
        });

        TextView header = new TextView(activity);
        header.setText(title);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextColor(ContextCompat.getColor(activity, R.color.gtf_text_muted));
        int top = teamsContainer.getChildCount() == 0 ? 0 : TeamChatRow.dp(activity, 12);
        header.setPadding(TeamChatRow.dp(activity, 4), top, 0, TeamChatRow.dp(activity, 8));
        teamsContainer.addView(header);

        for (Entry entry : entries) {
            teamsContainer.addView(entry.view);
        }
    }

    private Entry groupRow(String teamId, String teamName, String uid) {
        TeamGroupUnreadWatcher watcher = groupWatchers.get(teamId);
        TeamChatMessage last = watcher == null ? null : watcher.lastMessage();
        long unread = watcher == null ? 0 : watcher.unread();

        String preview;
        if (last == null) {
            preview = "No messages yet. Say hi to your team!";
        } else if (uid.equals(last.senderUid)) {
            preview = "You: " + last.text;
        } else {
            preview = last.text;
        }

        View row = TeamChatRow.createRow(
                activity,
                teamName,
                ownedTeams.contains(teamId) ? "Team chat · Your team" : "Team chat",
                preview,
                unread,
                null,
                v -> TeamGroupChatLauncher.open(activity, teamId, teamName)
        );
        return new Entry(last == null ? null : last.createdAt, row);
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
