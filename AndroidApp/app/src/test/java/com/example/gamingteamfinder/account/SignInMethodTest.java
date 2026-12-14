package com.example.gamingteamfinder.account;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class SignInMethodTest {

    @Test
    public void emailAndPassword_canChangeBoth() {
        SignInMethod method = SignInMethod.fromProviderIds(
                Arrays.asList("firebase", "password"));
        assertFalse(method.usesGoogle());
        assertTrue(method.canChangePassword());
        assertTrue(method.canChangeEmail());
    }

    @Test
    public void googleOnly_cannotChangeEither() {
        SignInMethod method = SignInMethod.fromProviderIds(
                Arrays.asList("firebase", "google.com"));
        assertTrue(method.usesGoogle());
        assertFalse(method.canChangePassword());
        assertFalse(method.canChangeEmail());
    }

    @Test
    public void googleAndPassword_keepsPasswordButNotEmail() {
        SignInMethod method = SignInMethod.fromProviderIds(
                Arrays.asList("firebase", "password", "google.com"));
        assertTrue(method.usesGoogle());
        assertTrue(method.canChangePassword());
        assertFalse(method.canChangeEmail());
    }

    @Test
    public void noProviders_allowsNothing() {
        SignInMethod method = SignInMethod.fromProviderIds(Collections.emptyList());
        assertFalse(method.usesGoogle());
        assertFalse(method.canChangePassword());
        assertFalse(method.canChangeEmail());

        assertFalse(SignInMethod.fromProviderIds(null).canChangePassword());
    }
}
