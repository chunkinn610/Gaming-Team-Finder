package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;
import com.example.gamingteamfinder.home.HomeCardText;
import com.example.gamingteamfinder.home.HomeFeature;
import com.example.gamingteamfinder.home.HomeFeatureLauncher;
import com.example.gamingteamfinder.home.HomeSearchController;
import com.example.gamingteamfinder.home.QuickActionTiles;
import com.example.gamingteamfinder.home.HomeSearchItem;
import com.example.gamingteamfinder.home.MyTeamTile;
import com.example.gamingteamfinder.messages.team.TeamChatBadges;
import com.example.gamingteamfinder.messages.team.TeamUnreadCounts;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.profile.UserProfileInitializer;

import android.view.View;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;
import java.util.ArrayList;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Button;
import android.widget.Toast;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.gamingteamfinder.createTeam.CreateTeamActivity;
import com.example.gamingteamfinder.teams.lfg.LfgActivity;
import com.example.gamingteamfinder.teams.lfg.LfgBadgeCounter;
import com.example.gamingteamfinder.notifications.NotificationBadgeCounter;
import com.example.gamingteamfinder.notifications.NotificationsActivity;

import android.graphics.Typeface;
import com.example.gamingteamfinder.teamDetails.TeamDetailsActivity;


public class HomeActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private TextView textNotificationBadge;
    private TextView textMessageBadge;
    private NotificationBadgeCounter notificationBadgeCounter;
    // Red badge on Looking for Group: new posts since the last visit
    private LfgBadgeCounter lfgBadgeCounter;

    private LinearLayout friendsContainer;

    // Search box at the top of Home
    private HomeSearchController homeSearch;

    // Quick Actions: the 4 features this player opens most
    private QuickActionTiles quickActionTiles;

    private ListenerRegistration messageUnreadListener;

    // Unread friend chat messages and unread team chat messages (both sides)
    private long friendChatUnread = 0;
    private long teamChatAskerUnread = 0;
    private TeamChatBadges teamChatBadges;

    // Listener for My Teams
    private ListenerRegistration teamsListener;

    private final List<ListenerRegistration> homeFriendStatusListeners =
            new ArrayList<>();

    private ListenerRegistration homeFriendsListListener;
    private int homeFriendsLoadVersion = 0;
    private int homeFriendsRenderVersion = 0;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        BottomNavBar.bindLfgButton(this);
        setupMyTeamsEmptyButtons();

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // New accounts get a basic profile so they show up in Search Players
        UserProfileInitializer.ensureProfile(db, mAuth.getCurrentUser());

        // Notification badge
        textNotificationBadge = findViewById(R.id.textNotificationBadge);
        textMessageBadge =
                findViewById(R.id.textMessageBadge);
        FrameLayout notificationContainer =
                findViewById(R.id.notificationContainer);

        // Hide badge until Firestore finishes loading
        textNotificationBadge.setVisibility(View.GONE);
        textMessageBadge.setVisibility(View.GONE);

        friendsContainer = findViewById(R.id.friendsContainer);

        homeSearch = new HomeSearchController(
                this,
                findViewById(R.id.editHomeSearch),
                findViewById(R.id.buttonClearSearch),
                findViewById(R.id.layoutSearchResults),
                findViewById(R.id.layoutHomeSections)
        );

        quickActionTiles = new QuickActionTiles(this, findViewById(R.id.layoutQuickActions));

        // Top bar
        ImageView buttonFriends = findViewById(R.id.buttonFriends);
        ImageButton buttonSettings = findViewById(R.id.buttonSettings);

        // Open Settings
        buttonSettings.setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.SETTINGS));


        // Open Friends
        buttonFriends.setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.FRIENDS));

        // Bottom Navigation
        ImageButton buttonHome = findViewById(R.id.buttonHome);
        ImageButton buttonSearch = findViewById(R.id.buttonSearch);
        ImageButton buttonMessages = findViewById(R.id.buttonMessages);
        ImageButton buttonProfile = findViewById(R.id.buttonProfile);


        // Welcome card opens the player's own profile
        findViewById(R.id.cardWelcome).setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.PROFILE));

        // "See all" next to Friends
        findViewById(R.id.textFriendsSeeAll).setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.FRIENDS));

        // Notifications
        notificationContainer.setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.NOTIFICATIONS));

        // Home
        buttonHome.setOnClickListener(v -> {
            // Already on Home screen
        });


        // Search
        buttonSearch.setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.FIND_PLAYERS));


        // Messages
        buttonMessages.setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.MESSAGES));


        // Profile
        buttonProfile.setOnClickListener(v ->
                HomeFeatureLauncher.open(HomeActivity.this, HomeFeature.PROFILE));
    }


    @Override
    protected void onResume() {
        super.onResume();

        quickActionTiles.refresh();
        loadNotificationBadge();
        loadWelcomeCard();
        loadFriends();
        startMessageUnreadListener();
        startTeamChatBadges();
        loadMyTeams();
        startLfgBadge();
    }

    private void startLfgBadge() {
        if (lfgBadgeCounter == null) {
            lfgBadgeCounter = new LfgBadgeCounter(this);
        }
        // Shown on the LFG tile while it is one of the 4 Quick Actions
        lfgBadgeCounter.start(count -> quickActionTiles.setBadge(
                HomeFeature.LFG,
                count > 0 ? (count > 9 ? "9+" : String.valueOf(count)) : null));
    }


    /** Fills the welcome card with the signed-in player's name, Riot ID, game and rank. */
    private void loadWelcomeCard() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    String displayName = document.getString("displayName");
                    ((TextView) findViewById(R.id.textWelcomeName))
                            .setText(HomeCardText.greeting(displayName));
                    ((TextView) findViewById(R.id.textWelcomeAvatar))
                            .setText(HomeCardText.initials(displayName));

                    String riotId = HomeCardText.chipOrNull(document.getString("riotId"));
                    TextView riotIdText = findViewById(R.id.textWelcomeRiotId);
                    riotIdText.setText(riotId != null ? riotId : "Add your Riot ID in your profile");

                    showChip(findViewById(R.id.textWelcomeGame), document.getString("game"));
                    showChip(findViewById(R.id.textWelcomeRank), document.getString("rank"));
                });
    }

    private void showChip(TextView chip, String value) {
        String text = HomeCardText.chipOrNull(value);
        chip.setText(text != null ? text : "");
        chip.setVisibility(text != null ? View.VISIBLE : View.GONE);
    }

    private void loadMyTeams() {

        LinearLayout teamsContainer =
                findViewById(R.id.layoutMyTeams);

        FirebaseUser currentUser =
                FirebaseAuth.getInstance().getCurrentUser();

        // Stop the previous listener
        if (teamsListener != null) {
            teamsListener.remove();
            teamsListener = null;
        }

        if (currentUser == null) {
            teamsContainer.removeAllViews();
            showMyTeamsEmpty(true);
            return;
        }

        String userId = currentUser.getUid();

        // Find every team where the user is a member,
        // including teams they created.
        teamsListener = db.collection("teams")
                .whereArrayContains("memberIds", userId)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        android.util.Log.e(
                                "HomeActivity",
                                "Failed to load My Teams",
                                error
                        );

                        Toast.makeText(
                                HomeActivity.this,
                                "Failed to load teams",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    teamsContainer.removeAllViews();

                    if (teamChatBadges != null) {
                        teamChatBadges.clearTiles();
                    }

                    List<HomeSearchItem> searchTeams = new ArrayList<>();

                    boolean noTeams = snapshot == null || snapshot.isEmpty();
                    showMyTeamsEmpty(noTeams);

                    if (noTeams) {
                        homeSearch.setTeams(searchTeams);
                        return;
                    }

                    // Display all teams the user belongs to.
                    for (com.google.firebase.firestore.DocumentSnapshot doc
                            : snapshot.getDocuments()) {

                        String teamId = doc.getId();
                        String teamName = doc.getString("teamName");
                        String logoId = doc.getString("logoId");
                        boolean isOwner = userId.equals(doc.getString("ownerId"));

                        addTeamWidget(
                                teamsContainer,
                                teamId,
                                teamName != null ? teamName : "Team",
                                logoId,
                                isOwner
                        );

                        searchTeams.add(HomeSearchItem.team(
                                teamId, teamName != null ? teamName : "Team"));
                    }

                    homeSearch.setTeams(searchTeams);
                });
    }




    private void addTeamWidget(
            LinearLayout container,
            String teamId,
            String teamName,
            String logoId,
            boolean isOwner
    ) {
        View teamItem = MyTeamTile.create(this, teamName, logoId, isOwner);

        // Owned teams show how many team chat messages are unread
        if (isOwner && teamChatBadges != null) {
            teamChatBadges.addOwnedTile(teamId, teamItem);
        }

        // Open Team Details when tapped
        teamItem.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, TeamDetailsActivity.class);
            intent.putExtra("TEAM_ID", teamId);
            startActivity(intent);
        });

        container.addView(teamItem);
    }

    /** No team yet: show the Create Team / Find teams card instead of the row. */
    private void showMyTeamsEmpty(boolean empty) {
        findViewById(R.id.layoutMyTeamsEmpty).setVisibility(empty ? View.VISIBLE : View.GONE);
        findViewById(R.id.scrollMyTeams).setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void setupMyTeamsEmptyButtons() {
        findViewById(R.id.buttonHomeCreateTeam).setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, CreateTeamActivity.class)));
        findViewById(R.id.buttonHomeFindTeams).setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, SearchPlayerActivity.class);
            intent.putExtra(SearchPlayerActivity.EXTRA_OPEN_TEAMS, true);
            startActivity(intent);
        });
    }


    private int dpToPx(int dp) {
        return Math.round(
                dp * getResources().getDisplayMetrics().density
        );
    }



    @Override
    protected void onPause() {
        super.onPause();

        // Stop notification badge listeners when leaving Home
        if (notificationBadgeCounter != null) {
            notificationBadgeCounter.stop();
        }

        if (lfgBadgeCounter != null) {
            lfgBadgeCounter.stop();
        }

        // Stop listening for friendship changes
        if (homeFriendsListListener != null) {
            homeFriendsListListener.remove();
            homeFriendsListListener = null;
        }

        // Invalidate old asynchronous callbacks
        homeFriendsLoadVersion++;
        homeFriendsRenderVersion++;

        if (messageUnreadListener != null) {

            messageUnreadListener.remove();
            messageUnreadListener = null;
        }

        if (teamChatBadges != null) {
            teamChatBadges.stop();
        }

        clearHomeFriendStatusListeners();
        if (teamsListener != null) {
            teamsListener.remove();
            teamsListener = null;
        }
    }

    private void loadNotificationBadge() {

        if (notificationBadgeCounter == null) {
            notificationBadgeCounter =
                    new NotificationBadgeCounter(textNotificationBadge);
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();

        // Counts friend requests and team join requests together
        notificationBadgeCounter.start(
                currentUser == null ? null : currentUser.getUid()
        );
    }

    private void startTeamChatBadges() {

        if (teamChatBadges == null) {
            teamChatBadges = new TeamChatBadges(db, count -> {
                teamChatAskerUnread = count;
                renderMessageBadge();
            });
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();
        teamChatBadges.start(currentUser == null ? null : currentUser.getUid());
    }

    // Messages badge: friend chats plus every unread team chat message,
    // matching what Messages shows (Friends tab + Teams tab)
    private void renderMessageBadge() {

        String text = TeamUnreadCounts.badgeText(friendChatUnread + teamChatAskerUnread);

        textMessageBadge.setText(text);
        textMessageBadge.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void startMessageUnreadListener() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (currentUser == null) {

            textMessageBadge.setVisibility(
                    View.GONE
            );

            return;
        }


        String currentUid =
                currentUser.getUid();


        if (messageUnreadListener != null) {

            messageUnreadListener.remove();
            messageUnreadListener = null;
        }


        messageUnreadListener =
                db.collection("conversations")
                        .whereArrayContains(
                                "members",
                                currentUid
                        )
                        .addSnapshotListener(
                                (conversationSnapshots, error) -> {

                                    if (error != null
                                            || conversationSnapshots == null) {

                                        textMessageBadge.setVisibility(
                                                View.GONE
                                        );

                                        return;
                                    }


                                    long totalUnread = 0;


                                    for (QueryDocumentSnapshot document
                                            : conversationSnapshots) {

                                        String user1Uid =
                                                document.getString(
                                                        "user1Uid"
                                                );

                                        String user2Uid =
                                                document.getString(
                                                        "user2Uid"
                                                );


                                        Long unreadCount = 0L;


                                        if (currentUid.equals(user1Uid)) {

                                            unreadCount =
                                                    document.getLong(
                                                            "user1UnreadCount"
                                                    );

                                        } else if (currentUid.equals(user2Uid)) {

                                            unreadCount =
                                                    document.getLong(
                                                            "user2UnreadCount"
                                                    );
                                        }


                                        if (unreadCount != null) {

                                            totalUnread +=
                                                    unreadCount;
                                        }
                                    }


                                    friendChatUnread = totalUnread;
                                    renderMessageBadge();
                                }
                        );
    }

    /** Adds one friend row: avatar, name, game and rank, and an online dot. */
    private void addFriend(
            LinearLayout container,
            String friendUid,
            String initials,
            String name,
            String gameAndRank,
            boolean isOnline
    ) {
        // Thin line between rows
        if (container.getChildCount() > 0) {
            View divider = new View(this);
            divider.setBackgroundColor(
                    ContextCompat.getColor(HomeActivity.this, R.color.gtf_border));
            container.addView(divider, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1)));
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dpToPx(10), 0, dpToPx(10));

        TextView avatar = new TextView(this);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)));
        avatar.setGravity(Gravity.CENTER);
        avatar.setText(initials);
        avatar.setTextSize(16);
        avatar.setTypeface(null, Typeface.BOLD);
        avatar.setTextColor(ContextCompat.getColor(HomeActivity.this, R.color.gtf_text));
        avatar.setBackgroundResource(R.drawable.bg_circle_surface_alt);
        row.addView(avatar);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textsParams =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textsParams.setMarginStart(dpToPx(12));
        textsParams.setMarginEnd(dpToPx(12));
        texts.setLayoutParams(textsParams);

        TextView friendName = new TextView(this);
        friendName.setText(name);
        friendName.setTextSize(14);
        friendName.setTypeface(null, Typeface.BOLD);
        friendName.setMaxLines(1);
        friendName.setEllipsize(android.text.TextUtils.TruncateAt.END);
        friendName.setTextColor(ContextCompat.getColor(HomeActivity.this, R.color.gtf_text));
        texts.addView(friendName);

        TextView details = new TextView(this);
        details.setTextSize(12);
        details.setMaxLines(1);
        details.setEllipsize(android.text.TextUtils.TruncateAt.END);
        details.setTextColor(ContextCompat.getColor(HomeActivity.this, R.color.gtf_text_muted));
        texts.addView(details);
        row.addView(texts);

        View dot = new View(this);
        dot.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(10), dpToPx(10)));
        dot.setBackgroundResource(R.drawable.bg_dot);
        row.addView(dot);

        showFriendStatus(details, dot, gameAndRank, isOnline);

        // Tap a friend to open the Friends screen
        row.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, FriendsActivity.class)));

        container.addView(row);

        ListenerRegistration statusListener =
                db.collection("users")
                        .document(friendUid)
                        .addSnapshotListener((document, error) -> {
                            if (error != null
                                    || document == null
                                    || !document.exists()) {
                                return;
                            }
                            boolean online = Boolean.TRUE.equals(
                                    document.getBoolean("isOnline"));
                            showFriendStatus(details, dot, gameAndRank, online);
                        });

        homeFriendStatusListeners.add(statusListener);
    }

    /** Green dot when online. The second line shows game and rank, or Online/Offline. */
    private void showFriendStatus(
            TextView details,
            View dot,
            String gameAndRank,
            boolean online
    ) {
        int dotColor = ContextCompat.getColor(
                HomeActivity.this,
                online ? R.color.gtf_success : R.color.gtf_text_muted
        );
        dot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(dotColor));
        dot.setContentDescription(online ? "Online" : "Offline");

        if (gameAndRank == null || gameAndRank.isEmpty()) {
            details.setText(online ? "Online" : "Offline");
        } else {
            details.setText(gameAndRank);
        }
    }

    private void loadFriends() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        // Stop previous friends list listener
        if (homeFriendsListListener != null) {
            homeFriendsListListener.remove();
            homeFriendsListListener = null;
        }

        clearHomeFriendStatusListeners();
        friendsContainer.removeAllViews();
        homeSearch.clearFriends();

        final int loadVersion = ++homeFriendsLoadVersion;

        if (currentUser == null) {
            showNoFriends();
            return;
        }

        String currentUid = currentUser.getUid();

        // Listen for friendship changes in real time
        homeFriendsListListener = db.collection("friends")
                .whereArrayContains("members", currentUid)
                .addSnapshotListener((friendSnapshots, error) -> {

                    if (loadVersion != homeFriendsLoadVersion) {
                        return;
                    }

                    final int renderVersion =
                            ++homeFriendsRenderVersion;

                    clearHomeFriendStatusListeners();
                    friendsContainer.removeAllViews();
                    homeSearch.clearFriends();

                    if (error != null || friendSnapshots == null) {

                        TextView errorText = new TextView(this);
                        errorText.setText("Failed to load friends.");
                        errorText.setTextColor(ContextCompat.getColor(HomeActivity.this, R.color.gtf_danger));
                        errorText.setTextSize(14);

                        friendsContainer.addView(errorText);
                        return;
                    }

                    if (friendSnapshots.isEmpty()) {
                        showNoFriends();
                        return;
                    }

                    int validFriends = 0;
                    int invalidFriendRecords = 0;

                    for (QueryDocumentSnapshot friendDocument
                            : friendSnapshots) {

                        Object rawMembers =
                                friendDocument.get("members");

                        if (!(rawMembers instanceof List)) {
                            invalidFriendRecords++;
                            continue;
                        }

                        List<?> members = (List<?>) rawMembers;

                        if (members.size() != 2
                                || !(members.get(0) instanceof String)
                                || !(members.get(1) instanceof String)) {

                            invalidFriendRecords++;
                            continue;
                        }

                        String firstUid = (String) members.get(0);
                        String secondUid = (String) members.get(1);

                        if (firstUid.trim().isEmpty()
                                || secondUid.trim().isEmpty()
                                || firstUid.equals(secondUid)
                                || (!firstUid.equals(currentUid)
                                && !secondUid.equals(currentUid))) {

                            invalidFriendRecords++;
                            continue;
                        }

                        String finalFriendUid =
                                currentUid.equals(firstUid)
                                        ? secondUid
                                        : firstUid;

                        validFriends++;

                        db.collection("users")
                                .document(finalFriendUid)
                                .get()
                                .addOnSuccessListener(userDocument -> {

                                    // Prevent old callbacks from adding removed friends
                                    if (loadVersion != homeFriendsLoadVersion
                                            || renderVersion != homeFriendsRenderVersion) {
                                        return;
                                    }

                                    if (!userDocument.exists()) {

                                        showHomeFriendWarning(
                                                "A friend's profile is unavailable."
                                        );

                                        return;
                                    }

                                    String displayName =
                                            userDocument.getString("displayName");

                                    if (displayName == null
                                            || displayName.trim().isEmpty()) {
                                        displayName = "Player";
                                    }

                                    String initials = getInitials(displayName);

                                    Boolean onlineValue =
                                            userDocument.getBoolean("isOnline");

                                    boolean isOnline =
                                            Boolean.TRUE.equals(onlineValue);

                                    String gameAndRank = HomeCardText.gameAndRank(
                                            userDocument.getString("game"),
                                            userDocument.getString("rank")
                                    );

                                    addFriend(
                                            friendsContainer,
                                            finalFriendUid,
                                            initials,
                                            displayName,
                                            gameAndRank,
                                            isOnline
                                    );

                                    homeSearch.addFriend(finalFriendUid, displayName, gameAndRank);
                                })
                                .addOnFailureListener(e -> {

                                    if (loadVersion != homeFriendsLoadVersion
                                            || renderVersion != homeFriendsRenderVersion) {
                                        return;
                                    }

                                    showHomeFriendWarning(
                                            "Could not load a friend's profile."
                                    );
                                });
                    }

                    if (invalidFriendRecords > 0) {

                        showHomeFriendWarning(
                                "Some friendship records could not be displayed."
                        );
                    }

                    if (validFriends == 0 && invalidFriendRecords == 0) {
                        showNoFriends();
                    }
                });
    }

    private String getInitials(String displayName) {

        if (displayName == null || displayName.trim().isEmpty()) {
            return "?";
        }

        String[] parts =
                displayName.trim().split("\\s+");

        if (parts.length >= 2) {

            return parts[0]
                    .substring(0, 1)
                    .toUpperCase()

                    + parts[1]
                    .substring(0, 1)
                    .toUpperCase();
        }

        return displayName
                .substring(0, 1)
                .toUpperCase();
    }

    private void clearHomeFriendStatusListeners() {

        for (ListenerRegistration listener
                : homeFriendStatusListeners) {

            listener.remove();
        }

        homeFriendStatusListeners.clear();
    }

    private void showNoFriends() {

        TextView noFriends = new TextView(this);

        noFriends.setText("No friends yet");
        noFriends.setTextSize(14);
        noFriends.setTextColor(
                ContextCompat.getColor(HomeActivity.this, R.color.gtf_text_muted)
        );

        friendsContainer.addView(noFriends);
    }

    private void showHomeFriendWarning(String message) {

        TextView warningText = new TextView(this);

        warningText.setText(message);
        warningText.setTextSize(13);

        warningText.setTextColor(
                ContextCompat.getColor(HomeActivity.this, R.color.gtf_danger)
        );

        warningText.setMaxWidth(dpToPx(180));

        warningText.setPadding(
                dpToPx(8),
                dpToPx(8),
                dpToPx(8),
                dpToPx(8)
        );

        friendsContainer.addView(warningText);
    }
}