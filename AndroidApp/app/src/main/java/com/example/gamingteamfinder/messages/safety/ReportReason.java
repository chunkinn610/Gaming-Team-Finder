package com.example.gamingteamfinder.messages.safety;

import androidx.annotation.NonNull;

/**
 * Reasons a player can be reported for.
 * The id is what is stored in Firestore and checked by the rules.
 */
public enum ReportReason {

    SPAM("spam", "Spam or advertising"),
    HARASSMENT("harassment", "Harassment or hate speech"),
    SCAM("scam", "Scam or account selling"),
    INAPPROPRIATE_PROFILE("inappropriate_profile", "Inappropriate name or profile"),
    CHEATING("cheating", "Cheating or boosting"),
    OTHER("other", "Something else");

    @NonNull
    public final String id;

    @NonNull
    public final String label;

    ReportReason(@NonNull String id, @NonNull String label) {
        this.id = id;
        this.label = label;
    }
}
