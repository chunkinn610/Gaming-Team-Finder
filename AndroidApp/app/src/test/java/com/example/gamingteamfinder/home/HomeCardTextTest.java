package com.example.gamingteamfinder.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class HomeCardTextTest {

    @Test
    public void greeting_withAndWithoutName() {
        assertEquals("Welcome back, Kien", HomeCardText.greeting("  Kien "));
        assertEquals("Welcome back", HomeCardText.greeting(null));
        assertEquals("Welcome back", HomeCardText.greeting("  "));
    }

    @Test
    public void initials_oneOrTwoWords() {
        assertEquals("K", HomeCardText.initials("kien"));
        assertEquals("PK", HomeCardText.initials("Pham  Kien"));
        assertEquals("?", HomeCardText.initials(""));
        assertEquals("?", HomeCardText.initials(null));
    }

    @Test
    public void chipOrNull_hidesEmptyValues() {
        assertEquals("Gold II", HomeCardText.chipOrNull(" Gold II "));
        assertNull(HomeCardText.chipOrNull(null));
        assertNull(HomeCardText.chipOrNull(" "));
        assertNull(HomeCardText.chipOrNull("Not set yet"));
    }

    @Test
    public void gameAndRank_onlyTheSetParts() {
        assertEquals("Valorant · Diamond 1", HomeCardText.gameAndRank("Valorant", "Diamond 1"));
        assertEquals("Valorant", HomeCardText.gameAndRank("Valorant", ""));
        assertEquals("Gold II", HomeCardText.gameAndRank(null, "Gold II"));
        assertEquals("", HomeCardText.gameAndRank(null, " "));
    }
}
