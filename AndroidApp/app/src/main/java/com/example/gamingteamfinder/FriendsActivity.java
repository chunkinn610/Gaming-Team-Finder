package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.profile.ProfileText;
import com.example.gamingteamfinder.friends.FriendRequestsSection;
import com.example.gamingteamfinder.friends.FriendRow;
import com.example.gamingteamfinder.friends.FriendSearch;
import com.example.gamingteamfinder.messages.safety.BlockRepository;
import com.example.gamingteamfinder.messages.safety.PlayerSafetyDialogs;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.PopupMenu;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;

import androidx.appcompat.app.AlertDialog;
import android.content.res.ColorStateList;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

public class FriendsActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private LinearLayout onlineFriendsContainer;
    private LinearLayout offlineFriendsContainer;

    private TextView textOnlineHeader;
    private TextView textOfflineHeader;
    private LinearLayout friendsMessageContainer;
    private EditText editSearchFriends;
    private TextView tabFriends;
    private TextView tabRequestsLabel;
    private View tabRequests;
    private View friendsSection;
    private View requestsSection;
    private FriendRequestsSection friendRequestsSection;
    private final List<ListenerRegistration> friendStatusListeners =
            new ArrayList<>();

    private final Map<String, Boolean> friendOnlineStates =
            new HashMap<>();
    private ListenerRegistration friendsListListener;
    private int friendsLoadVersion = 0;
    private int friendsRenderVersion = 0;
    private final Set<String> activeFriendUids = new HashSet<>();

    // Friends the signed-in user blocked: hidden here, listed in Blocked Players
    private final Set<String> blockedFriendUids = new HashSet<>();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_friends);
        BottomNavBar.attachUnder(this, BottomNavBar.Tab.PROFILE);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        textOnlineHeader = findViewById(R.id.textOnlineHeader);
        textOfflineHeader = findViewById(R.id.textOfflineHeader);
        onlineFriendsContainer = findViewById(R.id.onlineFriendsContainer);
        offlineFriendsContainer = findViewById(R.id.offlineFriendsContainer);
        friendsMessageContainer = findViewById(R.id.friendsMessageContainer);
        editSearchFriends = findViewById(R.id.editSearchFriends);
        tabFriends = findViewById(R.id.tabFriends);
        tabRequests = findViewById(R.id.tabRequests);
        tabRequestsLabel = findViewById(R.id.tabRequestsLabel);
        friendsSection = findViewById(R.id.friendsSection);
        requestsSection = findViewById(R.id.requestsSection);

        friendRequestsSection = new FriendRequestsSection(
                this,
                findViewById(R.id.friendRequestsContainer),
                findViewById(R.id.textRequestsEmpty),
                findViewById(R.id.textRequestsBadge)
        );

        findViewById(R.id.buttonBack).setOnClickListener(v -> finish());

        findViewById(R.id.buttonAddFriend).setOnClickListener(v ->
                startActivity(new Intent(this, SearchPlayerActivity.class)));

        tabFriends.setOnClickListener(v -> showRequestsTab(false));
        tabRequests.setOnClickListener(v -> showRequestsTab(true));

        editSearchFriends.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                applySearch();
            }
        });
    }

    private void showRequestsTab(boolean requests) {
        friendsSection.setVisibility(requests ? View.GONE : View.VISIBLE);
        requestsSection.setVisibility(requests ? View.VISIBLE : View.GONE);

        tabFriends.setBackgroundResource(requests ? 0 : R.drawable.bg_tab_selected);
        tabRequests.setBackgroundResource(requests ? R.drawable.bg_tab_selected : 0);

        int selected = ContextCompat.getColor(this, R.color.gtf_on_primary);
        int muted = ContextCompat.getColor(this, R.color.gtf_text_muted);
        tabFriends.setTextColor(requests ? muted : selected);
        tabRequestsLabel.setTextColor(requests ? selected : muted);
    }

    /** Hides rows whose name does not match the search box, then tidies both cards. */
    private void applySearch() {
        String query = editSearchFriends.getText().toString();
        applySearch(onlineFriendsContainer, query);
        applySearch(offlineFriendsContainer, query);
        updateOnlineHeader();
    }

    private void applySearch(LinearLayout card, String query) {
        for (int i = 0; i < card.getChildCount(); i++) {
            View row = card.getChildAt(i);
            row.setVisibility(FriendSearch.matches(FriendRow.nameOf(row), query)
                    ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        loadFriendsList();

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            friendRequestsSection.start(user.getUid());
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        friendRequestsSection.stop();

        if (friendsListListener != null) {
            friendsListListener.remove();
            friendsListListener = null;
        }

        clearFriendStatusListeners();

        friendsLoadVersion++;
        friendsRenderVersion++;
    }

    private void loadFriendsList() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String currentUid =
                currentUser.getUid();

        int loadVersion =
                ++friendsLoadVersion;

        if (friendsListListener != null) {
            friendsListListener.remove();
            friendsListListener = null;
        }

        clearFriendStatusListeners();

        friendOnlineStates.clear();

        clearFriendRows();

        // Load blocked players first so blocked friends stay hidden
        BlockRepository.loadBlockedUids(db, currentUid, blocked -> {

            if (loadVersion != friendsLoadVersion) {
                return;
            }

            blockedFriendUids.clear();
            blockedFriendUids.addAll(blocked);

            friendsListListener = db.collection("friends")
                    .whereArrayContains("members", currentUid)
                    .addSnapshotListener((friendSnapshots, error) -> {

                        if (loadVersion != friendsLoadVersion) {
                            return;
                        }

                        final int renderVersion = ++friendsRenderVersion;

                        clearFriendStatusListeners();
                        friendOnlineStates.clear();
                        activeFriendUids.clear();

                        clearFriendRows();

                        if (error != null || friendSnapshots == null) {
                            TextView errorText = new TextView(this);

                            errorText.setText(
                                    "Failed to load friends. Please try again."
                            );

                            errorText.setTextColor(ContextCompat.getColor(FriendsActivity.this, R.color.gtf_danger));
                            errorText.setTextSize(14);

                            friendsMessageContainer.addView(errorText);
                            return;
                        }

                        if (friendSnapshots.isEmpty()) {

                            showNoFriends();
                            return;
                        }

                        int invalidFriendRecords = 0;
                        int shownFriends = 0;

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

                            String friendUid =
                                    currentUid.equals(firstUid)
                                            ? secondUid
                                            : firstUid;


                            // Blocked friends stay friends but are not listed
                            if (blockedFriendUids.contains(friendUid)) {
                                continue;
                            }

                            shownFriends++;

                            String finalFriendUid =
                                    friendUid;

                            activeFriendUids.add(finalFriendUid);

                            ListenerRegistration statusListener =
                                    db.collection("users")
                                            .document(finalFriendUid)
                                            .addSnapshotListener(
                                                    (userDocument, userError) -> {
                                                        if (loadVersion != friendsLoadVersion
                                                                || renderVersion != friendsRenderVersion
                                                                || !activeFriendUids.contains(finalFriendUid)) {
                                                            return;
                                                        }
                                                        if (userError != null
                                                                || userDocument == null
                                                                || !userDocument.exists()) {

                                                            // Remove any previous row for this friend
                                                            removeFriendRow(finalFriendUid);

                                                            // Update online state
                                                            friendOnlineStates.remove(finalFriendUid);
                                                            updateOnlineHeader();

                                                            if (userError != null) {

                                                                showFriendWarning(
                                                                        finalFriendUid,
                                                                        "Could not load this friend's profile."
                                                                );

                                                            } else {

                                                                showFriendWarning(
                                                                        finalFriendUid,
                                                                        "A friend's profile is unavailable."
                                                                );
                                                            }

                                                            return;
                                                        }
                                                        String displayName =
                                                                ProfileText.displayNameOrDefault(userDocument.getString("displayName"));

                                                        String game =
                                                                getValue(
                                                                        userDocument.getString(
                                                                                "game"
                                                                        )
                                                                );

                                                        String rank =
                                                                getValue(
                                                                        userDocument.getString(
                                                                                "rank"
                                                                        )
                                                                );


                                                        Boolean onlineValue =
                                                                userDocument.getBoolean(
                                                                        "isOnline"
                                                                );

                                                        boolean isOnline =
                                                                Boolean.TRUE.equals(
                                                                        onlineValue
                                                                );


                                                        // Remove the old version of this friend row
                                                        removeFriendRow(
                                                                finalFriendUid
                                                        );


                                                        // Save newest online state
                                                        friendOnlineStates.put(
                                                                finalFriendUid,
                                                                isOnline
                                                        );


                                                        if (isOnline) {

                                                            addFriendRow(
                                                                    onlineFriendsContainer,
                                                                    finalFriendUid,
                                                                    displayName,
                                                                    game,
                                                                    rank,
                                                                    true
                                                            );

                                                        } else {

                                                            addFriendRow(
                                                                    offlineFriendsContainer,
                                                                    finalFriendUid,
                                                                    displayName,
                                                                    game,
                                                                    rank,
                                                                    false
                                                            );
                                                        }


                                                        updateOnlineHeader();
                                                    }
                                            );


                            friendStatusListeners.add(
                                    statusListener
                            );
                        }

                        if (shownFriends == 0 && invalidFriendRecords == 0) {
                            showNoFriends();
                        }

                        // Show warning if some friendship records are invalid
                        if (invalidFriendRecords > 0) {

                            showFriendWarning(
                                    null,
                                    "Some friendship records could not be displayed."
                            );
                        }
                    });
        });
    }

    private void addFriendRow(
            LinearLayout container,
            String friendUid,
            String displayName,
            String game,
            String rank,
            boolean isOnline
    ) {
        View row = FriendRow.create(this, container, friendUid, displayName, game, rank,
                isOnline, new FriendRow.Actions() {
                    @Override
                    public void onOpenProfile(String uid) {
                        Intent intent = new Intent(FriendsActivity.this, PlayerDetailActivity.class);
                        intent.putExtra("PLAYER_UID", uid);
                        intent.putExtra("FROM_FRIENDS", true);
                        startActivity(intent);
                    }

                    @Override
                    public void onMessage(String uid, String name) {
                        Intent intent = new Intent(FriendsActivity.this, ConversationActivity.class);
                        intent.putExtra("FRIEND_UID", uid);
                        intent.putExtra("FRIEND_NAME", name);
                        startActivity(intent);
                    }

                    @Override
                    public void onMore(View anchor, String uid, String name) {
                        showFriendMenu(anchor, uid, name);
                    }
                });

        row.setVisibility(FriendSearch.matches(displayName,
                editSearchFriends.getText().toString()) ? View.VISIBLE : View.GONE);

        container.addView(row);
    }

    private void showFriendMenu(View anchor, String friendUid, String displayName) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "View Profile");
        menu.getMenu().add(0, 2, 1, "Remove Friend");
        menu.getMenu().add(0, 3, 2, "Block Player");
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                Intent intent = new Intent(this, PlayerDetailActivity.class);
                intent.putExtra("PLAYER_UID", friendUid);
                intent.putExtra("FROM_FRIENDS", true);
                startActivity(intent);
            } else if (item.getItemId() == 3) {
                // The friendship stays; the friend moves to Blocked Players
                PlayerSafetyDialogs.confirmBlock(this, friendUid, displayName,
                        this::loadFriendsList);
            } else {
                confirmRemoveFriend(friendUid, displayName);
            }
            return true;
        });
        menu.show();
    }

    private void clearFriendRows() {
        onlineFriendsContainer.removeAllViews();
        offlineFriendsContainer.removeAllViews();
        friendsMessageContainer.removeAllViews();
        updateOnlineHeader();
    }

    private void showFriendWarning(
            String friendUid,
            String message
    ) {

        TextView warningText = new TextView(this);

        warningText.setTag(friendUid);

        warningText.setText(message);
        warningText.setTextSize(14);

        warningText.setTextColor(
                ContextCompat.getColor(FriendsActivity.this, R.color.gtf_danger)
        );

        warningText.setPadding(
                dp(8),
                dp(12),
                dp(8),
                dp(12)
        );

        friendsMessageContainer.addView(warningText);
    }

    private void showNoFriends() {

        TextView noFriends =
                new TextView(this);

        noFriends.setText(
                "No friends yet. Tap + to find players."
        );

        noFriends.setTextSize(16);

        noFriends.setTextColor(
                ContextCompat.getColor(FriendsActivity.this, R.color.gtf_text_muted)
        );

        noFriends.setPadding(
                dp(8),
                dp(20),
                0,
                0
        );

        friendsMessageContainer.addView(
                noFriends
        );
    }

    private void confirmRemoveFriend(
            String friendUid,
            String friendName
    ) {

        new AlertDialog.Builder(this)
                .setTitle("Remove Friend")
                .setMessage(
                        "Are you sure you want to remove "
                                + friendName
                                + " from your friends list?"
                )
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .setPositiveButton("Remove", (dialog, which) -> {
                    removeFriend(friendUid);
                })
                .show();
    }

    private void removeFriend(String friendUid) {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this,
                    "Please log in first.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUid = currentUser.getUid();

        if (currentUid.equals(friendUid)) {
            return;
        }

        // Match the friend document ID used when accepting requests
        String friendId;

        if (currentUid.compareTo(friendUid) < 0) {
            friendId = currentUid + "_" + friendUid;
        } else {
            friendId = friendUid + "_" + currentUid;
        }

        DocumentReference friendRef =
                db.collection("friends").document(friendId);

        db.runTransaction(transaction -> {

            DocumentSnapshot friendDoc =
                    transaction.get(friendRef);

            if (!friendDoc.exists()) {
                throw new IllegalStateException(
                        "Friendship no longer exists."
                );
            }

            List<String> members =
                    (List<String>) friendDoc.get("members");

            if (members == null
                    || members.size() != 2
                    || !members.contains(currentUid)
                    || !members.contains(friendUid)) {

                throw new IllegalStateException(
                        "Invalid friendship."
                );
            }

            String fromUid =
                    friendDoc.getString("user1Uid");

            String toUid =
                    friendDoc.getString("user2Uid");

            if (fromUid == null || toUid == null
                    || !members.contains(fromUid)
                    || !members.contains(toUid)) {

                throw new IllegalStateException(
                        "Invalid friend request information."
                );
            }

            // Find the original accepted request
            DocumentReference requestRef =
                    db.collection("playerRequests")
                            .document(fromUid + "_" + toUid);

            DocumentSnapshot requestDoc =
                    transaction.get(requestRef);

            // Remove the accepted request so users can add each other again
            if (requestDoc.exists()) {

                if (!"accepted".equals(
                        requestDoc.getString("status"))) {

                    throw new IllegalStateException(
                            "Friend request status is inconsistent."
                    );
                }

                transaction.delete(requestRef);
            }

            // Remove the friendship
            transaction.delete(friendRef);

            return null;

        }).addOnSuccessListener(unused -> {

            // Prevent old listeners from recreating this friend row
            activeFriendUids.remove(friendUid);

            // Remove the friend immediately from the UI
            removeFriendRow(friendUid);

            // Remove the friend's online state
            friendOnlineStates.remove(friendUid);

            // Update online friend count
            updateOnlineHeader();

            // Show empty message if no friends remain
            if (onlineFriendsContainer.getChildCount() == 0
                    && offlineFriendsContainer.getChildCount() == 0
                    && friendsMessageContainer.getChildCount() == 0) {

                showNoFriends();
            }

            Toast.makeText(
                    FriendsActivity.this,
                    "Friend removed successfully.",
                    Toast.LENGTH_SHORT
            ).show();

        }).addOnFailureListener(e -> {

            Toast.makeText(
                    FriendsActivity.this,
                    "Failed to remove friend: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private void updateOnlineHeader() {

        FriendRow.refreshCard(onlineFriendsContainer);
        FriendRow.refreshCard(offlineFriendsContainer);

        textOnlineHeader.setText(
                "Online — " + onlineFriendsContainer.getChildCount()
        );

        textOfflineHeader.setText(
                "Offline — " + offlineFriendsContainer.getChildCount()
        );
    }


    private void removeFriendRow(
            String friendUid
    ) {

        removeFriendRowFromContainer(
                onlineFriendsContainer,
                friendUid
        );

        removeFriendRowFromContainer(
                offlineFriendsContainer,
                friendUid
        );

        removeFriendRowFromContainer(
                friendsMessageContainer,
                friendUid
        );
    }


    private void removeFriendRowFromContainer(
            LinearLayout container,
            String friendUid
    ) {

        for (int i = container.getChildCount() - 1;
             i >= 0;
             i--) {

            View child =
                    container.getChildAt(i);

            Object tag =
                    child.getTag();

            if (friendUid.equals(tag)) {

                container.removeViewAt(i);
            }
        }
    }


    private void clearFriendStatusListeners() {

        for (ListenerRegistration listener
                : friendStatusListeners) {

            listener.remove();
        }

        friendStatusListeners.clear();
    }
    private String getValue(
            String value
    ) {

        if (value == null
                || value.trim().isEmpty()) {

            return ProfileText.NOT_SET;
        }

        return value;
    }

    private String getInitials(
            String displayName
    ) {

        if (displayName == null
                || displayName.trim().isEmpty()
                || ProfileText.isPlaceholder(displayName)) {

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

    private int dp(int value) {

        return (int) (
                value
                        * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}