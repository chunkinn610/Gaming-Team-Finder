package com.example.gamingteamfinder.account;

import android.app.Activity;
import android.content.Intent;

import com.example.gamingteamfinder.EmailLoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * After a password change the old sign-in is no longer valid, so the player is
 * signed out on purpose and sent to Log in (Kien's choice: every password change
 * ends with logging in again). Marks the profile offline first, like Log out does.
 */
public final class SignOutToLogin {

    private SignOutToLogin() {
    }

    public static void afterPasswordChange(Activity activity, String email) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            openLogin(activity, email);
            return;
        }
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .update("isOnline", false, "lastSeen", FieldValue.serverTimestamp())
                // A missing profile or an expired session must not block the sign-out.
                .addOnCompleteListener(task -> {
                    FirebaseAuth.getInstance().signOut();
                    openLogin(activity, email);
                });
    }

    private static void openLogin(Activity activity, String email) {
        Intent intent = new Intent(activity, EmailLoginActivity.class);
        // Same extras as Reset password: Log in shows "Password changed successfully!"
        intent.putExtra("password_reset_success", true);
        intent.putExtra("prefill_email", email);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
