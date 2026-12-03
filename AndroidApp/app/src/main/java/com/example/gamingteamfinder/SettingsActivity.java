
package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gamingteamfinder.messages.safety.BlockedPlayersActivity;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        BottomNavBar.attach(this, BottomNavBar.Tab.NONE);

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

        // Open the list of blocked players
        findViewById(R.id.settingsBlockedPlayers).setOnClickListener(v ->
                startActivity(new Intent(
                        SettingsActivity.this,
                        BlockedPlayersActivity.class
                ))
        );
    }
}
