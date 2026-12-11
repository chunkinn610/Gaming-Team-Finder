package com.example.gamingteamfinder.account;

/**
 * Decides what the Welcome screen does for a saved session when Remember me is on.
 * Plain values only, so it can be unit tested without Firebase.
 */
public final class AutoLogin {

    public enum Result {
        /** Session refreshed and the email is verified. */
        OPEN_HOME,
        /** No network: trust the saved session and open Home with an offline notice. */
        OPEN_HOME_OFFLINE,
        /** Session refreshed but the email is not verified: turn off auto-login and sign out. */
        SIGN_OUT,
        /** Anything else (account removed, other errors): show the Welcome screen. */
        SHOW_WELCOME
    }

    private AutoLogin() {
    }

    /**
     * @param reloadSucceeded  the session refresh finished without an error
     * @param networkError     the refresh failed because there is no connection
     * @param verifiedNow      email verified, read after the refresh (or from the saved session if it failed)
     */
    public static Result decide(boolean reloadSucceeded, boolean networkError, boolean verifiedNow) {
        if (reloadSucceeded) {
            return verifiedNow ? Result.OPEN_HOME : Result.SIGN_OUT;
        }
        if (networkError && verifiedNow) {
            return Result.OPEN_HOME_OFFLINE;
        }
        return Result.SHOW_WELCOME;
    }
}
