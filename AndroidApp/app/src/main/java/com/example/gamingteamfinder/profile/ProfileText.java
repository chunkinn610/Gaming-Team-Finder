package com.example.gamingteamfinder.profile;

/**
 * Text shown for profile fields a player has not filled in yet.
 * Used by every screen that shows another player's profile, so the
 * wording stays the same everywhere.
 */
public final class ProfileText {

    /** Shown in any profile field that is empty. */
    public static final String NOT_SET = "Not set yet";

    /** Shown instead of a display name for players who have not picked one. */
    public static final String NEW_PLAYER = "New Player";

    private ProfileText() {
    }

    /** Returns the value, or "Not set yet" when it is missing or blank. */
    public static String valueOrNotSet(String value) {
        if (value == null || value.trim().isEmpty()) {
            return NOT_SET;
        }
        return value;
    }

    /** Returns the display name, or "New Player" when it is missing or blank. */
    public static String displayNameOrDefault(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) {
            return NEW_PLAYER;
        }
        return displayName;
    }

    /** True when the text is one of the placeholders above. */
    public static boolean isPlaceholder(String value) {
        return value == null
                || value.trim().isEmpty()
                || NOT_SET.equals(value)
                || NEW_PLAYER.equals(value);
    }
}
