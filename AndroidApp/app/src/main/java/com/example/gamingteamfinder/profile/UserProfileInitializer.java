package com.example.gamingteamfinder.profile;

import android.util.Log;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

/**
 * Makes sure every verified account has a document in "users".
 *
 * Before this, the document was only created when the player pressed
 * Save in Edit Profile, so new players did not show up in Search Players
 * and their online status could not be saved. Empty fields are shown as
 * "Not set yet" by the screens (see {@link ProfileText}).
 */
public final class UserProfileInitializer {

    private static final String TAG = "UserProfileInitializer";

    private UserProfileInitializer() {
    }

    /**
     * Creates a basic profile for the user if they do not have one yet.
     * Does nothing for signed-out or unverified accounts, and never
     * overwrites fields the player already saved.
     */
    public static void ensureProfile(FirebaseFirestore db, FirebaseUser user) {
        if (user == null || !user.isEmailVerified()) {
            return;
        }

        DocumentReference profileRef =
                db.collection("users").document(user.getUid());

        profileRef.get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        return;
                    }

                    // Public profile: never store the email here.
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("uid", user.getUid());
                    profile.put("createdAt", FieldValue.serverTimestamp());
                    profile.put("isOnline", true);
                    profile.put("lastSeen", FieldValue.serverTimestamp());

                    // merge: never wipe fields saved in the meantime.
                    profileRef.set(profile, SetOptions.merge())
                            .addOnFailureListener(e ->
                                    Log.e(TAG, "Could not create profile", e));
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Could not check profile", e));
    }
}
