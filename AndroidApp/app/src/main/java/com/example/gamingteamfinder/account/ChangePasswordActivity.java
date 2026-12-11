package com.example.gamingteamfinder.account;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.gamingteamfinder.ForgotPasswordActivity;
import com.example.gamingteamfinder.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Change password for a signed-in player (Settings > Account).
 * Checks the current password with Firebase first, then sets the new one,
 * then signs out and opens Log in.
 */
public class ChangePasswordActivity extends AppCompatActivity {

    /**
     * Set on the Forgot password flow when a signed-in player opens it from here.
     * Those screens then hide "Back to log in", which only makes sense when signed out.
     */
    public static final String EXTRA_SIGNED_IN = "reset_from_signed_in";

    private EditText editCurrent;
    private EditText editNew;
    private EditText editConfirm;
    private TextView textCurrentError;
    private TextView textNewError;
    private TextView textConfirmError;
    private TextView textError;
    private Button buttonSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        editCurrent = findViewById(R.id.editChangePasswordCurrent);
        editNew = findViewById(R.id.editChangePasswordNew);
        editConfirm = findViewById(R.id.editChangePasswordConfirm);
        textCurrentError = findViewById(R.id.textChangePasswordCurrentError);
        textNewError = findViewById(R.id.textChangePasswordNewError);
        textConfirmError = findViewById(R.id.textChangePasswordConfirmError);
        textError = findViewById(R.id.textChangePasswordError);
        buttonSave = findViewById(R.id.buttonChangePasswordSave);

        findViewById(R.id.buttonChangePasswordBack).setOnClickListener(v -> finish());
        buttonSave.setOnClickListener(v -> save());
        findViewById(R.id.textChangePasswordForgot).setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPasswordActivity.class);
            intent.putExtra("prefill_email", user.getEmail());
            intent.putExtra(EXTRA_SIGNED_IN, true);
            startActivity(intent);
        });
    }

    private void save() {
        clearErrors();
        String current = editCurrent.getText().toString();
        String next = editNew.getText().toString();
        String confirm = editConfirm.getText().toString();

        String error = AccountFormRules.checkPasswordChange(current, next, confirm);
        if (error != null) {
            showError(AccountFormRules.fieldOf(error), error);
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            showError(null, "Please log in again.");
            return;
        }
        String email = user.getEmail();

        setBusy(true);
        AuthCredential credential = EmailAuthProvider.getCredential(email, current);
        user.reauthenticate(credential).addOnCompleteListener(check -> {
            if (!check.isSuccessful()) {
                setBusy(false);
                Exception e = check.getException();
                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                    showError(AccountFormRules.Field.CURRENT_PASSWORD,
                            "Current password is incorrect.");
                } else {
                    showError(null, messageFor(e));
                }
                return;
            }
            user.updatePassword(next).addOnCompleteListener(update -> {
                if (update.isSuccessful()) {
                    SignOutToLogin.afterPasswordChange(this, email);
                    return;
                }
                setBusy(false);
                Exception e = update.getException();
                if (e instanceof FirebaseAuthWeakPasswordException) {
                    showError(AccountFormRules.Field.NEW_PASSWORD,
                            AccountFormRules.NEW_PASSWORD_LENGTH);
                } else {
                    showError(null, messageFor(e));
                }
            });
        });
    }

    private static String messageFor(Exception e) {
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Too many attempts. Please wait a few minutes and try again.";
        }
        if (e instanceof FirebaseNetworkException) {
            return "No internet connection. Please try again.";
        }
        return "Could not change your password. Please try again.";
    }

    private void showError(AccountFormRules.Field field, String message) {
        TextView target = textError;
        if (field == AccountFormRules.Field.CURRENT_PASSWORD) {
            target = textCurrentError;
        } else if (field == AccountFormRules.Field.NEW_PASSWORD) {
            target = textNewError;
        } else if (field == AccountFormRules.Field.CONFIRM_PASSWORD) {
            target = textConfirmError;
        }
        target.setText(message);
        target.setVisibility(View.VISIBLE);
    }

    private void clearErrors() {
        for (TextView t : new TextView[]{textCurrentError, textNewError, textConfirmError, textError}) {
            t.setVisibility(View.GONE);
        }
    }

    private void setBusy(boolean busy) {
        buttonSave.setEnabled(!busy);
        buttonSave.setText(busy ? "Updating..." : "Update password");
    }
}
