
package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gamingteamfinder.home.HomeCardText;
import com.example.gamingteamfinder.messages.safety.BlockedPlayersActivity;
import com.example.gamingteamfinder.profile.ProfileText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.gamingteamfinder.settings.ThemeMode;
import com.example.gamingteamfinder.settings.ThemeModeStore;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        BottomNavBar.attachUnder(this, BottomNavBar.Tab.PROFILE);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Back to Home
        findViewById(R.id.buttonSettingsBack).setOnClickListener(v -> {

            Intent intent = new Intent(
                    SettingsActivity.this,
                    HomeActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP |
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);
            finish();
        });

        // Open Account Settings
        findViewById(R.id.settingsAccount).setOnClickListener(v -> {

            Intent intent = new Intent(
                    SettingsActivity.this,
                    AccountActivity.class
            );

            startActivity(intent);
        });

        // Display: light, dark or follow the phone
        TextView textDisplayMode = findViewById(R.id.textDisplayMode);
        textDisplayMode.setText(ThemeModeStore.get(this).label);
        findViewById(R.id.settingsDisplay).setOnClickListener(v -> showDisplayPicker());

        // Profile card: name and Riot ID, opens Edit Profile
        findViewById(R.id.settingsProfileCard).setOnClickListener(v ->
                startActivity(new Intent(this, EditProfileActivity.class)));

        // Open the list of blocked players
        findViewById(R.id.settingsBlockedPlayers).setOnClickListener(v ->
                startActivity(new Intent(
                        SettingsActivity.this,
                        BlockedPlayersActivity.class
                ))
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileCard();
    }

    private void loadProfileCard() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    String name = ProfileText.displayNameOrDefault(doc.getString("displayName"));
                    String riotId = doc.getString("riotId");
                    ((TextView) findViewById(R.id.textSettingsAvatar))
                            .setText(HomeCardText.initials(name));
                    ((TextView) findViewById(R.id.textSettingsName)).setText(name);
                    ((TextView) findViewById(R.id.textSettingsSubtitle)).setText(
                            riotId == null || riotId.trim().isEmpty()
                                    ? "Edit profile"
                                    : riotId.trim() + " · Edit profile");
                });
    }

    private void showDisplayPicker() {
        ThemeMode current = ThemeModeStore.get(this);
        new AlertDialog.Builder(this)
                .setTitle("Display")
                .setSingleChoiceItems(ThemeMode.labels(), current.ordinal(), (dialog, which) -> {
                    dialog.dismiss();
                    ThemeMode chosen = ThemeMode.values()[which];
                    if (chosen != current) {
                        // Saving recreates open screens in the new theme.
                        ThemeModeStore.set(this, chosen);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
