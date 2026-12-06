package com.example.gamingteamfinder.profile;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AvatarInitialsTest {

    @Test
    public void twoWordsGiveTwoLetters() {
        assertEquals("KP", AvatarInitials.of("Kien Pham"));
        assertEquals("KP", AvatarInitials.of("kien pham trung"));
    }

    @Test
    public void oneWordGivesOneLetter() {
        assertEquals("K", AvatarInitials.of("kien"));
        assertEquals("F", AvatarInitials.of("Faker"));
    }

    @Test
    public void extraSpacesAreIgnored() {
        assertEquals("K", AvatarInitials.of("   kien  "));
        assertEquals("KP", AvatarInitials.of(" Kien \t  Pham "));
    }

    @Test
    public void digitsAndSymbolsAreKept() {
        assertEquals("1G", AvatarInitials.of("1st Gamer"));
        assertEquals("_", AvatarInitials.of("_xX_"));
    }

    @Test
    public void missingNameShowsQuestionMark() {
        assertEquals("?", AvatarInitials.of(null));
        assertEquals("?", AvatarInitials.of(""));
        assertEquals("?", AvatarInitials.of("   "));
    }

    @Test
    public void placeholderNamesShowLettersInOf() {
        // Screens that use of() show "NS" for "Not set yet", as before
        assertEquals("NS", AvatarInitials.of(ProfileText.NOT_SET));
    }

    @Test
    public void ofPlayerHidesPlaceholderNames() {
        assertEquals("?", AvatarInitials.ofPlayer(ProfileText.NOT_SET));
        assertEquals("?", AvatarInitials.ofPlayer(ProfileText.NEW_PLAYER));
        assertEquals("?", AvatarInitials.ofPlayer(null));
        assertEquals("KP", AvatarInitials.ofPlayer("Kien Pham"));
    }
}
