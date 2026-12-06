package com.example.gamingteamfinder.account;

import java.util.regex.Pattern;

/**
 * Checks the Change password and Change email forms before anything is sent to
 * Firebase. Plain Java so it can be unit tested without a phone.
 * Each check returns an error message to show, or null when the input is fine.
 */
public final class AccountFormRules {

    /** Same limits as sign-up and Reset password. */
    public static final int MIN_PASSWORD = 6;
    public static final int MAX_PASSWORD = 128;

    public static final String NEED_CURRENT_PASSWORD = "Enter your current password.";
    public static final String NEW_PASSWORD_LENGTH =
            "New password must be 6 to 128 characters.";
    public static final String PASSWORDS_DO_NOT_MATCH = "New passwords do not match.";
    public static final String SAME_AS_CURRENT_PASSWORD =
            "Choose a password different from your current one.";
    public static final String INVALID_EMAIL = "Enter a valid email address.";
    public static final String SAME_AS_CURRENT_EMAIL = "This is already your email.";

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    /** Which input an error belongs under, so the screen can show it in red below that box. */
    public enum Field { CURRENT_PASSWORD, NEW_PASSWORD, CONFIRM_PASSWORD, NEW_EMAIL }

    private AccountFormRules() {
    }

    /** The input box an error from this class belongs to (null for unknown messages). */
    public static Field fieldOf(String error) {
        if (error == null) {
            return null;
        }
        switch (error) {
            case NEED_CURRENT_PASSWORD:
                return Field.CURRENT_PASSWORD;
            case NEW_PASSWORD_LENGTH:
            case SAME_AS_CURRENT_PASSWORD:
                return Field.NEW_PASSWORD;
            case PASSWORDS_DO_NOT_MATCH:
                return Field.CONFIRM_PASSWORD;
            case INVALID_EMAIL:
            case SAME_AS_CURRENT_EMAIL:
                return Field.NEW_EMAIL;
            default:
                return null;
        }
    }

    public static String checkPasswordChange(String current, String next, String confirm) {
        if (isBlank(current)) {
            return NEED_CURRENT_PASSWORD;
        }
        int length = next == null ? 0 : next.length();
        if (length < MIN_PASSWORD || length > MAX_PASSWORD) {
            return NEW_PASSWORD_LENGTH;
        }
        if (!next.equals(confirm)) {
            return PASSWORDS_DO_NOT_MATCH;
        }
        if (next.equals(current)) {
            return SAME_AS_CURRENT_PASSWORD;
        }
        return null;
    }

    public static String checkEmailChange(String currentEmail, String newEmail, String password) {
        String email = newEmail == null ? "" : newEmail.trim();
        if (!EMAIL.matcher(email).matches()) {
            return INVALID_EMAIL;
        }
        if (currentEmail != null && email.equalsIgnoreCase(currentEmail.trim())) {
            return SAME_AS_CURRENT_EMAIL;
        }
        if (isBlank(password)) {
            return NEED_CURRENT_PASSWORD;
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
