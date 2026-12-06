package com.example.gamingteamfinder.notifications;

import com.example.gamingteamfinder.utils.FriendlyErrors;
import com.example.gamingteamfinder.navigation.BottomNavBar;

import android.content.Intent;

import com.example.gamingteamfinder.messages.safety.PlayerSafetyDialogs;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.gamingteamfinder.HomeActivity;
import com.example.gamingteamfinder.PlayerDetailActivity;
import com.example.gamingteamfinder.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shows pending friend requests and team join requests.
 * Both lists update in real time while the screen is open.
 */
public class NotificationsActivity extends AppCompatActivity {

    private static final String TAG = "NotificationsActivity";

    private FirebaseAuth mAuth;
    private NotificationsRepository repository;

    private TextView textLoading;
    private View textEmptyState;
    private TextView textNotificationsCount;
    private TextView friendRequestsHeader;
    private LinearLayout friendRequestsContainer;
    private TextView teamRequestsHeader;
    private LinearLayout teamRequestsContainer;

    private ListenerRegistration friendRequestsListener;
    private ListenerRegistration teamRequestsListener;

    private boolean friendRequestsLoaded = false;
    private boolean teamRequestsLoaded = false;

    // Cards kept by request id so a refresh does not rebuild them.
    private Map<String, FriendRequestCard> friendCards = new HashMap<>();
    private Map<String, TeamJoinRequestCard> teamCards = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        BottomNavBar.attach(this, BottomNavBar.Tab.NONE);

        mAuth = FirebaseAuth.getInstance();
        repository = new NotificationsRepository();

        textLoading = findViewById(R.id.textLoading);
        textEmptyState = findViewById(R.id.textEmptyState);
        textNotificationsCount = findViewById(R.id.textNotificationsCount);
        friendRequestsHeader = findViewById(R.id.friendRequestsHeader);
        friendRequestsContainer = findViewById(R.id.friendRequestsContainer);
        teamRequestsHeader = findViewById(R.id.teamRequestsHeader);
        teamRequestsContainer = findViewById(R.id.teamRequestsContainer);

        setUpNavigation();
    }

    @Override
    protected void onStart() {
        super.onStart();
        startListening();
    }

    @Override
    protected void onStop() {
        super.onStop();
        stopListening();
    }

    private void setUpNavigation() {
        findViewById(R.id.buttonBack).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    // ---------------------------------------------------------------
    // Listening
    // ---------------------------------------------------------------

    private void startListening() {
        stopListening();

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in first.", Toast.LENGTH_SHORT).show();
            friendRequestsLoaded = true;
            teamRequestsLoaded = true;
            updateSections();
            return;
        }

        String uid = currentUser.getUid();

        friendRequestsListener = repository.listenFriendRequests(uid, (snapshot, error) -> {
            friendRequestsLoaded = true;

            if (error != null || snapshot == null) {
                Log.e(TAG, "Failed to load friend requests", error);
                Toast.makeText(this, "Failed to load friend requests.",
                        Toast.LENGTH_SHORT).show();
                updateSections();
                return;
            }

            renderFriendRequests(snapshot);
        });

        teamRequestsListener = repository.listenTeamJoinRequests(uid, (snapshot, error) -> {
            teamRequestsLoaded = true;

            if (error != null || snapshot == null) {
                Log.e(TAG, "Failed to load team join requests", error);
                Toast.makeText(this, "Failed to load team requests.",
                        Toast.LENGTH_SHORT).show();
                updateSections();
                return;
            }

            renderTeamJoinRequests(uid, snapshot);
        });
    }

    private void stopListening() {
        if (friendRequestsListener != null) {
            friendRequestsListener.remove();
            friendRequestsListener = null;
        }

        if (teamRequestsListener != null) {
            teamRequestsListener.remove();
            teamRequestsListener = null;
        }
    }

    // ---------------------------------------------------------------
    // Friend requests
    // ---------------------------------------------------------------

    private void renderFriendRequests(QuerySnapshot snapshot) {
        Map<String, FriendRequestCard> updated = new LinkedHashMap<>();

        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            String requestId = doc.getId();
            String fromUid = doc.getString("fromUid");

            if (fromUid == null || fromUid.isEmpty()) {
                continue;
            }

            FriendRequestCard card = friendCards.get(requestId);

            if (card == null) {
                card = createFriendRequestCard(requestId, fromUid);
            }

            updated.put(requestId, card);
        }

        friendCards = updated;

        friendRequestsContainer.removeAllViews();
        for (FriendRequestCard card : updated.values()) {
            friendRequestsContainer.addView(card.getView());
        }

        updateSections();
    }

    private FriendRequestCard createFriendRequestCard(String requestId, String fromUid) {
        FriendRequestCard card = new FriendRequestCard(this, requestId, fromUid,
                new FriendRequestCard.Actions() {
                    @Override
                    public void onDecline(FriendRequestCard c) {
                        declineFriendRequest(c);
                    }

                    @Override
                    public void onViewDetails(FriendRequestCard c) {
                        openFriendRequestDetails(c);
                    }

                    @Override
                    public void onDeclineAndBlock(FriendRequestCard c) {
                        // Blocking also declines this pending request
                        PlayerSafetyDialogs.confirmBlock(
                                NotificationsActivity.this,
                                c.getFromUid(),
                                c.getSenderName(),
                                () -> {
                                    // The listener removes the card on its own
                                }
                        );
                    }
                });

        repository.getUser(fromUid)
                .addOnSuccessListener(card::bindSender)
                .addOnFailureListener(e -> card.bindSender(null));

        return card;
    }

    private void declineFriendRequest(FriendRequestCard card) {
        card.setButtonsEnabled(false);

        repository.declineFriendRequest(card.getRequestId())
                .addOnSuccessListener(unused ->
                        // The listener removes the card on its own.
                        Toast.makeText(this, "Request declined.",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> {
                    card.setButtonsEnabled(true);
                    Toast.makeText(this, "Failed to decline request.",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void openFriendRequestDetails(FriendRequestCard card) {
        Intent intent = new Intent(this, PlayerDetailActivity.class);
        intent.putExtra("PLAYER_UID", card.getFromUid());
        intent.putExtra("REQUEST_ID", card.getRequestId());
        intent.putExtra("FROM_NOTIFICATION", true);
        startActivity(intent);
    }

    // ---------------------------------------------------------------
    // Team join requests
    // ---------------------------------------------------------------

    private void renderTeamJoinRequests(String uid, QuerySnapshot snapshot) {
        Map<String, TeamJoinRequestCard> updated = new LinkedHashMap<>();

        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            String teamId = doc.getString("teamId");
            String requesterId = doc.getString("requesterId");

            if (teamId == null || requesterId == null) {
                continue;
            }

            String key = doc.getReference().getPath();
            TeamJoinRequestCard card = teamCards.get(key);

            if (card == null) {
                card = createTeamJoinRequestCard(uid, doc, teamId, requesterId);
            }

            updated.put(key, card);
        }

        teamCards = updated;

        teamRequestsContainer.removeAllViews();
        for (TeamJoinRequestCard card : updated.values()) {
            teamRequestsContainer.addView(card.getView());
        }

        updateSections();
    }

    private TeamJoinRequestCard createTeamJoinRequestCard(
            String uid,
            DocumentSnapshot doc,
            String teamId,
            String requesterId
    ) {
        TeamJoinRequestCard card = new TeamJoinRequestCard(
                this, doc.getReference(), teamId, requesterId,
                new TeamJoinRequestCard.Actions() {
                    @Override
                    public void onRespond(TeamJoinRequestCard c, boolean accept) {
                        respondToTeamJoinRequest(c, accept);
                    }

                    @Override
                    public void onViewProfile(TeamJoinRequestCard c) {
                        Intent intent = new Intent(NotificationsActivity.this,
                                PlayerDetailActivity.class);
                        intent.putExtra("PLAYER_UID", c.getRequesterId());
                        startActivity(intent);
                    }
                });

        repository.getUser(requesterId)
                .addOnSuccessListener(userDoc ->
                        card.setPlayerName(NotificationsRepository.displayNameOf(userDoc)))
                .addOnFailureListener(e -> card.setPlayerName("A player"));

        repository.getTeam(teamId)
                .addOnSuccessListener(teamDoc -> {
                    // Hide requests for teams that are gone or no longer ours.
                    if (!teamDoc.exists() || !uid.equals(teamDoc.getString("ownerId"))) {
                        card.getView().setVisibility(View.GONE);
                        updateSections();
                        return;
                    }
                    card.setTeamName(teamDoc.getString("teamName"));
                })
                .addOnFailureListener(e -> card.setTeamName(null));

        return card;
    }

    private void respondToTeamJoinRequest(TeamJoinRequestCard card, boolean accept) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        card.setButtonsEnabled(false);

        repository.respondToTeamJoinRequest(
                        user.getUid(),
                        card.getRequestRef(),
                        card.getTeamId(),
                        card.getRequesterId(),
                        accept)
                .addOnSuccessListener(unused ->
                        // The listener removes the card on its own.
                        Toast.makeText(this,
                                accept ? "Player accepted!" : "Request denied.",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> {
                    card.setButtonsEnabled(true);
                    Toast.makeText(this,
                            joinRequestError(e),
                            Toast.LENGTH_LONG).show();
                });
    }

    // Plain words for the checks in respondToTeamJoinRequest
    private static String joinRequestError(Exception e) {
        String code = FriendlyErrors.firestoreCode(e);
        if ("FAILED_PRECONDITION".equals(code)) {
            return "Couldn't accept: the team is already full.";
        }
        if ("ABORTED".equals(code)) {
            return "This request was already handled.";
        }
        if ("ALREADY_EXISTS".equals(code)) {
            return "This player is already in the team.";
        }
        return FriendlyErrors.message("Couldn't answer the request.", e);
    }

    // ---------------------------------------------------------------
    // Section headers, loading and empty state
    // ---------------------------------------------------------------

    private void updateSections() {
        int friendCount = countVisible(friendRequestsContainer);
        int teamCount = countVisible(teamRequestsContainer);

        friendRequestsHeader.setText("Friend requests (" + friendCount + ")");
        teamRequestsHeader.setText("Team join requests (" + teamCount + ")");

        int total = friendCount + teamCount;
        textNotificationsCount.setText(total == 1 ? "1 new" : total + " new");
        textNotificationsCount.setVisibility(total > 0 ? View.VISIBLE : View.GONE);

        friendRequestsHeader.setVisibility(friendCount > 0 ? View.VISIBLE : View.GONE);
        friendRequestsContainer.setVisibility(friendCount > 0 ? View.VISIBLE : View.GONE);
        teamRequestsHeader.setVisibility(teamCount > 0 ? View.VISIBLE : View.GONE);
        teamRequestsContainer.setVisibility(teamCount > 0 ? View.VISIBLE : View.GONE);

        boolean allLoaded = friendRequestsLoaded && teamRequestsLoaded;
        boolean empty = friendCount == 0 && teamCount == 0;

        textLoading.setVisibility(!allLoaded && empty ? View.VISIBLE : View.GONE);
        textEmptyState.setVisibility(allLoaded && empty ? View.VISIBLE : View.GONE);
    }

    private static int countVisible(LinearLayout container) {
        int count = 0;
        for (int i = 0; i < container.getChildCount(); i++) {
            if (container.getChildAt(i).getVisibility() == View.VISIBLE) {
                count++;
            }
        }
        return count;
    }
}
