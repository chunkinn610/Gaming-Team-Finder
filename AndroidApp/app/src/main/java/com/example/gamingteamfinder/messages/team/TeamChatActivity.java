package com.example.gamingteamfinder.messages.team;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.teams.TeamScreenLinks;
import com.example.gamingteamfinder.PlayerDetailActivity;
import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.friends.FriendRequestHelper;
import com.example.gamingteamfinder.messages.ChatDeletion;
import com.example.gamingteamfinder.messages.safety.BlockRepository;
import com.example.gamingteamfinder.messages.safety.BlockStatus;
import com.example.gamingteamfinder.messages.safety.PlayerSafetyDialogs;
import com.example.gamingteamfinder.messages.safety.ReportPlayerDialog;
import com.example.gamingteamfinder.messages.safety.ReportRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/**
 * "Message owner" chat. The same screen is used by the player who asked
 * (from Team Details or Messages > Teams) and by the team owner (from
 * Messages > Teams). No friendship is needed.
 */
public class TeamChatActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private String myUid;
    private String myName = "Player";
    private String teamId;
    private String teamName;
    private String ownerUid;
    private String askerUid;
    private String otherName;
    private String chatId;
    private boolean isOwnerView;

    @Nullable private TeamChat currentChat;
    private boolean teamExists = true;
    private boolean blocked = false;
    private boolean sending = false;

    private TextView titleView;
    private TextView avatarView;
    private View banner;
    private TextView bannerTeamView;
    private TextView bannerTextView;
    private TextView bannerViewButton;
    private TextView bannerBlockButton;
    private TextView subtitleView;
    private TextView noticeView;
    private LinearLayout container;
    private ScrollView scrollView;
    private EditText editMessage;
    private Button buttonSend;

    private ListenerRegistration chatListener;

    // Read receipts: write only when I have unread messages, once per new
    // message, and wait a moment so a burst becomes one write
    private static final long MARK_READ_DELAY_MS = 1500;
    private final TeamChatReadMarker readMarker = new TeamChatReadMarker();
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable markReadTask = this::markReadNow;
    private boolean markReadPending = false;
    private List<TeamChatMessage> loadedMessages = new java.util.ArrayList<>();
    private ListenerRegistration messagesListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_team_chat);

        db = FirebaseFirestore.getInstance();

        titleView = findViewById(R.id.textTeamChatTitle);
        avatarView = findViewById(R.id.textTeamChatAvatar);
        banner = findViewById(R.id.teamChatBanner);
        bannerTeamView = findViewById(R.id.textTeamChatBannerTeam);
        bannerTextView = findViewById(R.id.textTeamChatBannerText);
        bannerViewButton = findViewById(R.id.buttonTeamChatBannerView);
        bannerBlockButton = findViewById(R.id.buttonTeamChatBannerBlock);
        subtitleView = findViewById(R.id.textTeamChatSubtitle);
        noticeView = findViewById(R.id.textTeamChatNotice);
        container = findViewById(R.id.teamChatContainer);
        scrollView = findViewById(R.id.teamChatScroll);
        editMessage = findViewById(R.id.editTeamChatMessage);
        buttonSend = findViewById(R.id.buttonTeamChatSend);

        findViewById(R.id.buttonTeamChatBack).setOnClickListener(v -> finish());
        findViewById(R.id.buttonTeamChatMenu).setOnClickListener(this::showMenu);
        buttonSend.setOnClickListener(v -> send());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        Intent intent = getIntent();

        teamId = intent.getStringExtra(TeamChatLauncher.EXTRA_TEAM_ID);
        teamName = intent.getStringExtra(TeamChatLauncher.EXTRA_TEAM_NAME);
        ownerUid = intent.getStringExtra(TeamChatLauncher.EXTRA_OWNER_UID);
        askerUid = intent.getStringExtra(TeamChatLauncher.EXTRA_ASKER_UID);
        otherName = intent.getStringExtra(TeamChatLauncher.EXTRA_OTHER_NAME);

        if (user == null || teamId == null || teamId.isEmpty()
                || ownerUid == null || ownerUid.isEmpty()) {
            toast("This chat could not be opened.");
            finish();
            return;
        }

        myUid = user.getUid();

        // No asker given: the signed-in player is the one asking
        if (askerUid == null || askerUid.isEmpty()) {
            askerUid = myUid;
        }

        isOwnerView = myUid.equals(ownerUid);

        if (isOwnerView && askerUid.equals(ownerUid)) {
            toast("This is your team.");
            finish();
            return;
        }

        chatId = TeamChat.chatId(teamId, askerUid);

        setUpBanner();
        showHeader();
        loadNames();
        loadTeam();
        checkBlock();
        checkFriendship();
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (chatId == null) {
            return;
        }

        chatListener = TeamChatRepository.listenChat(db, chatId, chat -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            currentChat = chat;
            if (chat != null) {
                if (isOwnerView) {
                    otherName = chat.askerName;
                    showHeader();
                }
            }
            maybeMarkRead();
            updateSendState();
            // My delete time may have changed: show the messages again
            showMessages(loadedMessages);
        });

        messagesListener = TeamChatRepository.listenMessages(db, chatId, messages -> {
            if (!isFinishing() && !isDestroyed()) {
                loadedMessages = messages;
                showMessages(messages);
            }
        });
    }

    private void maybeMarkRead() {
        if (markReadPending || !readMarker.shouldMark(currentChat, myUid)) {
            return;
        }
        markReadPending = true;
        handler.postDelayed(markReadTask, MARK_READ_DELAY_MS);
    }

    private void markReadNow() {
        markReadPending = false;
        if (currentChat != null) {
            TeamChatRepository.markRead(db, currentChat, myUid);
        }
    }

    @Override
    protected void onStop() {
        // Leaving the screen: save a pending read right away
        if (markReadPending) {
            handler.removeCallbacks(markReadTask);
            markReadNow();
        }
        if (chatListener != null) {
            chatListener.remove();
            chatListener = null;
        }
        if (messagesListener != null) {
            messagesListener.remove();
            messagesListener = null;
        }
        super.onStop();
    }

    private String otherUid() {
        return isOwnerView ? askerUid : ownerUid;
    }

    private void showHeader() {
        String name = otherName == null || otherName.trim().isEmpty() ? "Player" : otherName.trim();
        String team = teamName == null || teamName.trim().isEmpty() ? "Team" : teamName.trim();

        titleView.setText(name);
        avatarView.setText(ChatBubbles.initials(name));
        subtitleView.setText(isOwnerView ? "Asked about your team " + team : "Owner of " + team);

        bannerTeamView.setText(ChatBubbles.initials(team));
        bannerTextView.setText(isOwnerView
                ? "Message about your team " + team + ". You are not friends yet."
                : "Chat from the team " + team + ". You are not friends yet.");
    }

    // "You are not friends yet" strip: View team / View profile, Add friend, Block
    private void setUpBanner() {

        bannerViewButton.setText(isOwnerView ? "View profile" : "View team");
        bannerViewButton.setOnClickListener(v -> {
            if (isOwnerView) {
                openProfile();
            } else {
                TeamScreenLinks.openTeamFromChat(this, teamId, TeamScreenLinks.CHAT_OWNER);
            }
        });

        // The profile screen has the friend request button and its states
        findViewById(R.id.buttonTeamChatBannerAdd).setOnClickListener(v -> openProfile());

        bannerBlockButton.setOnClickListener(v -> {
            if (blocked) {
                PlayerSafetyDialogs.confirmUnblock(this, otherUid(), otherName, this::checkBlock);
            } else {
                PlayerSafetyDialogs.confirmBlock(this, otherUid(), otherName, this::checkBlock);
            }
        });
    }

    private void openProfile() {
        Intent intent = new Intent(this, PlayerDetailActivity.class);
        intent.putExtra("PLAYER_UID", otherUid());
        startActivity(intent);
    }

    // The strip only shows while the two players are not friends
    private void checkFriendship() {
        db.collection("friends")
                .document(FriendRequestHelper.friendId(myUid, otherUid()))
                .get()
                .addOnSuccessListener(document -> {
                    if (!isFinishing() && !isDestroyed()) {
                        banner.setVisibility(document.exists() ? View.GONE : View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> banner.setVisibility(View.VISIBLE));
    }

    private void loadNames() {
        db.collection("users").document(myUid).get()
                .addOnSuccessListener(document -> {
                    String name = document.getString("displayName");
                    if (name != null && !name.trim().isEmpty()) {
                        myName = name.trim();
                    }
                });

        if (!isOwnerView && (otherName == null || otherName.trim().isEmpty())) {
            db.collection("users").document(ownerUid).get()
                    .addOnSuccessListener(document -> {
                        String name = document.getString("displayName");
                        if (name != null && !name.trim().isEmpty() && !isFinishing()) {
                            otherName = name.trim();
                            showHeader();
                        }
                    });
        }
    }

    // A deleted team keeps its chats, but nobody can send any more
    private void loadTeam() {
        db.collection("teams").document(teamId).get()
                .addOnSuccessListener(document -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    teamExists = document.exists();
                    if (teamExists) {
                        String name = document.getString("teamName");
                        if (name != null && !name.trim().isEmpty()) {
                            teamName = name.trim();
                            showHeader();
                        }
                    }
                    updateSendState();
                });
    }

    private void checkBlock() {
        BlockRepository.checkStatus(db, myUid, otherUid(), status -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            blocked = status == BlockStatus.BLOCKED_BY_ME || status == BlockStatus.BLOCKED_ME;
            bannerBlockButton.setText(status == BlockStatus.BLOCKED_BY_ME ? "Unblock" : "Block");
            updateSendState();
        });
    }

    private void updateSendState() {

        String notice = null;

        if (!teamExists) {
            notice = "This team no longer exists. You can read the chat but not send messages.";
        } else if (blocked) {
            notice = "You can't message this player.";
        } else if (currentChat != null && !currentChat.canSend(myUid)) {
            notice = "You sent " + TeamChat.MAX_ASKER_STREAK
                    + " messages. Wait for the owner to reply before sending more.";
        }

        boolean canSend = notice == null && !sending;

        noticeView.setVisibility(notice == null ? View.GONE : View.VISIBLE);
        noticeView.setText(notice == null ? "" : notice);
        editMessage.setEnabled(notice == null);
        buttonSend.setEnabled(canSend);
        buttonSend.setAlpha(canSend ? 1f : 0.5f);
    }

    private void send() {

        String text = editMessage.getText().toString().trim();

        if (text.isEmpty() || sending) {
            return;
        }

        if (text.length() > TeamChat.MAX_TEXT_LENGTH) {
            toast("Messages can be up to " + TeamChat.MAX_TEXT_LENGTH + " characters.");
            return;
        }

        // The owner can only reply in an existing chat
        if (isOwnerView && currentChat == null) {
            return;
        }

        sending = true;
        updateSendState();

        TeamChatRepository.send(
                db,
                currentChat,
                teamId,
                teamName == null ? "Team" : teamName,
                ownerUid,
                myUid,
                myName,
                text,
                new TeamChatRepository.ResultCallback() {
                    @Override
                    public void onSuccess() {
                        sending = false;
                        editMessage.setText("");
                        updateSendState();
                    }

                    @Override
                    public void onFailure(@NonNull Exception e) {
                        sending = false;
                        updateSendState();
                        toast(sendFailure(e));
                    }
                }
        );
    }

    private String sendFailure(Exception e) {
        if (e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode()
                == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            return "Message not sent. The team may be gone, you may be blocked, "
                    + "or you need to wait for the owner to reply.";
        }
        return "Message not sent. Check your connection and try again.";
    }

    private void showMenu(View anchor) {

        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "View profile");
        menu.getMenu().add(0, 2, 1, blocked ? "Unblock player" : "Block player");
        menu.getMenu().add(0, 3, 2, "Report player");
        if (currentChat != null) {
            menu.getMenu().add(0, 4, 3, "Delete chat");
        }

        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    openProfile();
                    return true;
                case 2:
                    if (blocked) {
                        PlayerSafetyDialogs.confirmUnblock(this, otherUid(), otherName, this::checkBlock);
                    } else {
                        PlayerSafetyDialogs.confirmBlock(this, otherUid(), otherName, this::checkBlock);
                    }
                    return true;
                case 3:
                    ReportPlayerDialog.show(this, otherUid(), otherName,
                            ReportRepository.SOURCE_CONVERSATION);
                    return true;
                case 4:
                    confirmDeleteChat();
                    return true;
                default:
                    return false;
            }
        });

        menu.show();
    }

    // Delete chat, only for me: older messages are hidden on my side,
    // the other player still sees them
    private void confirmDeleteChat() {
        if (currentChat == null) {
            return;
        }
        String name = otherName == null || otherName.trim().isEmpty() ? "The other player" : otherName.trim();
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete chat?")
                .setMessage("The messages will be removed from your side only. "
                        + name + " will still see them. New messages will still arrive.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) ->
                        TeamChatRepository.deleteForMe(db, currentChat, myUid,
                                new TeamChatRepository.ResultCallback() {
                                    @Override
                                    public void onSuccess() {
                                        toast("Chat deleted");
                                        finish();
                                    }

                                    @Override
                                    public void onFailure(@NonNull Exception e) {
                                        toast("Could not delete the chat. Try again.");
                                    }
                                }))
                .show();
    }

    private void showMessages(List<TeamChatMessage> allMessages) {

        // Hide messages from before I deleted the chat
        java.util.Date deletedAt = currentChat == null ? null : currentChat.deletedAtFor(myUid);
        List<TeamChatMessage> messages = new java.util.ArrayList<>();
        for (TeamChatMessage message : allMessages) {
            if (!ChatDeletion.isDeleted(message.createdAt, deletedAt)) {
                messages.add(message);
            }
        }

        container.removeAllViews();

        if (messages.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(isOwnerView
                    ? "No messages yet."
                    : "Ask the owner about the team. You can send up to "
                    + TeamChat.MAX_ASKER_STREAK + " messages until they reply.");
            empty.setGravity(Gravity.CENTER);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            empty.setTextColor(ContextCompat.getColor(this, R.color.gtf_text_muted));
            empty.setPadding(0, TeamChatRow.dp(this, 32), 0, 0);
            container.addView(empty);
            return;
        }

        String lastDay = null;

        for (TeamChatMessage message : messages) {

            // "Today", "Yesterday" or the date, once per day
            String day = ChatBubbles.dayLabel(message.createdAt);
            if (!day.equals(lastDay)) {
                container.addView(ChatBubbles.dayChip(this, day));
                lastDay = day;
            }

            container.addView(ChatBubbles.bubble(this, message.text, message.createdAt,
                    myUid.equals(message.senderUid), null));
        }

        scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private int dp(int value) {
        return TeamChatRow.dp(this, value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
