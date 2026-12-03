package com.example.gamingteamfinder.messages.safety;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import androidx.core.content.ContextCompat;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.gamingteamfinder.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

/**
 * Settings screen that lists the players the user has blocked,
 * with an Unblock button for each.
 */
public class BlockedPlayersActivity extends AppCompatActivity {

    private LinearLayout blockedPlayersContainer;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocked_players);
        BottomNavBar.attach(this, BottomNavBar.Tab.NONE);

        db = FirebaseFirestore.getInstance();
        blockedPlayersContainer = findViewById(R.id.blockedPlayersContainer);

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

        if (players.isEmpty()) {
            showMessage("You haven't blocked anyone.");
            return;
        }

        for (BlockedPlayer player : players) {
            blockedPlayersContainer.addView(createRow(player));
        }
    }

    private LinearLayout createRow(BlockedPlayer player) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.setBackgroundResource(R.drawable.bg_settings_card);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(12);
        row.setLayoutParams(rowParams);

        TextView name = new TextView(this);
        name.setText(player.name);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(ContextCompat.getColor(BlockedPlayersActivity.this, R.color.gtf_text));
        name.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1
        ));

        Button unblock = new Button(this);
        unblock.setText("Unblock");
        unblock.setAllCaps(false);
        unblock.setTextColor(Color.WHITE);
        unblock.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(BlockedPlayersActivity.this, R.color.gtf_primary))
        );
        unblock.setOnClickListener(v ->
                PlayerSafetyDialogs.confirmUnblock(
                        this,
                        player.uid,
                        player.name,
                        this::loadBlockedPlayers
                )
        );

        row.addView(name);
        row.addView(unblock);

        return row;
    }

    private void showMessage(String message) {

        blockedPlayersContainer.removeAllViews();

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
