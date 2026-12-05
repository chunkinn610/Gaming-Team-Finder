package com.example.gamingteamfinder.messages.team;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/**
 * Team inbox, opened from the message icon on Team Details (owner only).
 * Lists every chat from players who messaged the owner about this team.
 */
public class TeamInboxActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private LinearLayout container;
    private String teamId;
    private ListenerRegistration inboxListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_team_inbox);

        db = FirebaseFirestore.getInstance();
        container = findViewById(R.id.teamInboxContainer);

        teamId = getIntent().getStringExtra(TeamChatLauncher.EXTRA_TEAM_ID);
        String teamName = getIntent().getStringExtra(TeamChatLauncher.EXTRA_TEAM_NAME);

        TextView teamNameView = findViewById(R.id.textTeamInboxTeamName);
        teamNameView.setText(teamName == null ? "" : teamName);

        if ((teamName == null || teamName.isEmpty()) && teamId != null && !teamId.isEmpty()) {
            db.collection("teams").document(teamId).get()
                    .addOnSuccessListener(document -> {
                        String name = document.getString("teamName");
                        if (name != null && !isFinishing()) {
                            teamNameView.setText(name);
                        }
                    });
        }

        findViewById(R.id.buttonTeamInboxBack).setOnClickListener(v -> finish());

        if (teamId == null || teamId.isEmpty()) {
            finish();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || teamId == null) {
            showMessage("Please log in first.");
            return;
        }

        String uid = user.getUid();

        showMessage("Loading...");

        inboxListener = TeamChatRepository.listenTeamInbox(db, teamId, uid, chats -> {
            if (!isFinishing() && !isDestroyed()) {
                showChats(chats, uid);
            }
        });
    }

    @Override
    protected void onStop() {
        if (inboxListener != null) {
            inboxListener.remove();
            inboxListener = null;
        }
        super.onStop();
    }

    private void showChats(List<TeamChat> chats, String uid) {

        container.removeAllViews();

        if (chats.isEmpty()) {
            showMessage("No messages yet. Players who are not in your team can message you from Team Details.");
            return;
        }

        for (TeamChat chat : chats) {
            container.addView(TeamChatRow.create(
                    this,
                    chat,
                    uid,
                    chat.askerName,
                    "Asking about " + chat.teamName,
                    v -> TeamChatLauncher.openAsOwner(this, chat)
            ));
        }
    }

    private void showMessage(String message) {
        container.removeAllViews();

        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        text.setTextColor(ContextCompat.getColor(this, R.color.gtf_text_muted));
        text.setGravity(Gravity.CENTER);
        text.setPadding(TeamChatRow.dp(this, 16), TeamChatRow.dp(this, 32), TeamChatRow.dp(this, 16), 0);
        container.addView(text);
    }
}
