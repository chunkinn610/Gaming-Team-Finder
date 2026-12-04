package com.example.gamingteamfinder.friends;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FriendSearchTest {

    @Test
    public void emptyQueryMatchesEveryone() {
        assertTrue(FriendSearch.matches("Alex", ""));
        assertTrue(FriendSearch.matches("Alex", "   "));
        assertTrue(FriendSearch.matches(null, null));
    }

    @Test
    public void matchesPartOfNameIgnoringCase() {
        assertTrue(FriendSearch.matches("Alex Mendez", "men"));
        assertTrue(FriendSearch.matches("Alex Mendez", "  ALEX "));
    }

    @Test
    public void noMatch() {
        assertFalse(FriendSearch.matches("Alex Mendez", "linh"));
        assertFalse(FriendSearch.matches(null, "a"));
    }
}
