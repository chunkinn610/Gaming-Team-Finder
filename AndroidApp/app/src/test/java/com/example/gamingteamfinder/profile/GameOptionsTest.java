package com.example.gamingteamfinder.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;

public class GameOptionsTest {

    @Test
    public void ranksAndRolesDependOnTheGame() {
        assertTrue(GameOptions.ranksFor(GameOptions.LEAGUE).contains("Emerald"));
        assertTrue(GameOptions.ranksFor(GameOptions.VALORANT).contains("Ascendant"));
        assertTrue(GameOptions.rolesFor(GameOptions.LEAGUE).contains("Jungle"));
        assertTrue(GameOptions.rolesFor(GameOptions.VALORANT).contains("Duelist"));
    }

    @Test
    public void noGameMeansNoRanksOrRoles() {
        assertTrue(GameOptions.ranksFor(null).isEmpty());
        assertTrue(GameOptions.ranksFor("Chess").isEmpty());
        assertTrue(GameOptions.rolesFor(null).isEmpty());
    }

    @Test
    public void allRanksHasNoDuplicates() {
        List<String> ranks = GameOptions.allRanks();
        assertEquals(new HashSet<>(ranks).size(), ranks.size());
        assertTrue(ranks.contains("Challenger"));
        assertTrue(ranks.contains("Radiant"));
    }

    @Test
    public void allRolesHasBothGames() {
        assertEquals(11, GameOptions.allRoles().size());
    }

    @Test
    public void matchIgnoresCaseAndSpaces() {
        assertEquals("Gold", GameOptions.match("  gOLd ", GameOptions.allRanks()));
        assertEquals("Valorant", GameOptions.match("VALORANT", GameOptions.GAMES));
    }

    @Test
    public void matchReadsOldFreeTextValues() {
        assertEquals("Gold", GameOptions.match("gold 2", GameOptions.allRanks()));
        assertEquals("Immortal", GameOptions.match("Immortal 3", GameOptions.allRanks()));
        assertEquals(GameOptions.LEAGUE, GameOptions.match("lol", GameOptions.GAMES));
        assertEquals(GameOptions.LEAGUE, GameOptions.match("League", GameOptions.GAMES));
    }

    @Test
    public void matchReturnsNullWhenNothingFits() {
        assertNull(GameOptions.match(null, GameOptions.GAMES));
        assertNull(GameOptions.match("   ", GameOptions.GAMES));
        assertNull(GameOptions.match("Plat", GameOptions.allRanks()));
        assertNull(GameOptions.match("Goldfish", GameOptions.allRanks()));
    }
}
