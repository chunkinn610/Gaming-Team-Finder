package com.example.gamingteamfinder.friends;

import java.util.Locale;

/**
 * Matches a friend's name against the text typed in the Friends search box.
 * Plain values only, so it can be unit tested without a phone.
 */
public final class FriendSearch {

    private FriendSearch() {
    }

    /** True when the query is empty or the name contains it, ignoring case and outer spaces. */
    public static boolean matches(String name, String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        if (name == null) {
            return false;
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return name.toLowerCase(Locale.ROOT).contains(q);
    }
}
