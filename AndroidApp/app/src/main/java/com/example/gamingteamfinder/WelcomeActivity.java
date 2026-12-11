
package com.example.gamingteamfinder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.gamingteamfinder.account.AutoLogin;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class WelcomeActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private boolean keepSplashScreen = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        SplashScreen splashScreen =
                SplashScreen.installSplashScreen(this);

        splashScreen.setKeepOnScreenCondition(
                () -> keepSplashScreen
        );

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        mAuth = FirebaseAuth.getInstance();

        // Existing Email Login button
        Button buttonEmailLogin =
                findViewById(R.id.buttonEmailLogin);

        buttonEmailLogin.setOnClickListener(v -> {

            Intent intent = new Intent(
                    WelcomeActivity.this,
                    EmailLoginActivity.class
            );

            startActivity(intent);
        });

        // Check saved Remember Me preference
        SharedPreferences loginPreferences =
                getSharedPreferences(
                        "gtf_login_preferences",
                        MODE_PRIVATE
                );

        boolean rememberMe = loginPreferences.getBoolean(
                "remember_me",
                false
        );

        FirebaseUser currentUser = mAuth.getCurrentUser();

        // Remember Me is OFF
        if (!rememberMe) {

            // Clear any previously saved Firebase session
            if (currentUser != null) {
                mAuth.signOut();
            }

            // Show Welcome Screen
            keepSplashScreen = false;
            return;
        }

        // Remember Me is ON
        if (currentUser != null) {

            buttonEmailLogin.setEnabled(false);

            // Refresh email verification status
            currentUser.reload().addOnCompleteListener(task -> {

                FirebaseUser updatedUser =
                        mAuth.getCurrentUser();

                boolean networkError =
                        task.getException() instanceof FirebaseNetworkException;

                // Offline, the saved session still knows if the email was verified
                boolean verified = updatedUser != null
                        && updatedUser.isEmailVerified();

                AutoLogin.Result result = AutoLogin.decide(
                        task.isSuccessful() && updatedUser != null,
                        networkError,
                        verified
                );

                switch (result) {
                    case OPEN_HOME_OFFLINE:
                        Toast.makeText(
                                WelcomeActivity.this,
                                "You're offline. Some info may be out of date until you reconnect.",
                                Toast.LENGTH_LONG
                        ).show();
                        openHome();
                        break;

                    case OPEN_HOME:
                        openHome();
                        break;

                    case SIGN_OUT:
                        // Disable auto-login for unverified accounts
                        loginPreferences.edit()
                                .putBoolean("remember_me", false)
                                .apply();

                        mAuth.signOut();
                        showWelcome(buttonEmailLogin);
                        break;

                    default:
                        showWelcome(buttonEmailLogin);
                        break;
                }
            });

        } else {

            // No saved Firebase session
            keepSplashScreen = false;
        }
    }

    private void openHome() {
        Intent intent = new Intent(
                WelcomeActivity.this,
                HomeActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void showWelcome(Button buttonEmailLogin) {
        buttonEmailLogin.setEnabled(true);
        keepSplashScreen = false;
    }
}
