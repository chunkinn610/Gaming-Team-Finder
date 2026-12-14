
package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gamingteamfinder.home.HomeCardText;
import com.example.gamingteamfinder.profile.ProfileText;
import com.example.gamingteamfinder.settings.EmailMask;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

public class AccountActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account);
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

        // Back to Settings
        findViewById(R.id.buttonAccountBack).setOnClickListener(v -> {

            Intent intent = new Intent(
                    AccountActivity.this,
                    SettingsActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP |
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);
            finish();
        });

        showSignedInUser();

        findViewById(R.id.accountChangeEmail).setOnClickListener(v ->
                startActivity(new Intent(this,
                        com.example.gamingteamfinder.account.ChangeEmailActivity.class)));
        findViewById(R.id.accountChangePassword).setOnClickListener(v ->
                startActivity(new Intent(this,
                        com.example.gamingteamfinder.account.ChangePasswordActivity.class)));

        // Open custom Log Out dialog
        findViewById(R.id.accountLogout).setOnClickListener(v -> {
            showLogoutDialog();
        });
    }

    /** Fills the header card: initials, name, masked email, verified chip, Riot ID. */
    private void showSignedInUser() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }

        ((TextView) findViewById(R.id.textAccountEmail)).setText(EmailMask.mask(user.getEmail()));
        findViewById(R.id.textAccountVerified)
                .setVisibility(user.isEmailVerified() ? View.VISIBLE : View.GONE);

        showSignInMethod(user);

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    String name = ProfileText.displayNameOrDefault(doc.getString("displayName"));
                    ((TextView) findViewById(R.id.textAccountAvatar))
                            .setText(HomeCardText.initials(name));
                    ((TextView) findViewById(R.id.textAccountName)).setText(name);

                    String riotId = doc.getString("riotId");
                    if (riotId != null && !riotId.trim().isEmpty()) {
                        ((TextView) findViewById(R.id.textAccountRiotId)).setText(riotId.trim());
                    }
                });
    }

    /**
     * Google accounts show "Signed in with Google". Their email comes from
     * Google, so Change email is hidden; Change password is hidden unless
     * the account also has a password.
     */
    private void showSignInMethod(FirebaseUser user) {
        java.util.List<String> providerIds = new java.util.ArrayList<>();
        for (com.google.firebase.auth.UserInfo info : user.getProviderData()) {
            providerIds.add(info.getProviderId());
        }

        com.example.gamingteamfinder.account.SignInMethod method =
                com.example.gamingteamfinder.account.SignInMethod.fromProviderIds(providerIds);

        findViewById(R.id.textAccountGoogle)
                .setVisibility(method.usesGoogle() ? View.VISIBLE : View.GONE);
        findViewById(R.id.accountChangeEmail)
                .setVisibility(method.canChangeEmail() ? View.VISIBLE : View.GONE);
        findViewById(R.id.accountChangePassword)
                .setVisibility(method.canChangePassword() ? View.VISIBLE : View.GONE);
    }

    private void showLogoutDialog() {

        Dialog dialog = new Dialog(AccountActivity.this);
        dialog.setContentView(R.layout.dialog_logout);

        Window window = dialog.getWindow();

        if (window != null) {
            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );
        }

        dialog.show();

        if (window != null) {

            int margin = (int) (
                    48 * getResources().getDisplayMetrics().density
            );

            int width = getResources()
                    .getDisplayMetrics().widthPixels - margin;

            window.setLayout(
                    width,
                    WindowManager.LayoutParams.WRAP_CONTENT
            );

            window.addFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND
            );

            WindowManager.LayoutParams params =
                    window.getAttributes();

            params.dimAmount = 0.55f;
            window.setAttributes(params);
        }

        // Cancel Log Out
        dialog.findViewById(R.id.buttonCancelLogout)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                });


        // Confirm Log Out
        View confirmButton =
                dialog.findViewById(R.id.buttonConfirmLogout);

        confirmButton.setOnClickListener(v -> {

            confirmButton.setEnabled(false);
            dialog.findViewById(R.id.buttonCancelLogout)
                    .setEnabled(false);

            dialog.setCancelable(false);

            FirebaseAuth auth = FirebaseAuth.getInstance();
            FirebaseUser user = auth.getCurrentUser();

            if (user == null) {
                finishLogout(dialog, auth);
                return;
            }

            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .get()
                    .addOnSuccessListener(document -> {

                        // No profile yet: log out normally
                        if (!document.exists()) {
                            finishLogout(dialog, auth);
                            return;
                        }

                        // Profile exists: update Offline status
                        document.getReference()
                                .update(
                                        "isOnline", false,
                                        "lastSeen",
                                        FieldValue.serverTimestamp()
                                )
                                .addOnSuccessListener(unused -> {
                                    finishLogout(dialog, auth);
                                })
                                .addOnFailureListener(e -> {

                                    Toast.makeText(
                                            AccountActivity.this,
                                            "Online status could not be updated.",
                                            Toast.LENGTH_LONG
                                    ).show();

                                    finishLogout(dialog, auth);
                                });

                    })
                    .addOnFailureListener(e -> {

                        Toast.makeText(
                                AccountActivity.this,
                                "Could not check profile status.",
                                Toast.LENGTH_LONG
                        ).show();

                        finishLogout(dialog, auth);
                    });
        });

    }

    private void finishLogout(Dialog dialog, FirebaseAuth auth) {

        auth.signOut();

        // Show the Google account picker again on the next Google sign-in
        com.example.gamingteamfinder.account.GoogleSignIn.clearSavedAccount(this);

        dialog.dismiss();

        openWelcome();
    }


    private void openWelcome() {

        Intent intent = new Intent(
                AccountActivity.this,
                WelcomeActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
