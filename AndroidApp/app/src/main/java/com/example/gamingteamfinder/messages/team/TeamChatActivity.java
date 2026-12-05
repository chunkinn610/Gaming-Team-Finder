package com.example.gamingteamfinder.messages.team;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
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

import com.example.gamingteamfinder.PlayerDetailActivity;
import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.friends.FriendRequestHelper;
import com.example.gamingteamfinder.teamDetails.TeamDetailsActivity;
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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * "Message owner" chat. The same screen is used by the player who asked
 * (from Team Details or Messages > Teams) and by the team owner (from the
 * team inbox). No friendship is needed.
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
    private ListenerRegistration messagesListener;

    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("h:mm a", Locale.getDefault());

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
                TeamChatRepository.markRead(db, chat, myUid);
            }
            updateSendState();
        });

        messagesListener = TeamChatRepository.listenMessages(db, chatId, messages -> {
            if (!isFinishing() && !isDestroyed()) {
                showMessages(messages);
            }
        });
    }

    @Override
    protected void onStop() {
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
        avatarView.setText(initials(name));
        subtitleView.setText(isOwnerView ? "Asked about your team " + team : "Owner of " + team);

        bannerTeamView.setText(initials(team));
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
                Intent intent = new Intent(this, TeamDetailsActivity.class);
                intent.putExtra("TEAM_ID", teamId);
                startActivity(intent);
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

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "?";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(Locale.ROOT);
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
                default:
                    return false;
            }
        });

        menu.show();
    }

    private void showMessages(List<TeamChatMessage> messages) {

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
            String day = dayLabel(message.createdAt);
            if (!day.equals(lastDay)) {
                container.addView(dayChip(day));
                lastDay = day;
            }

            container.addView(bubble(message, myUid.equals(message.senderUid)));
        }

        scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
    }

    // Same look as the friends chat: own messages on the right in the
    // accent color, received ones on the left on the card color, up to
    // 75% of the screen wide, time under each message on the same side.
    private View bubble(TeamChatMessage message, boolean mine) {

        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        groupParams.gravity = mine ? Gravity.END : Gravity.START;
        groupParams.setMargins(mine ? dp(60) : 0, dp(5), mine ? 0 : dp(60), dp(7));
        group.setLayoutParams(groupParams);

        TextView text = new TextView(this);
        text.setText(message.text);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        text.setMaxWidth(Math.round(getResources().getDisplayMetrics().widthPixels * 0.75f));
        text.setPadding(dp(14), dp(10), dp(14), dp(10));

        GradientDrawable background = new GradientDrawable();
        float round = dp(18);
        float small = dp(4);
        background.setCornerRadii(mine
                ? new float[]{round, round, round, round, small, small, round, round}
                : new float[]{round, round, round, round, round, round, small, small});

        if (mine) {
            background.setColor(ContextCompat.getColor(this, R.color.gtf_primary));
            text.setTextColor(ContextCompat.getColor(this, R.color.gtf_on_primary));
        } else {
            background.setColor(ContextCompat.getColor(this, R.color.gtf_surface));
            background.setStroke(dp(1), ContextCompat.getColor(this, R.color.gtf_border));
            text.setTextColor(ContextCompat.getColor(this, R.color.gtf_text));
        }
        text.setBackground(background);

        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        textParams.gravity = mine ? Gravity.END : Gravity.START;
        group.addView(text, textParams);

        if (message.createdAt != null) {
            TextView time = new TextView(this);
            time.setText(timeFormat.format(message.createdAt));
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            time.setTextColor(ContextCompat.getColor(this, R.color.gtf_text_muted));
            time.setPadding(dp(6), dp(2), dp(6), 0);

            LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            timeParams.gravity = mine ? Gravity.END : Gravity.START;
            group.addView(time, timeParams);
        }

        return group;
    }

    private View dayChip(String label) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chip.setTextColor(ContextCompat.getColor(this, R.color.gtf_text_muted));
        chip.setBackgroundResource(R.drawable.bg_chip);
        chip.setPadding(dp(12), dp(4), dp(12), dp(4));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dp(8), 0, dp(8));
        chip.setLayoutParams(params);
        return chip;
    }

    private String dayLabel(@Nullable Date date) {
        if (date == null) {
            return "Today";
        }
        Calendar day = Calendar.getInstance();
        day.setTime(date);
        Calendar today = Calendar.getInstance();
        if (sameDay(day, today)) {
            return "Today";
        }
        today.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(day, today)) {
            return "Yesterday";
        }
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date);
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private int dp(int value) {
        return TeamChatRow.dp(this, value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
