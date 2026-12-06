package com.example.gamingteamfinder.profile;

/**
 * The one or two capital letters shown in a round avatar instead of a photo,
 * for example "Kien Pham" -> "KP" and "Kien" -> "K".
 * Every screen with a text avatar uses this, so they all show the same letters.
 */
public final class AvatarInitials {

    /** Shown when there is no name to take letters from. */
    public static final String UNKNOWN = "?";

    private AvatarInitials() {
    }

    /**
     * First letter of the first two words, in capitals,
     * or "?" when the name is missing or blank.
     */
    public static String of(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) {
            return UNKNOWN;
        }

        String[] parts = displayName.trim().split("\\s+");

        if (parts.length >= 2) {
            return parts[0].substring(0, 1).toUpperCase()
                    + parts[1].substring(0, 1).toUpperCase();
        }

        return parts[0].substring(0, 1).toUpperCase();
    }

    /**
     * Like {@link #of(String)}, but also "?" for the placeholder names
     * "Not set yet" and "New Player", so they do not show as "NS" or "NP".
     */
    public static String ofPlayer(String displayName) {
        if (ProfileText.isPlaceholder(displayName)) {
            return UNKNOWN;
        }
        return of(displayName);
    }
}
