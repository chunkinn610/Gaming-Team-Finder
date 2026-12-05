package com.example.gamingteamfinder.home;

import com.example.gamingteamfinder.profile.GameOptions;
import com.example.gamingteamfinder.profile.ProfileText;

/**
 * Text for the Home welcome card and the Friends list rows.
 * Plain values only, so it can be unit tested without a phone.
 */
public final class HomeCardText {

    private HomeCardText() {
    }

    /** "Welcome back, Kien", or "Welcome back" when there is no name. */
    public static String greeting(String displayName) {
        if (isBlank(displayName)) {
            return "Welcome back";
        }
        return "Welcome back, " + displayName.trim();
    }

    /** One or two capital letters for an avatar, or "?" when there is no name. */
    public static String initials(String displayName) {
        if (isBlank(displayName)) {
            return "?";
        }
        String[] parts = displayName.trim().split("\\s+");
        if (parts.length >= 2) {
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        }
        return parts[0].substring(0, 1).toUpperCase();
    }

    /** Text for a chip, or null when the value is empty or "Not set yet" and the chip should be hidden. */
    public static String chipOrNull(String value) {
        return ProfileText.isPlaceholder(value) ? null : value.trim();
    }

    /**
     * "Valorant · Diamond 1", only the part that is set, or "" when neither
     * is set. Older saved values are tidied: "lol" · "silver" shows as
     * "League of Legends · Silver".
     */
    public static String gameAndRank(String game, String rank) {
        String g = chipOrNull(game);
        String r = chipOrNull(rank);
        if (r != null) r = GameOptions.displayRank(r, g);
        if (g != null) g = GameOptions.displayGame(g);
        if (g != null && r != null) {
            return g + " · " + r;
        }
        if (g != null) {
            return g;
        }
        return r != null ? r : "";
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
