
package com.example.gamingteamfinder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.gamingteamfinder.account.AutoLogin;
import com.example.gamingteamfinder.account.GoogleSignIn;
import com.example.gamingteamfinder.profile.UserProfileInitializer;
import com.google.firebase.firestore.FirebaseFirestore;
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

        // Continue with Google: no email verification step, new players
        // get a basic profile like a newly verified email account
        Button buttonGoogleLogin =
                findViewById(R.id.buttonGoogleLogin);

        buttonGoogleLogin.setOnClickListener(v ->
                signInWithGoogle(buttonEmailLogin, buttonGoogleLogin));

        // The quick picker only lists accounts already on the phone;
        // this opens Google's full chooser with "Add another account"
        findViewById(R.id.buttonGoogleAnotherAccount).setOnClickListener(v -> {
            setButtonsEnabled(buttonEmailLogin, buttonGoogleLogin, false);
            GoogleSignIn.addAccountAndSignIn(this,
                    googleCallback(buttonEmailLogin, buttonGoogleLogin));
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

    private void signInWithGoogle(Button buttonEmailLogin, Button buttonGoogleLogin) {

        setButtonsEnabled(buttonEmailLogin, buttonGoogleLogin, false);

        GoogleSignIn.start(this, googleCallback(buttonEmailLogin, buttonGoogleLogin));
    }

    // Shared by the account picker and the "Add account" step
    private GoogleSignIn.Callback googleCallback(Button buttonEmailLogin,
                                                 Button buttonGoogleLogin) {
        return new GoogleSignIn.Callback() {
            @Override
            public void onSignedIn(FirebaseUser user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                // There is no Remember me box for Google: keep the player
                // signed in, like an email login with Remember me on
                getSharedPreferences("gtf_login_preferences", MODE_PRIVATE)
                        .edit()
                        .putBoolean("remember_me", true)
                        .apply();

                UserProfileInitializer.ensureProfile(
                        FirebaseFirestore.getInstance(), user);

                openHome();
            }

            @Override
            public void onCancelled() {
                // Closing any step returns to Welcome without an error
                setButtonsEnabled(buttonEmailLogin, buttonGoogleLogin, true);
            }

            @Override
            public void onNoAccount() {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showNoGoogleAccountDialog(buttonEmailLogin, buttonGoogleLogin);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setButtonsEnabled(buttonEmailLogin, buttonGoogleLogin, true);
                Toast.makeText(WelcomeActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };
    }

    // Asked before opening Android's "Add account" screen
    private void showNoGoogleAccountDialog(Button buttonEmailLogin, Button buttonGoogleLogin) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("No Google account on this device")
                .setMessage("Add a Google account to this phone to continue with Google.")
                .setNegativeButton("Cancel", (dialog, which) ->
                        setButtonsEnabled(buttonEmailLogin, buttonGoogleLogin, true))
                .setPositiveButton("Add account", (dialog, which) ->
                        GoogleSignIn.addAccountAndSignIn(this,
                                googleCallback(buttonEmailLogin, buttonGoogleLogin)))
                .setOnCancelListener(dialog ->
                        setButtonsEnabled(buttonEmailLogin, buttonGoogleLogin, true))
                .show();
    }

    private void setButtonsEnabled(Button buttonEmailLogin, Button buttonGoogleLogin,
                                   boolean enabled) {
        buttonEmailLogin.setEnabled(enabled);
        buttonGoogleLogin.setEnabled(enabled);
    }

    private void showWelcome(Button buttonEmailLogin) {
        buttonEmailLogin.setEnabled(true);
        keepSplashScreen = false;
    }
}
