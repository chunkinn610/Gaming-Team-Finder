package com.example.gamingteamfinder;

import androidx.core.content.ContextCompat;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.widget.PopupMenu;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ListenerRegistration;

import com.example.gamingteamfinder.profile.AvatarInitials;
import com.example.gamingteamfinder.messages.ChatDayId;
import com.example.gamingteamfinder.messages.ChatErrors;
import com.example.gamingteamfinder.messages.ChatTimeline;
import com.example.gamingteamfinder.messages.ChatDeletion;
import com.example.gamingteamfinder.messages.FriendshipSince;
import com.example.gamingteamfinder.messages.safety.BlockRepository;
import com.example.gamingteamfinder.messages.safety.BlockStatus;
import com.example.gamingteamfinder.messages.safety.PlayerSafetyDialogs;
import com.example.gamingteamfinder.messages.safety.ReportPlayerDialog;
import com.example.gamingteamfinder.messages.safety.ReportRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class ConversationActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String friendUid;
    private String friendName;
    private String conversationId;

    private TextView textFriendAvatar;
    private TextView textFriendName;
    private TextView textFriendStatus;
    private TextView textStartConversation;

    private EditText editMessage;
    private Button buttonSend;
    private LinearLayout conversationContainer;
    private ScrollView messagesScrollView;

    private boolean messageListenerStarted = false;
    private ListenerRegistration messageListenerRegistration;
    private ListenerRegistration friendStatusListener;
    private ListenerRegistration readReceiptListener;
    private Timestamp friendLastReadAt;

    // Start of the current friendship. Messages before it belong to an
    // earlier friendship and are hidden, so the chat starts fresh.
    private Timestamp friendsSince;

    // When I used "Delete chat" (only for me). Older messages are hidden.
    private Timestamp myDeletedAt;

    // updatedAt of the conversation document when it was opened
    private Timestamp conversationUpdatedAt;
    private boolean hasRenderedMessage = false;
    private int messageLoadVersion = 0;

    // Messages already loaded, by day document id
    private final Map<String, java.util.List<com.google.firebase.firestore.DocumentSnapshot>> loadedDayMessages =
            new HashMap<>();
    private final Map<String, Integer> latestDayRequest = new HashMap<>();
    private int dayRequestCounter = 0;
    private boolean isConversationVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversation);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        View buttonBack =
                findViewById(R.id.buttonBack);

        buttonSend =
                findViewById(R.id.buttonSend);

        editMessage =
                findViewById(R.id.editMessage);

        conversationContainer =
                findViewById(R.id.conversationContainer);

        messagesScrollView =
                findViewById(R.id.messagesScrollView);

        textStartConversation =
                findViewById(R.id.textStartConversation);

        textFriendAvatar =
                findViewById(R.id.textFriendAvatar);

        textFriendName =
                findViewById(R.id.textFriendName);

        textFriendStatus =
                findViewById(R.id.textFriendStatus);


        friendUid =
                getIntent().getStringExtra("FRIEND_UID");

        friendName =
                getIntent().getStringExtra("FRIEND_NAME");


        buttonBack.setOnClickListener(v -> {

            Intent intent = new Intent(
                    ConversationActivity.this,
                    MessagesActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);
            finish();
        });


        if (friendName != null
                && !friendName.trim().isEmpty()) {

            textFriendName.setText(friendName);

            textFriendAvatar.setText(
                    getInitials(friendName)
            );
        }


        if (friendUid != null
                && !friendUid.isEmpty()) {

            loadFriendshipThenPrepare();
            checkBlockStatus();
        }

        findViewById(R.id.buttonConversationMenu)
                .setOnClickListener(this::showConversationMenu);


        buttonSend.setOnClickListener(v ->
                sendMessage()
        );
    }


    // Header menu: view the player's profile, block or report them
    private void showConversationMenu(View anchor) {

        if (friendUid == null || friendUid.isEmpty()) {
            return;
        }

        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "View profile");
        menu.getMenu().add(0, 2, 1, "Block player");
        menu.getMenu().add(0, 3, 2, "Report player");
        menu.getMenu().add(0, 4, 3, "Delete chat");

        menu.setOnMenuItemClickListener(item -> {

            if (item.getItemId() == 1) {

                Intent intent = new Intent(this, PlayerDetailActivity.class);
                intent.putExtra("PLAYER_UID", friendUid);
                startActivity(intent);
                return true;
            }

            if (item.getItemId() == 2) {

                PlayerSafetyDialogs.confirmBlock(
                        this,
                        friendUid,
                        friendName,
                        this::goBackToMessages
                );
                return true;
            }

            if (item.getItemId() == 4) {

                confirmDeleteChat();
                return true;
            }

            if (item.getItemId() == 3) {

                ReportPlayerDialog.show(
                        this,
                        friendUid,
                        friendName,
                        ReportRepository.SOURCE_CONVERSATION
                );
                return true;
            }

            return false;
        });

        menu.show();
    }

    // "user1" or "user2": my side of this conversation (sorted uids)
    private String mySide() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        return currentUser != null && currentUser.getUid().compareTo(friendUid) < 0
                ? "user1"
                : "user2";
    }

    // Delete chat, only for me: older messages are hidden on my side,
    // the other player still sees them
    private void confirmDeleteChat() {

        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete chat?")
                .setMessage("The messages will be removed from your side only. "
                        + (friendName == null || friendName.trim().isEmpty() ? "Your friend" : friendName.trim())
                        + " will still see them. New messages will still arrive.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteChatForMe())
                .show();
    }

    private void deleteChatForMe() {

        if (conversationId == null) {
            goBackToMessages();
            return;
        }

        String side = mySide();
        Map<String, Object> update = new HashMap<>();
        update.put(ChatDeletion.field(side), FieldValue.serverTimestamp());
        update.put(side + "UnreadCount", 0L);

        db.collection("conversations")
                .document(conversationId)
                .update(update)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Chat deleted", Toast.LENGTH_SHORT).show();
                    goBackToMessages();
                })
                .addOnFailureListener(e -> {
                    if (e instanceof com.google.firebase.firestore.FirebaseFirestoreException
                            && ((com.google.firebase.firestore.FirebaseFirestoreException) e).getCode()
                            == com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND) {
                        // No messages yet: nothing to delete
                        goBackToMessages();
                        return;
                    }
                    Toast.makeText(this, "Could not delete the chat. Try again.",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void goBackToMessages() {

        Intent intent = new Intent(this, MessagesActivity.class);
        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );
        startActivity(intent);
        finish();
    }

    // Blocked players cannot message each other: turn off the input box
    private void checkBlockStatus() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        BlockRepository.checkStatus(
                db,
                currentUser.getUid(),
                friendUid,
                status -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (status == BlockStatus.BLOCKED_BY_ME
                            || status == BlockStatus.BLOCKED_ME) {

                        editMessage.setEnabled(false);
                        buttonSend.setEnabled(false);
                        buttonSend.setAlpha(0.5f);
                        editMessage.setHint("You can't message this player.");
                    }
                }
        );
    }

    // Load when the friendship started before showing any message
    private void loadFriendshipThenPrepare() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            prepareConversation();
            return;
        }

        FriendshipSince.load(
                db,
                currentUser.getUid(),
                friendUid,
                since -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    friendsSince = since;
                    prepareConversation();
                }
        );
    }

    // True when the last message in this chat is from an earlier friendship
    private boolean isConversationFromOldFriendship() {
        return FriendshipSince.isBeforeFriendship(
                conversationUpdatedAt,
                friendsSince
        );
    }

    private void prepareConversation() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String currentUid =
                currentUser.getUid();

        if (currentUid.compareTo(friendUid) < 0) {

            conversationId =
                    currentUid + "_" + friendUid;

        } else {

            conversationId =
                    friendUid + "_" + currentUid;
        }


        db.collection("conversations")
                .document(conversationId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isConversationVisible) {
                        return;
                    }

                    if (document.exists()) {

                        conversationUpdatedAt =
                                document.getTimestamp("updatedAt");

                        myDeletedAt = document.getTimestamp(
                                ChatDeletion.field(mySide()));

                        markConversationAsRead();
                        startMessageListener();
                    }
                });
    }

    @Override
    protected void onStart() {
        super.onStart();

        isConversationVisible = true;

        startFriendStatusListener();
        startReadReceiptListener();

        if (conversationId != null
                && !messageListenerStarted) {

            startMessageListener();
            markConversationAsRead();
        }
    }

    @Override
    protected void onStop() {

        isConversationVisible = false;

        if (messageListenerRegistration != null) {

            messageListenerRegistration.remove();
            messageListenerRegistration = null;
        }

        if (friendStatusListener != null) {

            friendStatusListener.remove();
            friendStatusListener = null;
        }
        if (readReceiptListener != null) {

            readReceiptListener.remove();
            readReceiptListener = null;
        }

        messageListenerStarted = false;

        // Stop any old async message load
        messageLoadVersion++;

        super.onStop();
    }
    private void sendMessage() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (currentUser == null) {

            Toast.makeText(
                    this,
                    "Please log in first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        if (friendUid == null
                || friendUid.isEmpty()) {

            return;
        }


        String messageText =
                editMessage
                        .getText()
                        .toString()
                        .trim();


        if (messageText.isEmpty()) {
            return;
        }


        String currentUid =
                currentUser.getUid();


        // Create conversation ID
        if (conversationId == null) {

            if (currentUid.compareTo(friendUid) < 0) {

                conversationId =
                        currentUid + "_" + friendUid;

            } else {

                conversationId =
                        friendUid + "_" + currentUid;
            }
        }


        // Current day ID
        String dayId = ChatDayId.today();


        db.collection("users")
                .document(currentUid)
                .get()
                .addOnSuccessListener(currentUserDocument -> {

                    String currentName =
                            currentUserDocument.getString(
                                    "displayName"
                            );


                    if (currentName == null
                            || currentName.trim().isEmpty()) {

                        currentName = "Player";
                    }


                    String safeFriendName =
                            friendName;


                    if (safeFriendName == null
                            || safeFriendName.trim().isEmpty()) {

                        safeFriendName = "Player";
                    }


                    String user1Uid;
                    String user1Name;

                    String user2Uid;
                    String user2Name;


                    if (currentUid.compareTo(friendUid) < 0) {

                        user1Uid = currentUid;
                        user1Name = currentName;

                        user2Uid = friendUid;
                        user2Name = safeFriendName;

                    } else {

                        user1Uid = friendUid;
                        user1Name = safeFriendName;

                        user2Uid = currentUid;
                        user2Name = currentName;
                    }


                    // Determine who is sending
                    String sender;

                    if (currentUid.equals(user1Uid)) {

                        sender = "user1";

                    } else {

                        sender = "user2";
                    }

                    String unreadField;

                    if (currentUid.equals(user1Uid)) {

                        unreadField = "user2UnreadCount";

                    } else {

                        unreadField = "user1UnreadCount";
                    }


                    // =========================
                    // Conversation summary
                    // =========================

                    Map<String, Object> conversation =
                            new HashMap<>();


                    conversation.put(
                            "members",
                            Arrays.asList(
                                    user1Uid,
                                    user2Uid
                            )
                    );

                    conversation.put(
                            "user1Uid",
                            user1Uid
                    );

                    conversation.put(
                            "user1Name",
                            user1Name
                    );

                    conversation.put(
                            "user2Uid",
                            user2Uid
                    );

                    conversation.put(
                            "user2Name",
                            user2Name
                    );
                    conversation.put(
                            "lastMessageSenderUid",
                            currentUid
                    );

                    conversation.put(
                            "updatedAt",
                            FieldValue.serverTimestamp()
                    );

                    if (isConversationFromOldFriendship()) {

                        // First message after becoming friends again:
                        // start both unread counts fresh
                        String ownUnreadField =
                                unreadField.equals("user1UnreadCount")
                                        ? "user2UnreadCount"
                                        : "user1UnreadCount";

                        conversation.put(unreadField, 1L);
                        conversation.put(ownUnreadField, 0L);

                    } else {

                        conversation.put(
                                unreadField,
                                FieldValue.increment(1)
                        );
                    }


                    String finalSender =
                            sender;


                    // Save conversation
                    db.collection("conversations")
                            .document(conversationId)
                            .set(
                                    conversation,
                                    SetOptions.merge()
                            )
                            .addOnSuccessListener(unused -> {

                                // The chat now belongs to the current friendship
                                conversationUpdatedAt = null;

                                // =========================
                                // Message
                                // =========================

                                Map<String, Object> message =
                                        new HashMap<>();

                                message.put(
                                        "sender",
                                        finalSender
                                );

                                message.put(
                                        "text",
                                        messageText
                                );

                                message.put(
                                        "createdAt",
                                        FieldValue.serverTimestamp()
                                );


                                db.collection("conversations")
                                        .document(conversationId)
                                        .collection("days")
                                        .document(dayId)
                                        .collection("messages")
                                        .add(message)
                                        .addOnSuccessListener(messageDocument -> {

                                            // =========================
                                            // Day document
                                            // =========================

                                            Map<String, Object> dayData =
                                                    new HashMap<>();

                                            dayData.put(
                                                    "date",
                                                    dayId
                                            );

                                            dayData.put(
                                                    "lastMessage",
                                                    messageText
                                            );

                                            dayData.put(
                                                    "updatedAt",
                                                    FieldValue.serverTimestamp()
                                            );


                                            db.collection("conversations")
                                                    .document(conversationId)
                                                    .collection("days")
                                                    .document(dayId)
                                                    .set(
                                                            dayData,
                                                            SetOptions.merge()
                                                    )
                                                    .addOnSuccessListener(dayUnused -> {

                                                        editMessage.setText("");

                                                        if (!messageListenerStarted) {
                                                            startMessageListener();
                                                        }

                                                    })
                                                    .addOnFailureListener(e -> {

                                                        Toast.makeText(
                                                                ConversationActivity.this,
                                                                ChatErrors.sendFailure(e),
                                                                Toast.LENGTH_LONG
                                                        ).show();

                                                    });

                                        })
                                        .addOnFailureListener(e -> {

                                            Toast.makeText(
                                                    ConversationActivity.this,
                                                    ChatErrors.sendFailure(e),
                                                    Toast.LENGTH_LONG
                                            ).show();

                                        });

                            })
                            .addOnFailureListener(e -> {

                                Toast.makeText(
                                        ConversationActivity.this,
                                        ChatErrors.sendFailure(e),
                                        Toast.LENGTH_LONG
                                ).show();

                            });

                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            ConversationActivity.this,
                            "Failed to load your profile.",
                            Toast.LENGTH_SHORT
                    ).show();

                });
    }

    private void startMessageListener() {

        if (!isConversationVisible
                || messageListenerStarted
                || conversationId == null) {

            return;
        }

        messageListenerStarted = true;

        // A day document changes every time a message is sent that day,
        // so only the days that changed need their messages loaded again.
        messageListenerRegistration =
                db.collection("conversations")
                        .document(conversationId)
                        .collection("days")
                        .addSnapshotListener((daySnapshots, error) -> {

                    if (error != null
                            || daySnapshots == null) {

                        return;
                    }

                    // Every refresh gets a new version
                    int currentLoadVersion =
                            ++messageLoadVersion;

                    java.util.Set<String> currentDays =
                            new java.util.HashSet<>();

                    java.util.List<com.google.firebase.firestore.DocumentSnapshot> daysToLoad =
                            new java.util.ArrayList<>();

                    for (com.google.firebase.firestore.DocumentSnapshot day
                            : daySnapshots.getDocuments()) {

                        currentDays.add(day.getId());

                        if (!loadedDayMessages.containsKey(day.getId())) {
                            daysToLoad.add(day);
                        }
                    }

                    for (com.google.firebase.firestore.DocumentChange change
                            : daySnapshots.getDocumentChanges()) {

                        com.google.firebase.firestore.DocumentSnapshot day =
                                change.getDocument();

                        if (change.getType()
                                != com.google.firebase.firestore.DocumentChange.Type.REMOVED
                                && loadedDayMessages.containsKey(day.getId())) {

                            daysToLoad.add(day);
                        }
                    }

                    loadedDayMessages.keySet().retainAll(currentDays);

                    loadChangedDays(
                            daysToLoad,
                            currentLoadVersion
                    );
                });
    }

    private void loadChangedDays(
            java.util.List<com.google.firebase.firestore.DocumentSnapshot> days,
            int loadVersion
    ) {

        java.util.List<com.google.android.gms.tasks.Task<com.google.firebase.firestore.QuerySnapshot>> tasks =
                new java.util.ArrayList<>();

        java.util.List<Integer> requestNumbers =
                new java.util.ArrayList<>();

        for (com.google.firebase.firestore.DocumentSnapshot day : days) {

            int requestNumber = ++dayRequestCounter;
            latestDayRequest.put(day.getId(), requestNumber);
            requestNumbers.add(requestNumber);

            tasks.add(
                    day.getReference()
                            .collection("messages")
                            .orderBy(
                                    "createdAt",
                                    Query.Direction.ASCENDING
                            )
                            .get()
            );
        }

        com.google.android.gms.tasks.Tasks.whenAllComplete(tasks)
                .addOnCompleteListener(done -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    for (int i = 0; i < days.size(); i++) {

                        com.google.android.gms.tasks.Task<com.google.firebase.firestore.QuerySnapshot> task =
                                tasks.get(i);

                        String dayId = days.get(i).getId();
                        Integer latest = latestDayRequest.get(dayId);

                        // Keep what was loaded before if this day failed,
                        // and never let an older load replace a newer one
                        if (task.isSuccessful()
                                && task.getResult() != null
                                && latest != null
                                && latest.equals(requestNumbers.get(i))) {

                            loadedDayMessages.put(
                                    dayId,
                                    task.getResult().getDocuments()
                            );
                        }
                    }

                    // A newer refresh started while this one was loading
                    if (loadVersion != messageLoadVersion) {
                        return;
                    }

                    renderMessages();
                });
    }

    private static java.util.Date sentAt(
            com.google.firebase.firestore.DocumentSnapshot message
    ) {
        Timestamp createdAt = message.getTimestamp("createdAt");
        return createdAt == null ? null : createdAt.toDate();
    }

    // Show every loaded message in the order it was sent
    private void renderMessages() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String currentSender =
                currentUser.getUid().compareTo(friendUid) < 0
                        ? "user1"
                        : "user2";

        java.util.List<com.google.firebase.firestore.DocumentSnapshot> visibleMessages =
                new java.util.ArrayList<>();

        for (java.util.List<com.google.firebase.firestore.DocumentSnapshot> dayMessages
                : loadedDayMessages.values()) {

            for (com.google.firebase.firestore.DocumentSnapshot document : dayMessages) {

                // Hide messages from an earlier friendship, and messages
                // from before I deleted the chat
                Timestamp createdAt = document.getTimestamp("createdAt");
                if (document.getString("text") != null
                        && !FriendshipSince.isBeforeFriendship(createdAt, friendsSince)
                        && !ChatDeletion.isDeleted(
                        createdAt == null ? null : createdAt.toDate(),
                        myDeletedAt == null ? null : myDeletedAt.toDate())) {

                    visibleMessages.add(document);
                }
            }
        }

        conversationContainer.removeAllViews();
        hasRenderedMessage = false;

        java.util.Date previous = null;

        for (com.google.firebase.firestore.DocumentSnapshot document
                : ChatTimeline.sortByTime(visibleMessages, ConversationActivity::sentAt)) {

            java.util.Date time = sentAt(document);

            if (ChatTimeline.startsNewDay(previous, time, java.util.TimeZone.getDefault())) {
                addDateSeparator(document.getTimestamp("createdAt"));
            }

            if (time != null) {
                previous = time;
            }

            addMessageBubble(
                    document.getString("text"),
                    currentSender.equals(document.getString("sender")),
                    document.getTimestamp("createdAt")
            );

            hasRenderedMessage = true;
        }

        if (!hasRenderedMessage) {
            conversationContainer.addView(
                    textStartConversation
            );
        }

        updateSeenReceipt();

        messagesScrollView.post(() ->
                messagesScrollView.fullScroll(
                        ScrollView.FOCUS_DOWN
                )
        );

        markConversationAsRead();
    }

    private void addMessageBubble(
            String message,
            boolean isMine,
            Timestamp createdAt
    ) {

        LinearLayout messageGroup =
                new LinearLayout(this);

        messageGroup.setOrientation(
                LinearLayout.VERTICAL
        );


        LinearLayout.LayoutParams groupParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );


        if (isMine) {

            groupParams.gravity =
                    Gravity.END;

            groupParams.setMargins(
                    dp(60),
                    dp(5),
                    0,
                    dp(7)
            );

        } else {

            groupParams.gravity =
                    Gravity.START;

            groupParams.setMargins(
                    0,
                    dp(5),
                    dp(60),
                    dp(7)
            );
        }

        messageGroup.setLayoutParams(
                groupParams
        );

        if (isMine && createdAt != null) {

            messageGroup.setTag(
                    createdAt
            );
        }


        // Message bubble
        TextView bubble =
                new TextView(this);

        bubble.setText(message);
        bubble.setTextSize(15);

        bubble.setPadding(
                dp(14),
                dp(10),
                dp(14),
                dp(10)
        );


        GradientDrawable background =
                new GradientDrawable();

        // Rounded bubble with a small corner on the sender's side
        float round = dp(18);
        float small = dp(4);
        background.setCornerRadii(isMine
                ? new float[]{round, round, round, round, small, small, round, round}
                : new float[]{round, round, round, round, round, round, small, small});


        if (isMine) {

            background.setColor(
                    ContextCompat.getColor(ConversationActivity.this, R.color.gtf_primary)
            );

            bubble.setTextColor(
                    ContextCompat.getColor(ConversationActivity.this, R.color.gtf_on_primary)
            );

        } else {

            background.setColor(
                    ContextCompat.getColor(ConversationActivity.this, R.color.gtf_surface)
            );

            background.setStroke(
                    dp(1),
                    ContextCompat.getColor(ConversationActivity.this, R.color.gtf_border)
            );

            bubble.setTextColor(
                    ContextCompat.getColor(ConversationActivity.this, R.color.gtf_text)
            );
        }

        bubble.setBackground(background);


        // Time under message
        TextView timeText =
                new TextView(this);

        timeText.setText(
                formatMessageTime(createdAt)
        );

        timeText.setTextSize(11);

        timeText.setTextColor(
                ContextCompat.getColor(ConversationActivity.this, R.color.gtf_text_muted)
        );

        timeText.setPadding(
                dp(6),
                dp(2),
                dp(6),
                0
        );


        if (isMine) {

            timeText.setGravity(
                    Gravity.END
            );

        } else {

            timeText.setGravity(
                    Gravity.START
            );
        }


        messageGroup.addView(bubble);
        messageGroup.addView(timeText);

        conversationContainer.addView(
                messageGroup
        );
    }
    private String formatMessageTime(
            Timestamp timestamp
    ) {

        if (timestamp == null) {
            return "";
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "h:mm a",
                        Locale.getDefault()
                );

        return formatter.format(
                timestamp.toDate()
        );
    }


    private void addDateSeparator(
            Timestamp timestamp
    ) {

        if (timestamp == null) {
            return;
        }

        Calendar now =
                Calendar.getInstance();

        Calendar messageDate =
                Calendar.getInstance();

        messageDate.setTime(
                timestamp.toDate()
        );

        String label;


        // Today
        if (now.get(Calendar.YEAR)
                == messageDate.get(Calendar.YEAR)

                && now.get(Calendar.DAY_OF_YEAR)
                == messageDate.get(Calendar.DAY_OF_YEAR)) {

            label = "Today";

        } else {

            Calendar yesterday =
                    Calendar.getInstance();

            yesterday.add(
                    Calendar.DAY_OF_YEAR,
                    -1
            );


            // Yesterday
            if (yesterday.get(Calendar.YEAR)
                    == messageDate.get(Calendar.YEAR)

                    && yesterday.get(Calendar.DAY_OF_YEAR)
                    == messageDate.get(Calendar.DAY_OF_YEAR)) {

                label = "Yesterday";

            } else {

                SimpleDateFormat dateFormat =
                        new SimpleDateFormat(
                                "M/d/yyyy",
                                Locale.getDefault()
                        );

                label = dateFormat.format(
                        timestamp.toDate()
                );
            }
        }


        TextView dateText =
                new TextView(this);

        dateText.setText(label);

        dateText.setTextSize(12);

        dateText.setTextColor(
                ContextCompat.getColor(ConversationActivity.this, R.color.gtf_text_muted)
        );

        dateText.setGravity(
                Gravity.CENTER
        );

        dateText.setPadding(
                0,
                dp(16),
                0,
                dp(10)
        );

        conversationContainer.addView(
                dateText
        );
    }

    private void markConversationAsRead() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (!isConversationVisible
                || currentUser == null
                || conversationId == null) {

            return;
        }


        String currentUid =
                currentUser.getUid();


        db.collection("conversations")
                .document(conversationId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isConversationVisible) {
                        return;
                    }

                    if (!document.exists()) {
                        return;
                    }

                    String user1Uid =
                            document.getString("user1Uid");

                    String unreadField;
                    String lastReadField;


                    if (currentUid.equals(user1Uid)) {

                        unreadField =
                                "user1UnreadCount";

                        lastReadField =
                                "user1LastReadAt";

                    } else {

                        unreadField =
                                "user2UnreadCount";

                        lastReadField =
                                "user2LastReadAt";
                    }


                    Map<String, Object> readUpdates =
                            new HashMap<>();

                    readUpdates.put(
                            unreadField,
                            0L
                    );

                    readUpdates.put(
                            lastReadField,
                            FieldValue.serverTimestamp()
                    );


                    db.collection("conversations")
                            .document(conversationId)
                            .update(readUpdates);
                });
    }

    private void startReadReceiptListener() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (!isConversationVisible
                || currentUser == null
                || conversationId == null) {

            return;
        }


        if (readReceiptListener != null) {
            return;
        }


        String currentUid =
                currentUser.getUid();


        readReceiptListener =
                db.collection("conversations")
                        .document(conversationId)
                        .addSnapshotListener(
                                (document, error) -> {

                                    if (error != null
                                            || document == null
                                            || !document.exists()) {

                                        return;
                                    }


                                    String user1Uid =
                                            document.getString(
                                                    "user1Uid"
                                            );


                                    String friendLastReadField;


                                    if (currentUid.equals(user1Uid)) {

                                        friendLastReadField =
                                                "user2LastReadAt";

                                    } else {

                                        friendLastReadField =
                                                "user1LastReadAt";
                                    }


                                    friendLastReadAt =
                                            document.getTimestamp(
                                                    friendLastReadField
                                            );


                                    updateSeenReceipt();
                                }
                        );
    }

    private void updateSeenReceipt() {

        LinearLayout seenMessageGroup = null;

        Timestamp latestSeenTime = null;


        for (int i = 0;
             i < conversationContainer.getChildCount();
             i++) {

            View child =
                    conversationContainer.getChildAt(i);

            Object tag =
                    child.getTag();


            if (!(child instanceof LinearLayout)
                    || !(tag instanceof Timestamp)) {

                continue;
            }


            LinearLayout messageGroup =
                    (LinearLayout) child;


            // Remove old Seen text if there is one
            while (messageGroup.getChildCount() > 2) {

                messageGroup.removeViewAt(
                        messageGroup.getChildCount() - 1
                );
            }


            Timestamp messageTime =
                    (Timestamp) tag;


            if (friendLastReadAt != null
                    && messageTime.compareTo(
                    friendLastReadAt
            ) <= 0) {

                if (latestSeenTime == null
                        || messageTime.compareTo(
                        latestSeenTime
                ) > 0) {

                    latestSeenTime =
                            messageTime;

                    seenMessageGroup =
                            messageGroup;
                }
            }
        }


        if (seenMessageGroup == null) {
            return;
        }


        TextView seenText =
                new TextView(this);

        seenText.setText("Seen");

        seenText.setTextSize(11);

        seenText.setTextColor(
                ContextCompat.getColor(ConversationActivity.this, R.color.gtf_primary)
        );

        seenText.setGravity(
                Gravity.END
        );

        seenText.setPadding(
                dp(6),
                dp(1),
                dp(6),
                0
        );


        seenMessageGroup.addView(
                seenText
        );
    }

    private void startFriendStatusListener() {

        if (friendUid == null
                || friendUid.isEmpty()) {

            return;
        }


        if (friendStatusListener != null) {

            friendStatusListener.remove();
            friendStatusListener = null;
        }


        friendStatusListener =
                db.collection("users")
                        .document(friendUid)
                        .addSnapshotListener(
                                (document, error) -> {

                                    if (error != null
                                            || document == null
                                            || !document.exists()) {

                                        return;
                                    }


                                    Boolean onlineValue =
                                            document.getBoolean(
                                                    "isOnline"
                                            );

                                    boolean isOnline =
                                            Boolean.TRUE.equals(
                                                    onlineValue
                                            );


                                    if (isOnline) {

                                        textFriendStatus.setText(
                                                "● Online"
                                        );

                                        textFriendStatus.setTextColor(
                                                ContextCompat.getColor(ConversationActivity.this, R.color.gtf_success)
                                        );

                                    } else {

                                        textFriendStatus.setText(
                                                "● Offline"
                                        );

                                        textFriendStatus.setTextColor(
                                                ContextCompat.getColor(ConversationActivity.this, R.color.gtf_text_muted)
                                        );
                                    }
                                }
                        );
    }


    private String getInitials(String displayName) {
        return AvatarInitials.of(displayName);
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