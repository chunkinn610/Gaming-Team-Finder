package com.example.gamingteamfinder.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProfileTextTest {

    @Test
    public void emptyValuesShowNotSet() {
        assertEquals(ProfileText.NOT_SET, ProfileText.valueOrNotSet(null));
        assertEquals(ProfileText.NOT_SET, ProfileText.valueOrNotSet("   "));
        assertEquals("Gold", ProfileText.valueOrNotSet("Gold"));
    }

    @Test
    public void emptyNamesShowNewPlayer() {
        assertEquals(ProfileText.NEW_PLAYER, ProfileText.displayNameOrDefault(null));
        assertEquals(ProfileText.NEW_PLAYER, ProfileText.displayNameOrDefault(""));
        assertEquals("Kien", ProfileText.displayNameOrDefault("Kien"));
    }

    @Test
    public void placeholdersAreRecognised() {
        assertTrue(ProfileText.isPlaceholder(null));
        assertTrue(ProfileText.isPlaceholder(" "));
        assertTrue(ProfileText.isPlaceholder(ProfileText.NOT_SET));
        assertTrue(ProfileText.isPlaceholder(ProfileText.NEW_PLAYER));
        assertFalse(ProfileText.isPlaceholder("Faker"));
    }
}
