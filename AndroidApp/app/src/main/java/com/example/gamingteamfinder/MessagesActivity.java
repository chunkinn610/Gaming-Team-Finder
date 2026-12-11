package com.example.gamingteamfinder;

import com.example.gamingteamfinder.profile.AvatarInitials;
import com.example.gamingteamfinder.messages.ChatDeletion;
import com.example.gamingteamfinder.messages.FriendshipSince;
import com.example.gamingteamfinder.messages.team.MessagesTeamsTab;
import com.example.gamingteamfinder.navigation.BottomNavBar;

import androidx.core.content.ContextCompat;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import android.graphics.drawable.GradientDrawable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;

public class MessagesActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private LinearLayout messagesContainer;
    private MessagesTeamsTab teamsTab;
    private ListenerRegistration conversationsListener;
    private int messagesLoadVersion = 0;
    private final List<ListenerRegistration> friendStatusListeners =
            new ArrayList<>();
    private final Map<String, Boolean> seenStatuses =
            new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_messages);
        BottomNavBar.attach(this, BottomNavBar.Tab.MESSAGES);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        messagesContainer =
                findViewById(R.id.messagesContainer);

        teamsTab = new MessagesTeamsTab(this);

        View buttonBack =
                findViewById(R.id.buttonBack);

        buttonBack.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MessagesActivity.this,
                    HomeActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);
            finish();
        });

    }


    @Override
    protected void onResume() {
        super.onResume();

        startConversationListener();
        teamsTab.start();
    }

    @Override
    protected void onPause() {
        super.onPause();

        teamsTab.stop();

        if (conversationsListener != null) {

            conversationsListener.remove();
            conversationsListener = null;
        }

        clearFriendStatusListeners();

        messagesLoadVersion++;
    }


    private void startConversationListener() {

        FirebaseUser currentUser =
                mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }


        String currentUid =
                currentUser.getUid();


        if (conversationsListener != null) {

            conversationsListener.remove();
            conversationsListener = null;
        }


        conversationsListener =
                db.collection("conversations")
                        .whereArrayContains(
                                "members",
                                currentUid
                        )
                        .addSnapshotListener(
                                (conversationSnapshots, error) -> {

                                    if (error != null
                                            || conversationSnapshots == null) {

                                        return;
                                    }


                                    int currentLoadVersion =
                                            ++messagesLoadVersion;


                                    clearFriendStatusListeners();

                                    seenStatuses.clear();

                                    messagesContainer.removeAllViews();


                                    Map<String, Timestamp> conversationTimes =
                                            new HashMap<>();

                                    Map<String, Long> unreadCounts =
                                            new HashMap<>();

                                    Map<String, Timestamp> deletedTimes =
                                            new HashMap<>();


                                    for (QueryDocumentSnapshot document
                                            : conversationSnapshots) {

                                        List<String> members =
                                                (List<String>)
                                                        document.get("members");


                                        if (members == null) {
                                            continue;
                                        }


                                        String otherUid = null;


                                        for (String uid : members) {

                                            if (!uid.equals(currentUid)) {

                                                otherUid = uid;
                                                break;
                                            }
                                        }


                                        if (otherUid == null) {
                                            continue;
                                        }


                                        Timestamp updatedAt =
                                                document.getTimestamp(
                                                        "updatedAt"
                                                );


                                        if (updatedAt != null) {

                                            conversationTimes.put(
                                                    otherUid,
                                                    updatedAt
                                            );
                                        }


                                        String user1Uid =
                                                document.getString(
                                                        "user1Uid"
                                                );

                                        String lastMessageSenderUid =
                                                document.getString(
                                                        "lastMessageSenderUid"
                                                );


                                        Timestamp friendLastReadAt;


                                        if (currentUid.equals(user1Uid)) {

                                            friendLastReadAt =
                                                    document.getTimestamp(
                                                            "user2LastReadAt"
                                                    );

                                        } else {

                                            friendLastReadAt =
                                                    document.getTimestamp(
                                                            "user1LastReadAt"
                                                    );
                                        }


                                        boolean isSeen = false;


                                        if (currentUid.equals(lastMessageSenderUid)
                                                && updatedAt != null
                                                && friendLastReadAt != null
                                                && friendLastReadAt.compareTo(
                                                updatedAt
                                        ) >= 0) {

                                            isSeen = true;
                                        }


                                        seenStatuses.put(
                                                otherUid,
                                                isSeen
                                        );


                                        Long unreadCount;


                                        if (currentUid.equals(user1Uid)) {

                                            unreadCount =
                                                    document.getLong(
                                                            "user1UnreadCount"
                                                    );

                                        } else {

                                            unreadCount =
                                                    document.getLong(
                                                            "user2UnreadCount"
                                                    );
                                        }


                                        if (unreadCount == null) {
                                            unreadCount = 0L;
                                        }


                                        // "Delete chat" (only for me)
                                        Timestamp myDeletedAt = document.getTimestamp(
                                                ChatDeletion.field(
                                                        currentUid.equals(user1Uid) ? "user1" : "user2"));
                                        if (myDeletedAt != null) {
                                            deletedTimes.put(otherUid, myDeletedAt);
                                        }


                                        unreadCounts.put(
                                                otherUid,
                                                unreadCount
                                        );
                                    }


                                    loadFriendsForMessages(
                                            currentUid,
                                            conversationTimes,
                                            unreadCounts,
                                            deletedTimes,
                                            currentLoadVersion
                                    );
                                }
                        );
    }

    private void loadFriendsForMessages(
            String currentUid,
            Map<String, Timestamp> conversationTimes,
            Map<String, Long> unreadCounts,
            Map<String, Timestamp> deletedTimes,
            int loadVersion
    ) {

        if (loadVersion != messagesLoadVersion) {
            return;
        }

        db.collection("friends")
                .whereArrayContains(
                        "members",
                        currentUid
                )
                .get()
                .addOnSuccessListener(friendSnapshots -> {

                    if (loadVersion != messagesLoadVersion) {
                        return;
                    }

                    if (friendSnapshots.isEmpty()) {

                        showNoMessages();
                        return;
                    }


                    for (QueryDocumentSnapshot friendDocument
                            : friendSnapshots) {

                        List<String> members =
                                (List<String>)
                                        friendDocument.get("members");


                        if (members == null) {
                            continue;
                        }


                        String friendUid = null;


                        for (String uid : members) {

                            if (!uid.equals(currentUid)) {

                                friendUid = uid;
                                break;
                            }
                        }


                        if (friendUid == null) {
                            continue;
                        }


                        String finalFriendUid =
                                friendUid;

                        // Start of this friendship. A conversation last
                        // updated before it belongs to an earlier friendship.
                        // Deleting the chat (only for me) works the same way:
                        // nothing newer than the delete means a fresh chat.
                        Timestamp friendsSince = ChatDeletion.later(
                                friendDocument.getTimestamp("createdAt"),
                                deletedTimes.get(friendUid));


                        db.collection("users")
                                .document(friendUid)
                                .get()
                                .addOnSuccessListener(userDocument -> {

                                    if (loadVersion != messagesLoadVersion) {
                                        return;
                                    }

                                    if (!userDocument.exists()) {
                                        return;
                                    }


                                    String displayName =
                                            userDocument.getString(
                                                    "displayName"
                                            );

                                    Boolean onlineValue =
                                            userDocument.getBoolean("isOnline");

                                    boolean isOnline =
                                            Boolean.TRUE.equals(onlineValue);


                                    if (displayName == null
                                            || displayName.trim().isEmpty()) {

                                        displayName = "Player";
                                    }


                                    String conversationId;


                                    if (currentUid.compareTo(finalFriendUid) < 0) {

                                        conversationId =
                                                currentUid
                                                        + "_"
                                                        + finalFriendUid;

                                    } else {

                                        conversationId =
                                                finalFriendUid
                                                        + "_"
                                                        + currentUid;
                                    }


                                    Timestamp conversationUpdatedAt =
                                            conversationTimes.get(
                                                    finalFriendUid
                                            );

                                    Long unreadCount =
                                            unreadCounts.get(
                                                    finalFriendUid
                                            );

                                    if (unreadCount == null) {
                                        unreadCount = 0L;
                                    }

                                    if (FriendshipSince.isBeforeFriendship(
                                            conversationUpdatedAt,
                                            friendsSince)) {

                                        // Became friends again: show a fresh chat
                                        // and clear the old unread count
                                        seenStatuses.put(finalFriendUid, false);
                                        // Only write when needed, so this does not
                                        // trigger the listener again and again
                                        if (unreadCount > 0) {
                                            clearOwnUnreadCount(conversationId, currentUid, finalFriendUid);
                                        }

                                        addConversationRow(
                                                finalFriendUid,
                                                displayName,
                                                "Start a conversation",
                                                null,
                                                0,
                                                isOnline
                                        );

                                    } else if (conversationUpdatedAt != null) {

                                        loadLatestDayMessage(
                                                conversationId,
                                                finalFriendUid,
                                                displayName,
                                                conversationUpdatedAt,
                                                unreadCount,
                                                loadVersion,
                                                isOnline
                                        );

                                    } else {

                                        addConversationRow(
                                                finalFriendUid,
                                                displayName,
                                                "Start a conversation",
                                                null,
                                                0,
                                                isOnline
                                        );
                                    }

                                });
                    }

                })
                .addOnFailureListener(e -> {

                    if (loadVersion != messagesLoadVersion) {
                        return;
                    }

                    showNoMessages();

                });
    }

    private void addConversationRow(
            String friendUid,
            String displayName,
            String lastMessage,
            Timestamp lastMessageTime,
            long unreadCount,
            boolean isOnline
    ) {

        LinearLayout row =
                new LinearLayout(this);

        row.setOrientation(
                LinearLayout.HORIZONTAL
        );

        row.setGravity(
                Gravity.CENTER_VERTICAL
        );

        row.setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
        );

        // Each conversation is its own rounded card
        row.setBackgroundResource(R.drawable.bg_card);
        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        rowParams.bottomMargin = dp(10);
        row.setLayoutParams(rowParams);


        // Avatar container
        FrameLayout avatarContainer =
                new FrameLayout(this);

        LinearLayout.LayoutParams avatarContainerParams =
                new LinearLayout.LayoutParams(
                        dp(48),
                        dp(48)
                );

        avatarContainerParams.setMargins(
                0,
                0,
                dp(14),
                0
        );

        avatarContainer.setLayoutParams(
                avatarContainerParams
        );


// Avatar
        TextView avatar =
                new TextView(this);

        FrameLayout.LayoutParams avatarParams =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                );

        avatar.setLayoutParams(avatarParams);

        avatar.setGravity(Gravity.CENTER);

        avatar.setText(
                getInitials(displayName)
        );

        avatar.setTextSize(16);

        avatar.setTypeface(
                null,
                Typeface.BOLD
        );

        avatar.setTextColor(
                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_primary)
        );

        avatar.setBackgroundResource(
                R.drawable.bg_circle_primary_soft
        );


// Online / Offline dot
        TextView statusDot =
                new TextView(this);

        FrameLayout.LayoutParams dotParams =
                new FrameLayout.LayoutParams(
                        dp(14),
                        dp(14),
                        Gravity.END | Gravity.BOTTOM
                );

        dotParams.setMargins(
                0,
                0,
                dp(1),
                dp(1)
        );

        statusDot.setLayoutParams(dotParams);


        GradientDrawable dotBackground =
                new GradientDrawable();

        dotBackground.setShape(
                GradientDrawable.OVAL
        );

        if (isOnline) {

            dotBackground.setColor(
                    ContextCompat.getColor(MessagesActivity.this, R.color.gtf_success)
            );

        } else {

            dotBackground.setColor(
                    ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text_muted)
            );
        }

        dotBackground.setStroke(
                dp(2),
                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_surface)
        );

        statusDot.setBackground(
                dotBackground
        );


        avatarContainer.addView(avatar);
        avatarContainer.addView(statusDot);

        ListenerRegistration statusListener =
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

                                    boolean online =
                                            Boolean.TRUE.equals(
                                                    onlineValue
                                            );


                                    GradientDrawable liveDotBackground =
                                            new GradientDrawable();

                                    liveDotBackground.setShape(
                                            GradientDrawable.OVAL
                                    );


                                    if (online) {

                                        liveDotBackground.setColor(
                                                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_success)
                                        );

                                    } else {

                                        liveDotBackground.setColor(
                                                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text_muted)
                                        );
                                    }


                                    liveDotBackground.setStroke(
                                            dp(2),
                                            ContextCompat.getColor(MessagesActivity.this, R.color.gtf_surface)
                                    );


                                    statusDot.setBackground(
                                            liveDotBackground
                                    );
                                }
                        );


        friendStatusListeners.add(
                statusListener
        );


        // Name + last message
        LinearLayout infoSection =
                new LinearLayout(this);

        infoSection.setOrientation(
                LinearLayout.VERTICAL
        );

        infoSection.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );


        TextView nameText =
                new TextView(this);

        nameText.setText(displayName);
        nameText.setTextSize(15);
        nameText.setMaxLines(1);
        nameText.setEllipsize(android.text.TextUtils.TruncateAt.END);

        nameText.setTypeface(
                null,
                Typeface.BOLD
        );

        nameText.setTextColor(
                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text)
        );


        TextView messageText =
                new TextView(this);

        messageText.setText(lastMessage);

        messageText.setTextSize(13);
        messageText.setMaxLines(1);
        messageText.setEllipsize(android.text.TextUtils.TruncateAt.END);

        messageText.setTextColor(
                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text_muted)
        );

        messageText.setPadding(
                0,
                dp(4),
                0,
                0
        );

        if (unreadCount > 0) {

            messageText.setTypeface(
                    null,
                    Typeface.BOLD
            );

            messageText.setTextColor(
                    ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text)
            );
        }

        LinearLayout rightSection =
                new LinearLayout(this);

        rightSection.setOrientation(
                LinearLayout.VERTICAL
        );

        rightSection.setGravity(
                Gravity.END
        );


        TextView timeText =
                new TextView(this);

        timeText.setText(
                formatMessageTime(
                        lastMessageTime
                )
        );

        timeText.setTextSize(12);

        timeText.setTextColor(
                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text_muted)
        );

        timeText.setGravity(
                Gravity.END
        );


        rightSection.addView(timeText);

        boolean isSeen =
                Boolean.TRUE.equals(
                        seenStatuses.get(friendUid)
                );


        if (isSeen) {

            TextView seenText =
                    new TextView(this);

            seenText.setText("Seen");

            seenText.setTextSize(11);

            seenText.setTextColor(
                    ContextCompat.getColor(MessagesActivity.this, R.color.gtf_primary)
            );

            seenText.setGravity(
                    Gravity.END
            );

            seenText.setPadding(
                    dp(8),
                    dp(3),
                    0,
                    0
            );


            rightSection.addView(
                    seenText
            );
        }

        // Unread badge
        if (unreadCount > 0) {

            TextView unreadBadge =
                    new TextView(this);

            String badgeText;

            if (unreadCount > 99) {
                badgeText = "99+";
            } else {
                badgeText =
                        String.valueOf(unreadCount);
            }

            unreadBadge.setText(badgeText);

            unreadBadge.setTextSize(11);

            unreadBadge.setTextColor(
                    ContextCompat.getColor(MessagesActivity.this, R.color.gtf_on_primary)
            );

            unreadBadge.setTypeface(
                    null,
                    Typeface.BOLD
            );

            unreadBadge.setGravity(
                    Gravity.CENTER
            );


            LinearLayout.LayoutParams badgeParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            dp(24)
                    );

            badgeParams.setMargins(
                    dp(8),
                    dp(6),
                    0,
                    0
            );

            unreadBadge.setLayoutParams(
                    badgeParams
            );

            unreadBadge.setMinWidth(
                    dp(24)
            );

            unreadBadge.setPadding(
                    dp(6),
                    0,
                    dp(6),
                    0
            );


            GradientDrawable badgeBackground =
                    new GradientDrawable();

            badgeBackground.setColor(
                    ContextCompat.getColor(MessagesActivity.this, R.color.gtf_primary)
            );

            badgeBackground.setCornerRadius(
                    dp(20)
            );

            unreadBadge.setBackground(
                    badgeBackground
            );


            rightSection.addView(
                    unreadBadge
            );
        }


        infoSection.addView(nameText);
        infoSection.addView(messageText);

        row.addView(avatarContainer);
        row.addView(infoSection);
        row.addView(rightSection);

        row.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            MessagesActivity.this,
                            ConversationActivity.class
                    );

            intent.putExtra(
                    "FRIEND_UID",
                    friendUid
            );

            intent.putExtra(
                    "FRIEND_NAME",
                    displayName
            );

            startActivity(intent);
        });


        addConversationRowSorted(
                row,
                lastMessageTime
        );
    }


    private void showNoMessages() {

        TextView emptyText =
                new TextView(this);

        emptyText.setText(
                "No messages yet."
        );

        emptyText.setTextSize(16);

        emptyText.setTextColor(
                ContextCompat.getColor(MessagesActivity.this, R.color.gtf_text_muted)
        );

        emptyText.setGravity(
                Gravity.CENTER
        );

        emptyText.setPadding(
                0,
                dp(40),
                0,
                0
        );

        messagesContainer.addView(
                emptyText
        );
    }


    private String getInitials(String displayName) {
        return AvatarInitials.of(displayName);
    }

    private String formatMessageTime(
            Timestamp timestamp
    ) {

        if (timestamp == null) {
            return "";
        }

        Calendar now =
                Calendar.getInstance();

        Calendar messageTime =
                Calendar.getInstance();

        messageTime.setTime(
                timestamp.toDate()
        );


        // Today -> 3:03 PM
        if (now.get(Calendar.YEAR)
                == messageTime.get(Calendar.YEAR)

                && now.get(Calendar.DAY_OF_YEAR)
                == messageTime.get(Calendar.DAY_OF_YEAR)) {

            SimpleDateFormat timeFormat =
                    new SimpleDateFormat(
                            "h:mm a",
                            Locale.getDefault()
                    );

            return timeFormat.format(
                    timestamp.toDate()
            );
        }


        // Yesterday -> Yesterday
        Calendar yesterday =
                Calendar.getInstance();

        yesterday.add(
                Calendar.DAY_OF_YEAR,
                -1
        );

        if (yesterday.get(Calendar.YEAR)
                == messageTime.get(Calendar.YEAR)

                && yesterday.get(Calendar.DAY_OF_YEAR)
                == messageTime.get(Calendar.DAY_OF_YEAR)) {

            return "Yesterday";
        }


        // Within the last 7 days -> Mon, Tue, Wed...
        Calendar sevenDaysAgo =
                Calendar.getInstance();

        sevenDaysAgo.add(
                Calendar.DAY_OF_YEAR,
                -7
        );

        if (messageTime.after(sevenDaysAgo)) {

            SimpleDateFormat dayFormat =
                    new SimpleDateFormat(
                            "EEE",
                            Locale.getDefault()
                    );

            return dayFormat.format(
                    timestamp.toDate()
            );
        }


        // Older -> 10/5
        SimpleDateFormat dateFormat =
                new SimpleDateFormat(
                        "M/d",
                        Locale.getDefault()
                );

        return dateFormat.format(
                timestamp.toDate()
        );
    }

    // Resets the signed-in player's unread count for a chat from an
    // earlier friendship, so it no longer shows on the Home badge
    private void clearOwnUnreadCount(
            String conversationId,
            String currentUid,
            String friendUid
    ) {

        String ownUnreadField =
                currentUid.compareTo(friendUid) < 0
                        ? "user1UnreadCount"
                        : "user2UnreadCount";

        db.collection("conversations")
                .document(conversationId)
                .update(ownUnreadField, 0L);
    }

    private void loadLatestDayMessage(
            String conversationId,
            String friendUid,
            String displayName,
            Timestamp conversationUpdatedAt,
            long unreadCount,
            int loadVersion,
            boolean isOnline
    ) {

        db.collection("conversations")
                .document(conversationId)
                .collection("days")
                .orderBy(
                        "updatedAt",
                        com.google.firebase.firestore.Query.Direction.DESCENDING
                )
                .limit(1)
                .get()
                .addOnSuccessListener(daySnapshots -> {

                    if (loadVersion != messagesLoadVersion) {
                        return;
                    }

                    String lastMessage =
                            "Start a conversation";

                    if (!daySnapshots.isEmpty()) {

                        String savedMessage =
                                daySnapshots
                                        .getDocuments()
                                        .get(0)
                                        .getString("lastMessage");

                        if (savedMessage != null
                                && !savedMessage.trim().isEmpty()) {

                            lastMessage =
                                    savedMessage;
                        }
                    }

                    addConversationRow(
                            friendUid,
                            displayName,
                            lastMessage,
                            conversationUpdatedAt,
                            unreadCount,
                            isOnline
                    );

                })


                .addOnFailureListener(e -> {

                    if (loadVersion != messagesLoadVersion) {
                        return;
                    }

                    addConversationRow(
                            friendUid,
                            displayName,
                            "Start a conversation",
                            conversationUpdatedAt,
                            unreadCount,
                            isOnline
                    );

                });
    }

    private void clearFriendStatusListeners() {

        for (ListenerRegistration listener
                : friendStatusListeners) {

            listener.remove();
        }

        friendStatusListeners.clear();
    }
    private void addConversationRowSorted(
            View row,
            Timestamp lastMessageTime
    ) {

        row.setTag(lastMessageTime);

        int insertIndex =
                messagesContainer.getChildCount();


        for (int i = 0;
             i < messagesContainer.getChildCount();
             i++) {

            View existingRow =
                    messagesContainer.getChildAt(i);

            Object tag =
                    existingRow.getTag();

            Timestamp existingTime = null;

            if (tag instanceof Timestamp) {

                existingTime =
                        (Timestamp) tag;
            }


            // Conversations with messages go above
            // friends who have never messaged
            if (lastMessageTime != null) {

                if (existingTime == null
                        || lastMessageTime.compareTo(
                        existingTime
                ) > 0) {

                    insertIndex = i;
                    break;
                }
            }
        }


        messagesContainer.addView(
                row,
                insertIndex
        );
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