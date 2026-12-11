package com.example.gamingteamfinder.account;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.settings.EmailMask;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Change email for a signed-in player (Settings > Account).
 * Checks the current password, then Firebase emails a link to the new address.
 * The email changes only when that link is opened; Firebase then signs the
 * player out everywhere and they log in with the new email.
 * The email lives only in Firebase Auth, so no Firestore data changes.
 */
public class ChangeEmailActivity extends AppCompatActivity {

    private EditText editNewEmail;
    private EditText editPassword;
    private TextView textNewEmailError;
    private TextView textPasswordError;
    private TextView textError;
    private TextView textSent;
    private Button buttonSend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_email);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        ((TextView) findViewById(R.id.textChangeEmailCurrent))
                .setText(EmailMask.mask(user.getEmail()));
        editNewEmail = findViewById(R.id.editChangeEmailNew);
        editPassword = findViewById(R.id.editChangeEmailPassword);
        textNewEmailError = findViewById(R.id.textChangeEmailNewError);
        textPasswordError = findViewById(R.id.textChangeEmailPasswordError);
        textError = findViewById(R.id.textChangeEmailError);
        textSent = findViewById(R.id.textChangeEmailSent);
        buttonSend = findViewById(R.id.buttonChangeEmailSend);

        findViewById(R.id.buttonChangeEmailBack).setOnClickListener(v -> finish());
        buttonSend.setOnClickListener(v -> send());
    }

    private void send() {
        clearErrors();
        String newEmail = editNewEmail.getText().toString().trim();
        String password = editPassword.getText().toString();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            showError(textError, "Please log in again.");
            return;
        }

        String error = AccountFormRules.checkEmailChange(user.getEmail(), newEmail, password);
        if (error != null) {
            showError(AccountFormRules.fieldOf(error) == AccountFormRules.Field.NEW_EMAIL
                    ? textNewEmailError : textPasswordError, error);
            return;
        }

        setBusy(true);
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
        user.reauthenticate(credential).addOnCompleteListener(check -> {
            if (!check.isSuccessful()) {
                setBusy(false);
                Exception e = check.getException();
                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                    showError(textPasswordError, "Current password is incorrect.");
                } else {
                    showError(textError, messageFor(e));
                }
                return;
            }
            user.verifyBeforeUpdateEmail(newEmail).addOnCompleteListener(task -> {
                setBusy(false);
                if (task.isSuccessful()) {
                    editPassword.setText("");
                    textSent.setText("✓  Link sent to " + newEmail
                            + ". Open it to finish changing your email.");
                    textSent.setVisibility(View.VISIBLE);
                    buttonSend.setText("Send link again");
                    return;
                }
                Exception e = task.getException();
                if (e instanceof FirebaseAuthUserCollisionException) {
                    showError(textNewEmailError, "This email is already used by another account.");
                } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                    showError(textNewEmailError, AccountFormRules.INVALID_EMAIL);
                } else {
                    showError(textError, messageFor(e));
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
        return "Could not send the verification link. Please try again.";
    }

    private void showError(TextView target, String message) {
        target.setText(message);
        target.setVisibility(View.VISIBLE);
    }

    private void clearErrors() {
        for (TextView t : new TextView[]{textNewEmailError, textPasswordError, textError}) {
            t.setVisibility(View.GONE);
        }
    }

    private void setBusy(boolean busy) {
        buttonSend.setEnabled(!busy);
        if (busy) {
            buttonSend.setText("Sending...");
        } else if (textSent.getVisibility() != View.VISIBLE) {
            buttonSend.setText("Send verification link");
        } else {
            buttonSend.setText("Send link again");
        }
    }
}
