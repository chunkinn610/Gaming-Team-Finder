package com.example.gamingteamfinder.utils;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.FirebaseFirestoreException;

/**
 * Turns a failed Firebase call into a short sentence a player can act on,
 * instead of showing raw error text such as "PERMISSION_DENIED: Missing or
 * insufficient permissions."
 */
public final class FriendlyErrors {

    public static final String NO_CONNECTION = "Check your internet connection and try again.";
    public static final String NO_PERMISSION = "You are not allowed to do this.";
    public static final String GONE = "It no longer exists.";
    public static final String TRY_AGAIN = "Please try again.";

    private FriendlyErrors() {
    }

    /** "Couldn't leave the team. Check your internet connection and try again." */
    public static String message(String whatFailed, Exception e) {
        return whatFailed + " " + reason(e);
    }

    /** Why it failed, in plain words. */
    public static String reason(Exception e) {
        if (e instanceof FirebaseNetworkException) {
            return NO_CONNECTION;
        }
        if (e instanceof FirebaseFirestoreException) {
            return reasonForCode(((FirebaseFirestoreException) e).getCode().name());
        }
        // Our own checks (for example in team transactions) already use plain words
        if (e instanceof IllegalStateException && e.getMessage() != null
                && !e.getMessage().trim().isEmpty()) {
            String text = e.getMessage().trim();
            return text.endsWith(".") ? text : text + ".";
        }
        return TRY_AGAIN;
    }

    /** Firestore error code name (for example "UNAVAILABLE") to plain words. */
    public static String reasonForCode(String code) {
        if (code == null) {
            return TRY_AGAIN;
        }
        switch (code) {
            case "UNAVAILABLE":
            case "DEADLINE_EXCEEDED":
                return NO_CONNECTION;
            case "PERMISSION_DENIED":
            case "UNAUTHENTICATED":
                return NO_PERMISSION;
            case "NOT_FOUND":
                return GONE;
            default:
                return TRY_AGAIN;
        }
    }

    /** The Firestore error code name, or null when it is another kind of error. */
    public static String firestoreCode(Exception e) {
        return e instanceof FirebaseFirestoreException
                ? ((FirebaseFirestoreException) e).getCode().name()
                : null;
    }
}
