package com.example.gamingteamfinder.messages.safety;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import androidx.core.content.ContextCompat;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.home.HomeCardText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

/**
 * Settings screen that lists the players the user has blocked,
 * with an Unblock button for each, or an empty state when there are none.
 */
public class BlockedPlayersActivity extends AppCompatActivity {

    private LinearLayout blockedPlayersContainer;
    private View emptyState;
    private TextView countText;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocked_players);
        BottomNavBar.attachUnder(this, BottomNavBar.Tab.PROFILE);

        db = FirebaseFirestore.getInstance();
        blockedPlayersContainer = findViewById(R.id.blockedPlayersContainer);
        emptyState = findViewById(R.id.blockedEmptyState);
        countText = findViewById(R.id.textBlockedCount);

        findViewById(R.id.buttonBlockedBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadBlockedPlayers();
    }

    private void loadBlockedPlayers() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            showMessage("Please log in to see blocked players.");
            return;
        }

        showMessage("Loading...");

        BlockRepository.loadBlockedPlayers(
                db,
                user.getUid(),
                new BlockRepository.PlayersCallback() {
                    @Override
                    public void onLoaded(@NonNull List<BlockedPlayer> players) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        showPlayers(players);
                    }

                    @Override
                    public void onFailure(@NonNull Exception e) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        showMessage("Couldn't load blocked players. Check your connection and try again.");
                    }
                }
        );
    }

    private void showPlayers(List<BlockedPlayer> players) {

        blockedPlayersContainer.removeAllViews();

        int count = players.size();
        countText.setText(count + " blocked");
        countText.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        emptyState.setVisibility(count == 0 ? View.VISIBLE : View.GONE);

        for (BlockedPlayer player : players) {
            blockedPlayersContainer.addView(createRow(player));
        }
    }

    private View createRow(BlockedPlayer player) {

        View row = LayoutInflater.from(this)
                .inflate(R.layout.item_blocked_player, blockedPlayersContainer, false);

        TextView avatar = row.findViewById(R.id.blockedAvatar);
        TextView name = row.findViewById(R.id.blockedName);

        avatar.setText(HomeCardText.initials(player.name));
        name.setText(player.name);

        row.findViewById(R.id.blockedUnblockButton).setOnClickListener(v ->
                PlayerSafetyDialogs.confirmUnblock(
                        this,
                        player.uid,
                        player.name,
                        this::loadBlockedPlayers
                )
        );

        return row;
    }

    private void showMessage(String message) {

        blockedPlayersContainer.removeAllViews();
        emptyState.setVisibility(View.GONE);
        countText.setVisibility(View.GONE);

        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        text.setTextColor(ContextCompat.getColor(BlockedPlayersActivity.this, R.color.gtf_text_muted));
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(32), 0, 0);

        blockedPlayersContainer.addView(text);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
