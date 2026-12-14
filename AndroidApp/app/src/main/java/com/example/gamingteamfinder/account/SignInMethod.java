package com.example.gamingteamfinder.account;

import java.util.Collection;

/**
 * How an account signs in, from its Firebase provider IDs
 * ("password", "google.com", ...). Plain values only, so it can be
 * unit tested without Firebase.
 */
public final class SignInMethod {

    public static final String PASSWORD = "password";
    public static final String GOOGLE = "google.com";

    private final boolean hasPassword;
    private final boolean hasGoogle;

    private SignInMethod(boolean hasPassword, boolean hasGoogle) {
        this.hasPassword = hasPassword;
        this.hasGoogle = hasGoogle;
    }

    public static SignInMethod fromProviderIds(Collection<String> providerIds) {
        boolean password = providerIds != null && providerIds.contains(PASSWORD);
        boolean google = providerIds != null && providerIds.contains(GOOGLE);
        return new SignInMethod(password, google);
    }

    public boolean usesGoogle() {
        return hasGoogle;
    }

    /** Change password only makes sense when the account has a password. */
    public boolean canChangePassword() {
        return hasPassword;
    }

    /**
     * The email of a Google account comes from Google, so it cannot be
     * changed in the app.
     */
    public boolean canChangeEmail() {
        return hasPassword && !hasGoogle;
    }
}
