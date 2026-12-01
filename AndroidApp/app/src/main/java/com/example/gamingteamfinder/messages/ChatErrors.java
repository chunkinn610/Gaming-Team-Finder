package com.example.gamingteamfinder.messages;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.FirebaseFirestoreException;

/**
 * Turns chat write errors into short messages for the user.
 */
public final class ChatErrors {

    private ChatErrors() {
    }

    public static String sendFailure(@NonNull Exception e) {

        if (e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode()
                == FirebaseFirestoreException.Code.PERMISSION_DENIED) {

            // Firestore rules only allow chat between friends who have
            // not blocked each other
            return "Message not sent. You can only message players on your friends list.";
        }

        return "Message not sent. Check your connection and try again.";
    }
}
