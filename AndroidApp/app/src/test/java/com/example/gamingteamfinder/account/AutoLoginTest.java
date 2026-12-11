package com.example.gamingteamfinder.account;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AutoLoginTest {

    @Test
    public void onlineAndVerified_opensHome() {
        assertEquals(AutoLogin.Result.OPEN_HOME, AutoLogin.decide(true, false, true));
    }

    @Test
    public void onlineButNotVerified_signsOut() {
        assertEquals(AutoLogin.Result.SIGN_OUT, AutoLogin.decide(true, false, false));
    }

    @Test
    public void offlineWithVerifiedSavedSession_opensHomeOffline() {
        assertEquals(AutoLogin.Result.OPEN_HOME_OFFLINE, AutoLogin.decide(false, true, true));
    }

    @Test
    public void offlineWithUnverifiedSavedSession_showsWelcome() {
        assertEquals(AutoLogin.Result.SHOW_WELCOME, AutoLogin.decide(false, true, false));
    }

    @Test
    public void otherError_showsWelcome() {
        assertEquals(AutoLogin.Result.SHOW_WELCOME, AutoLogin.decide(false, false, true));
    }
}
