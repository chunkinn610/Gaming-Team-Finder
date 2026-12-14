package com.example.gamingteamfinder.account;

import android.app.Activity;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

/**
 * "Continue with Google": picks a Google account with Credential Manager,
 * then signs in to Firebase with it.
 *
 * Flow:
 *  1. {@link #start} shows the account picker as a bottom sheet that the
 *     player can close. It never opens Android's "Add account" screen.
 *  2. With no Google account on the phone, {@link Callback#onNoAccount}
 *     lets the screen ask first. {@link #addAccountAndSignIn} then opens
 *     Android's "Add account" screen (Back closes it). The same call backs
 *     "Use another Google account" (full chooser with "Add another account").
 *  3. Closing any step calls {@link Callback#onCancelled}: no error shown.
 *
 * Accounts (Firebase keeps one account per email):
 *  - New email: a new account is created. Google emails are already
 *    verified, so there is no email verification step.
 *  - Same email as an existing account: Firebase signs in to that account
 *    (same uid, same data). If the old email/password account was never
 *    verified, Firebase removes its password, because nobody proved they
 *    own that email. The player then signs in with Google.
 *  - Non-Gmail Google accounts that match an existing email/password
 *    account fail with a collision: the player must log in with email
 *    and password instead.
 */
public final class GoogleSignIn {

    private static final String TAG = "GoogleSignIn";

    // Generated from google-services.json after Google sign-in is turned on
    // in the Firebase console. Looked up by name so the app still builds
    // before that is done.
    private static final String WEB_CLIENT_ID_RESOURCE = "default_web_client_id";

    public interface Callback {
        void onSignedIn(@NonNull FirebaseUser user);

        /** The player closed the account picker: nothing to show. */
        void onCancelled();

        /** No Google account on this phone: ask before opening "Add account". */
        void onNoAccount();

        /** A short English message for the player. */
        void onError(@NonNull String message);
    }

    private GoogleSignIn() {
    }

    /** Shows the closable account picker (bottom sheet). */
    public static void start(@NonNull Activity activity, @NonNull Callback callback) {
        String webClientId = webClientId(activity);

        if (webClientId == null) {
            callback.onError("Google sign-in is not set up yet.");
            return;
        }

        GetGoogleIdOption pickerOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build();

        request(activity, pickerOption, callback);
    }

    /**
     * Opens Google's full account chooser ("Add another account" included),
     * or Android's "Add account" screen when the phone has no Google account.
     * Used by "Use another Google account" and the no-account dialog.
     */
    public static void addAccountAndSignIn(@NonNull Activity activity,
                                           @NonNull Callback callback) {
        String webClientId = webClientId(activity);

        if (webClientId == null) {
            callback.onError("Google sign-in is not set up yet.");
            return;
        }

        request(activity,
                new GetSignInWithGoogleOption.Builder(webClientId).build(),
                callback);
    }

    private static void request(Activity activity,
                                androidx.credentials.CredentialOption option,
                                Callback callback) {

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();

        CredentialManager.create(activity).getCredentialAsync(
                activity,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        handleCredential(response.getCredential(), callback);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (e instanceof GetCredentialCancellationException) {
                            callback.onCancelled();
                            return;
                        }
                        if (e instanceof NoCredentialException) {
                            callback.onNoAccount();
                            return;
                        }
                        Log.w(TAG, "Could not get a Google account", e);
                        callback.onError("Could not sign in with Google. Please try again.");
                    }
                }
        );
    }

    /** Forgets the chosen Google account, so the picker shows again next time. */
    public static void clearSavedAccount(@NonNull Activity activity) {
        CredentialManager.create(activity).clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                new CancellationSignal(),
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        Log.w(TAG, "Could not clear Google account", e);
                    }
                }
        );
    }

    private static void handleCredential(Credential credential, Callback callback) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {
            callback.onError("Could not sign in with Google. Please try again.");
            return;
        }

        String idToken;
        try {
            idToken = GoogleIdTokenCredential.createFrom(credential.getData()).getIdToken();
        } catch (Exception e) {
            Log.w(TAG, "Bad Google credential", e);
            callback.onError("Could not sign in with Google. Please try again.");
            return;
        }

        AuthCredential firebaseCredential = GoogleAuthProvider.getCredential(idToken, null);

        FirebaseAuth.getInstance().signInWithCredential(firebaseCredential)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError("Unable to load your account.");
                        return;
                    }
                    callback.onSignedIn(user);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Firebase Google sign-in failed", e);
                    callback.onError(messageFor(e));
                });
    }

    private static String messageFor(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "An account already uses this email. "
                    + "Log in with your email and password.";
        }
        if (e instanceof FirebaseNetworkException) {
            return "No internet connection. Please try again.";
        }
        return "Could not sign in with Google. Please try again.";
    }

    @Nullable
    private static String webClientId(Activity activity) {
        int id = activity.getResources().getIdentifier(
                WEB_CLIENT_ID_RESOURCE, "string", activity.getPackageName());
        if (id == 0) {
            return null;
        }
        String value = activity.getString(id);
        return value.trim().isEmpty() ? null : value;
    }
}
