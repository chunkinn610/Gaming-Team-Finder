package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import com.example.gamingteamfinder.profile.ProfileText;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import android.view.View;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;

import com.example.gamingteamfinder.friends.FriendRequestHelper;
import com.example.gamingteamfinder.friends.FriendRequestStatus;
import com.example.gamingteamfinder.messages.ChatLauncher;
import com.example.gamingteamfinder.messages.safety.BlockRepository;
import com.example.gamingteamfinder.messages.safety.BlockStatus;
import com.example.gamingteamfinder.messages.safety.PlayerSafetyDialogs;
import com.example.gamingteamfinder.messages.safety.ReportPlayerDialog;
import com.example.gamingteamfinder.messages.safety.ReportRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;

public class PlayerDetailActivity extends AppCompatActivity {

    private String requestId;
    private boolean fromNotification;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String playerUid;

    private Button buttonRequestAdd;
    private Button buttonMessagePlayer;
    private String playerDisplayName;

    private boolean fromFriends;
    private LinearLayout safetyActionsRow;
    private TextView buttonBlockPlayer;
    private BlockStatus blockStatus = BlockStatus.UNKNOWN;

    private TextView textDetailName;
    private TextView textDetailSummary;
    private TextView textDetailAvatar;
    private TextView textDetailRegion;
    private TextView textDetailAbout;
    private TextView textDetailAvailability;
    private TextView textDetailRiotId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player_detail);
        BottomNavBar.bindLfgButton(this);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        textDetailName = findViewById(R.id.textDetailName);
        textDetailSummary = findViewById(R.id.textDetailSummary);
        textDetailAvatar = findViewById(R.id.textDetailAvatar);
        textDetailRegion = findViewById(R.id.textDetailRegion);
        textDetailAbout = findViewById(R.id.textDetailAbout);
        textDetailAvailability = findViewById(R.id.textDetailAvailability);
        textDetailRiotId = findViewById(R.id.textDetailRiotId);

        Button buttonClose = findViewById(R.id.buttonClose);
        buttonRequestAdd = findViewById(R.id.buttonRequestAdd);
        buttonMessagePlayer = findViewById(R.id.buttonMessagePlayer);
        buttonMessagePlayer.setOnClickListener(v -> openChat());

        safetyActionsRow = findViewById(R.id.safetyActionsRow);
        buttonBlockPlayer = findViewById(R.id.buttonBlockPlayer);
        buttonBlockPlayer.setOnClickListener(v -> onBlockClicked());

        findViewById(R.id.buttonReportPlayer).setOnClickListener(v ->
                ReportPlayerDialog.show(
                        this,
                        playerUid,
                        playerDisplayName,
                        ReportRepository.SOURCE_PROFILE
                )
        );
        fromFriends =
                getIntent().getBooleanExtra(
                        "FROM_FRIENDS",
                        false
                );


        ImageButton buttonHome = findViewById(R.id.buttonHome);
        ImageButton buttonSearch = findViewById(R.id.buttonSearch);
        ImageButton buttonMessages = findViewById(R.id.buttonMessages);
        ImageButton buttonProfile = findViewById(R.id.buttonProfile);

        buttonHome.setOnClickListener(v -> {
            Intent intent = new Intent(
                    PlayerDetailActivity.this,
                    HomeActivity.class
            );
            startActivity(intent);
        });

        buttonSearch.setOnClickListener(v -> {
            Intent intent = new Intent(
                    PlayerDetailActivity.this,
                    SearchPlayerActivity.class
            );
            startActivity(intent);
        });

        buttonMessages.setOnClickListener(v -> {
            Intent intent = new Intent(
                    PlayerDetailActivity.this,
                    MessagesActivity.class
            );
            startActivity(intent);
        });

        buttonProfile.setOnClickListener(v -> {
            Intent intent = new Intent(
                    PlayerDetailActivity.this,
                    ProfileActivity.class
            );
            startActivity(intent);
        });

        fromNotification =
                getIntent().getBooleanExtra(
                        "FROM_NOTIFICATION",
                        false
                );

        buttonClose.setOnClickListener(v -> finish());

        if (fromFriends) {

            // Already friends, hide Add button
            buttonRequestAdd.setVisibility(View.GONE);

            // Remove the extra right margin from Close
            LinearLayout.LayoutParams closeParams =
                    (LinearLayout.LayoutParams)
                            buttonClose.getLayoutParams();

            closeParams.setMarginEnd(0);

            buttonClose.setLayoutParams(closeParams);

        } else if (fromNotification) {

            buttonRequestAdd.setText("Accept");

            buttonRequestAdd.setOnClickListener(v ->
                    acceptPlayerRequest()
            );

        }

        playerUid = getIntent().getStringExtra("PLAYER_UID");

        requestId = getIntent().getStringExtra("REQUEST_ID");


        if (playerUid == null || playerUid.isEmpty()) {

            Toast.makeText(
                    this,
                    "Player could not be loaded.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        loadPlayer(playerUid);

        refreshBlockState();
    }

    // Check blocks first. A block overrides the friend request and
    // Message buttons; otherwise continue with the normal friend status.
    private void refreshBlockState() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null || currentUser.getUid().equals(playerUid)) {
            safetyActionsRow.setVisibility(View.GONE);
            refreshFriendButtons();
            return;
        }

        if (!fromFriends && !fromNotification) {
            showRequestButton("Checking...", false);
        }

        BlockRepository.checkStatus(
                db,
                currentUser.getUid(),
                playerUid,
                status -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    applyBlockStatus(status);
                }
        );
    }

    private void applyBlockStatus(BlockStatus status) {

        blockStatus = status;

        safetyActionsRow.setVisibility(View.VISIBLE);

        buttonBlockPlayer.setText(
                status == BlockStatus.BLOCKED_BY_ME ? "Unblock" : "Block"
        );

        if (status == BlockStatus.BLOCKED_BY_ME) {
            showMessageButton(false);
            showRequestButton("Blocked", false);
            return;
        }

        if (status == BlockStatus.BLOCKED_ME) {
            showMessageButton(false);
            showRequestButton("Unavailable", false);
            return;
        }

        refreshFriendButtons();
    }

    private void refreshFriendButtons() {

        if (fromFriends) {
            buttonRequestAdd.setVisibility(View.GONE);
            showMessageButton(true);
            return;
        }

        if (fromNotification) {
            showRequestButton("Accept", true);
            buttonRequestAdd.setOnClickListener(v -> acceptPlayerRequest());
            return;
        }

        refreshRequestButton();
    }

    private void onBlockClicked() {

        if (blockStatus == BlockStatus.BLOCKED_BY_ME) {
            PlayerSafetyDialogs.confirmUnblock(
                    this,
                    playerUid,
                    playerDisplayName,
                    this::refreshBlockState
            );
            return;
        }

        PlayerSafetyDialogs.confirmBlock(
                this,
                playerUid,
                playerDisplayName,
                () -> {
                    // The friendship is removed, so this is no longer a friend profile
                    fromFriends = false;
                    fromNotification = false;
                    refreshBlockState();
                }
        );
    }

    // Check friend/request status and update the button to match it
    private void refreshRequestButton() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            showRequestButton("Request to Add", true);
            buttonRequestAdd.setOnClickListener(v -> sendPlayerRequest());
            return;
        }

        showRequestButton("Checking...", false);

        FriendRequestHelper.checkStatus(
                db,
                currentUser.getUid(),
                playerUid,
                (status, incomingRequestId) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    applyRequestStatus(status, incomingRequestId);
                }
        );
    }

    private void applyRequestStatus(
            FriendRequestStatus status,
            String incomingRequestId
    ) {

        switch (status) {

            case SELF:
                buttonRequestAdd.setVisibility(View.GONE);
                showMessageButton(false);
                break;

            case FRIENDS:
                showRequestButton("Friends", false);
                showMessageButton(true);
                break;

            case REQUEST_SENT:
                showRequestButton("Request Sent", false);
                break;

            case REQUEST_RECEIVED:
                // The other player already asked: accept instead of
                // sending a second, crossed request
                showRequestButton("Accept Request", true);
                buttonRequestAdd.setOnClickListener(v -> {
                    requestId = incomingRequestId;
                    acceptPlayerRequest();
                });
                break;

            case CAN_SEND:
            case UNKNOWN:
            default:
                showRequestButton("Request to Add", true);
                buttonRequestAdd.setOnClickListener(v -> sendPlayerRequest());
                break;
        }
    }

    // Chat is only for friends, so the Message button follows the friend status
    private void showMessageButton(boolean visible) {
        buttonMessagePlayer.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void openChat() {

        if (playerUid == null || playerUid.isEmpty()) {
            return;
        }

        ChatLauncher.openChat(this, playerUid, playerDisplayName);
    }

    private void showRequestButton(String text, boolean enabled) {
        buttonRequestAdd.setVisibility(View.VISIBLE);
        buttonRequestAdd.setText(text);
        buttonRequestAdd.setEnabled(enabled);
        buttonRequestAdd.setAlpha(enabled ? 1f : 0.6f);
    }

    // Explain why a request could not be sent, based on the current status
    private void showSendFailure() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            toast("Please log in first.");
            return;
        }

        FriendRequestHelper.checkStatus(
                db,
                currentUser.getUid(),
                playerUid,
                (status, incomingRequestId) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    switch (status) {
                        case FRIENDS:
                            toast("You are already friends.");
                            break;
                        case REQUEST_SENT:
                            toast("Request already sent.");
                            break;
                        case REQUEST_RECEIVED:
                            toast("This player already sent you a request. Tap Accept Request.");
                            break;
                        default:
                            toast("Could not send request. Please check your connection and try again.");
                            break;
                    }

                    applyRequestStatus(status, incomingRequestId);
                }
        );
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void acceptPlayerRequest() {

        if (requestId == null || requestId.isEmpty()) {

            Toast.makeText(
                    this,
                    "Request could not be found.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {

            Toast.makeText(
                    this,
                    "Please log in first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String currentUid = currentUser.getUid();

        db.collection("playerRequests")
                .document(requestId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (!documentSnapshot.exists()) {

                        Toast.makeText(
                                PlayerDetailActivity.this,
                                "Request could not be found.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    String fromUid =
                            documentSnapshot.getString("fromUid");

                    String toUid =
                            documentSnapshot.getString("toUid");

                    if (fromUid == null || toUid == null) {

                        Toast.makeText(
                                PlayerDetailActivity.this,
                                "Invalid request.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    // Always create the same friend document ID
                    // no matter which user is A or B
                    String friendId;

                    if (fromUid.compareTo(toUid) < 0) {
                        friendId = fromUid + "_" + toUid;
                    } else {
                        friendId = toUid + "_" + fromUid;
                    }

                    db.collection("users")
                            .document(fromUid)
                            .get()
                            .addOnSuccessListener(fromUserDoc -> {

                                String fromName =
                                        ProfileText.displayNameOrDefault(fromUserDoc.getString("displayName"));

                                db.collection("users")
                                        .document(toUid)
                                        .get()
                                        .addOnSuccessListener(toUserDoc -> {

                                            String toName =
                                                    ProfileText.displayNameOrDefault(toUserDoc.getString("displayName"));

                                            Map<String, Object> friend =
                                                    new HashMap<>();

                                            // Keep UID list for searching/filtering friends later
                                            friend.put(
                                                    "members",
                                                    Arrays.asList(fromUid, toUid)
                                            );

                                            // Add readable usernames
                                            friend.put("user1Uid", fromUid);
                                            friend.put("user1Name", fromName);

                                            friend.put("user2Uid", toUid);
                                            friend.put("user2Name", toName);

                                            friend.put(
                                                    "createdAt",
                                                    FieldValue.serverTimestamp()
                                            );

                                            db.collection("friends")
                                                    .document(friendId)
                                                    .set(friend)
                                                    .addOnSuccessListener(unused -> {

                                                        db.collection("playerRequests")
                                                                .document(requestId)
                                                                .update("status", "accepted")
                                                                .addOnSuccessListener(unused2 -> {

                                                                    Toast.makeText(
                                                                            PlayerDetailActivity.this,
                                                                            "Player added!",
                                                                            Toast.LENGTH_SHORT
                                                                    ).show();

                                                                    finish();
                                                                });
                                                    })
                                                    .addOnFailureListener(e -> {

                                                        Toast.makeText(
                                                                PlayerDetailActivity.this,
                                                                "Failed: " + e.getMessage(),
                                                                Toast.LENGTH_LONG
                                                        ).show();
                                                    });
                                        });
                            });
                });
    }
    private void loadPlayer(String playerUid) {

        db.collection("users")
                .document(playerUid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        displayPlayer(documentSnapshot);

                    } else {

                        Toast.makeText(
                                PlayerDetailActivity.this,
                                "Player profile not found.",
                                Toast.LENGTH_SHORT
                        ).show();

                        finish();
                    }
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            PlayerDetailActivity.this,
                            "Failed to load player profile.",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    private void sendPlayerRequest() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {

            Toast.makeText(
                    this,
                    "Please log in first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String fromUid = currentUser.getUid();

        if (fromUid.equals(playerUid)) {

            Toast.makeText(
                    this,
                    "You cannot send a request to yourself.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String outgoingId = FriendRequestHelper.requestId(fromUid, playerUid);

        showRequestButton("Sending...", false);

        FriendRequestHelper.checkStatus(db, fromUid, playerUid, (status, incomingRequestId) -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (status == FriendRequestStatus.FRIENDS) {
                toast("You are already friends.");
                applyRequestStatus(status, null);
                return;
            }

            if (status == FriendRequestStatus.REQUEST_SENT) {
                toast("Request already sent.");
                applyRequestStatus(status, null);
                return;
            }

            if (status == FriendRequestStatus.REQUEST_RECEIVED) {
                toast("This player already sent you a request. Tap Accept Request.");
                applyRequestStatus(status, incomingRequestId);
                return;
            }

            writePlayerRequest(fromUid, outgoingId);
        });
    }

    private void writePlayerRequest(String fromUid, String outgoingId) {

        // Get sender profile
        db.collection("users")
                .document(fromUid)
                .get()
                .addOnSuccessListener(fromUserDoc -> {

                    String fromName =
                            ProfileText.displayNameOrDefault(fromUserDoc.getString("displayName"));

                    // Get receiver profile
                    db.collection("users")
                            .document(playerUid)
                            .get()
                            .addOnSuccessListener(toUserDoc -> {

                                String toName =
                                        ProfileText.displayNameOrDefault(toUserDoc.getString("displayName"));

                                Map<String, Object> request =
                                        new HashMap<>();

                                request.put("fromUid", fromUid);
                                request.put("fromName", fromName);

                                request.put("toUid", playerUid);
                                request.put("toName", toName);

                                request.put("status", "pending");

                                request.put(
                                        "createdAt",
                                        FieldValue.serverTimestamp()
                                );

                                db.collection("playerRequests")
                                        .document(outgoingId)
                                        .set(request)
                                        .addOnSuccessListener(unused -> {

                                            toast("Request sent!");
                                            applyRequestStatus(
                                                    FriendRequestStatus.REQUEST_SENT,
                                                    null
                                            );
                                        })
                                        .addOnFailureListener(e -> showSendFailure());
                            })
                            .addOnFailureListener(e -> showSendFailure());
                })
                .addOnFailureListener(e -> showSendFailure());
    }

    private void displayPlayer(DocumentSnapshot document) {

        String displayName = ProfileText.displayNameOrDefault(document.getString("displayName"));
        playerDisplayName = displayName;

        String game = getValue(
                document.getString("game")
        );

        String rank = getValue(
                document.getString("rank")
        );

        String role = getValue(
                document.getString("role")
        );

        String region = getValue(
                document.getString("region")
        );

        String about = getValue(
                document.getString("about")
        );

        String availability = getValue(
                document.getString("availability")
        );

        String riotId = getValue(
                document.getString("riotId")
        );

        textDetailName.setText(displayName);

        textDetailSummary.setText(
                game + " · " + rank + " · " + role
        );

        textDetailRegion.setText(
                "Region: " + region
        );

        textDetailAbout.setText(about);

        textDetailAvailability.setText(
                availability
        );

        textDetailRiotId.setText(riotId);

        textDetailAvatar.setText(
                getInitials(displayName)
        );
    }

    private String getValue(String value) {

        if (value == null || value.trim().isEmpty()) {
            return ProfileText.NOT_SET;
        }

        return value;
    }

    private String getInitials(String displayName) {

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
}