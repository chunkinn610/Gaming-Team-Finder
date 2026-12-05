package com.example.gamingteamfinder.settings;

/**
 * Hides most of an email address for the Account screen,
 * for example "kienpham@gmail.com" becomes "kie•••@gmail.com".
 * Plain values only, so it can be unit tested without a phone.
 */
public final class EmailMask {

    private EmailMask() {
    }

    public static String mask(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "";
        }
        String value = email.trim();
        int at = value.indexOf('@');
        if (at <= 0) {
            return value;
        }
        String name = value.substring(0, at);
        int keep = Math.min(3, Math.max(1, name.length() - 1));
        return name.substring(0, keep) + "•••" + value.substring(at);
    }
}
