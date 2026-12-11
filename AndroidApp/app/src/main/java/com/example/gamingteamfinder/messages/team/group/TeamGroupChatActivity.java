package com.example.gamingteamfinder.messages.team.group;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.messages.team.ChatBubbles;
import com.example.gamingteamfinder.messages.team.TeamChatMessage;
import com.example.gamingteamfinder.teams.TeamScreenLinks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Group chat for one team: the owner and all members. Opened from the
 * message icon on Team Details or from Messages > Teams.
 */
public class TeamGroupChatActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private String myUid;
    private String teamId;
    private String teamName;
    private String ownerUid;
    private boolean inTeam = true;
    private boolean sending = false;

    private TextView titleView;
    private TextView subtitleView;
    private TextView avatarView;
    private TextView noticeView;
    private LinearLayout container;
    private ScrollView scrollView;
    private EditText editMessage;
    private Button buttonSend;

    private ListenerRegistration teamListener;
    private ListenerRegistration messagesListener;
    private ListenerRegistration lastReadListener;

    // Read receipts: only write when others sent something new, and wait a
    // moment so a burst of messages becomes one write
    private static final long MARK_READ_DELAY_MS = 1500;
    private final GroupReadMarker readMarker = new GroupReadMarker();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable markReadTask = this::markReadNow;
    private boolean markReadPending = false;
    private boolean lastReadLoaded = false;
    private Date lastReadAt;

    private List<TeamChatMessage> lastMessages = new ArrayList<>();
    private final Map<String, String> names = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_team_group_chat);

        db = FirebaseFirestore.getInstance();

        titleView = findViewById(R.id.textGroupChatTitle);
        subtitleView = findViewById(R.id.textGroupChatSubtitle);
        avatarView = findViewById(R.id.textGroupChatAvatar);
        noticeView = findViewById(R.id.textGroupChatNotice);
        container = findViewById(R.id.groupChatContainer);
        scrollView = findViewById(R.id.groupChatScroll);
        editMessage = findViewById(R.id.editGroupChatMessage);
        buttonSend = findViewById(R.id.buttonGroupChatSend);

        findViewById(R.id.buttonGroupChatBack).setOnClickListener(v -> finish());
        findViewById(R.id.buttonGroupChatViewTeam).setOnClickListener(v ->
                TeamScreenLinks.openTeamFromChat(this, teamId, TeamScreenLinks.CHAT_GROUP));
        buttonSend.setOnClickListener(v -> send());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        teamId = getIntent().getStringExtra(TeamGroupChatLauncher.EXTRA_TEAM_ID);
        teamName = getIntent().getStringExtra(TeamGroupChatLauncher.EXTRA_TEAM_NAME);

        if (user == null || teamId == null || teamId.isEmpty()) {
            toast("This chat could not be opened.");
            finish();
            return;
        }

        myUid = user.getUid();
        showHeader(0);
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (myUid == null) {
            return;
        }

        // Follow the team: who is in it decides who can read and send
        teamListener = db.collection("teams").document(teamId)
                .addSnapshotListener((document, error) -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (error != null) {
                        return;
                    }
                    onTeam(document);
                });
    }

    @Override
    protected void onStop() {
        if (teamListener != null) {
            teamListener.remove();
            teamListener = null;
        }
        stopMessages();
        super.onStop();
    }

    private void stopMessages() {
        if (messagesListener != null) {
            messagesListener.remove();
            messagesListener = null;
        }
        if (lastReadListener != null) {
            lastReadListener.remove();
            lastReadListener = null;
        }
        // Leaving the screen: save a pending read right away
        if (markReadPending) {
            handler.removeCallbacks(markReadTask);
            if (inTeam) {
                markReadNow();
            } else {
                markReadPending = false;
            }
        }
        lastReadLoaded = false;
    }

    private void maybeMarkRead() {
        if (!readMarker.shouldMark(lastMessages, myUid, lastReadLoaded, lastReadAt)) {
            return;
        }
        markReadPending = true;
        handler.removeCallbacks(markReadTask);
        handler.postDelayed(markReadTask, MARK_READ_DELAY_MS);
    }

    private void markReadNow() {
        markReadPending = false;
        if (myUid != null && teamId != null) {
            TeamGroupChatRepository.markRead(db, teamId, myUid);
        }
    }

    private void onTeam(DocumentSnapshot document) {

        List<?> memberIds = document == null || !document.exists()
                ? null
                : (List<?>) document.get("memberIds");

        if (document == null || !document.exists()) {
            inTeam = false;
            stopMessages();
            showEmpty("This team no longer exists.");
            updateSendState("This team no longer exists.");
            return;
        }

        String name = document.getString("teamName");
        if (name != null && !name.trim().isEmpty()) {
            teamName = name.trim();
        }
        ownerUid = document.getString("ownerId");

        inTeam = memberIds != null && memberIds.contains(myUid);
        showHeader(memberIds == null ? 0 : memberIds.size());

        if (!inTeam) {
            stopMessages();
            showEmpty("Only players in this team can see the team chat.");
            updateSendState("You are not in this team any more.");
            return;
        }

        if (memberIds != null) {
            for (Object id : memberIds) {
                if (id instanceof String) {
                    loadName((String) id);
                }
            }
        }

        updateSendState(null);

        if (lastReadListener == null) {
            lastReadListener = TeamGroupChatRepository.listenLastRead(db, teamId, myUid, lastRead -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                lastReadLoaded = true;
                lastReadAt = lastRead;
                maybeMarkRead();
            });
        }

        if (messagesListener == null) {
            messagesListener = TeamGroupChatRepository.listenRecentMessages(db, teamId, messages -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                lastMessages = messages;
                showMessages();
                // Reading the screen marks new messages from others as read
                maybeMarkRead();
            });
        }
    }

    private void showHeader(int players) {
        String team = teamName == null || teamName.trim().isEmpty() ? "Team" : teamName.trim();
        titleView.setText(team);
        avatarView.setText(ChatBubbles.initials(team));
        subtitleView.setText(players <= 0
                ? "Team chat"
                : "Team chat · " + players + (players == 1 ? " player" : " players"));
    }

    // Names are not stored in messages, so load each player once
    private void loadName(String uid) {
        if (names.containsKey(uid)) {
            return;
        }
        names.put(uid, "Player");
        db.collection("users").document(uid).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("displayName");
                    if (name != null && !name.trim().isEmpty()) {
                        names.put(uid, name.trim());
                        if (!isFinishing() && !isDestroyed()) {
                            showMessages();
                        }
                    }
                });
    }

    private String senderLabel(String uid) {
        if (uid == null) {
            return "Player";
        }
        loadName(uid);
        String name = names.get(uid);
        if (name == null) {
            name = "Player";
        }
        return uid.equals(ownerUid) ? name + " · Owner" : name;
    }

    private void showMessages() {

        container.removeAllViews();

        if (lastMessages.isEmpty()) {
            showEmpty("No messages yet. Say hi to your team!");
            return;
        }

        String lastDay = null;
        String lastSender = null;

        for (TeamChatMessage message : lastMessages) {

            String day = ChatBubbles.dayLabel(message.createdAt);
            if (!day.equals(lastDay)) {
                container.addView(ChatBubbles.dayChip(this, day));
                lastDay = day;
                lastSender = null;
            }

            boolean mine = myUid.equals(message.senderUid);
            // Name once at the start of each run of messages from the same player
            String name = mine || (message.senderUid != null && message.senderUid.equals(lastSender))
                    ? null
                    : senderLabel(message.senderUid);
            container.addView(ChatBubbles.bubble(this, message.text, message.createdAt, mine, name));
            lastSender = message.senderUid;
        }

        scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void showEmpty(String message) {
        container.removeAllViews();
        TextView empty = new TextView(this);
        empty.setText(message);
        empty.setGravity(Gravity.CENTER);
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        empty.setTextColor(ContextCompat.getColor(this, R.color.gtf_text_muted));
        empty.setPadding(0, Math.round(32 * getResources().getDisplayMetrics().density), 0, 0);
        container.addView(empty);
    }

    private void updateSendState(String notice) {
        boolean canSend = notice == null && inTeam && !sending;
        noticeView.setVisibility(notice == null ? View.GONE : View.VISIBLE);
        noticeView.setText(notice == null ? "" : notice);
        editMessage.setEnabled(notice == null && inTeam);
        buttonSend.setEnabled(canSend);
        buttonSend.setAlpha(canSend ? 1f : 0.5f);
    }

    private void send() {

        String text = editMessage.getText().toString().trim();

        if (text.isEmpty() || sending || !inTeam) {
            return;
        }

        if (text.length() > TeamGroupChatRepository.MAX_TEXT_LENGTH) {
            toast("Messages can be up to " + TeamGroupChatRepository.MAX_TEXT_LENGTH + " characters.");
            return;
        }

        sending = true;
        updateSendState(null);
        editMessage.setText("");

        TeamGroupChatRepository.send(db, teamId, myUid, text,
                new TeamGroupChatRepository.ResultCallback() {
                    @Override
                    public void onSuccess() {
                        sending = false;
                        if (!isFinishing()) {
                            updateSendState(inTeam ? null : "You are not in this team any more.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Exception e) {
                        sending = false;
                        if (!isFinishing()) {
                            editMessage.setText(text);
                            updateSendState(inTeam ? null : "You are not in this team any more.");
                            toast("Message not sent. Check your connection and try again.");
                        }
                    }
                });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
