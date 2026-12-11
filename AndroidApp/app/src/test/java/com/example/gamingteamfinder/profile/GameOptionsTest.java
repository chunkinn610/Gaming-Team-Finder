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

    @Test
    public void rankChoicesIncludeTiersPerGame() {
        List<String> lol = GameOptions.rankChoicesFor(GameOptions.LEAGUE);
        assertEquals("Unranked", lol.get(0));
        assertEquals("Iron IV", lol.get(1));
        assertTrue(lol.contains("Gold II"));
        assertTrue(lol.contains("Diamond I"));
        assertEquals("Challenger", lol.get(lol.size() - 1));
        assertEquals(1 + 7 * 4 + 3, lol.size());

        List<String> val = GameOptions.rankChoicesFor(GameOptions.VALORANT);
        assertEquals("Iron 1", val.get(1));
        assertTrue(val.contains("Immortal 3"));
        assertEquals("Radiant", val.get(val.size() - 1));
        assertEquals(1 + 8 * 3 + 1, val.size());

        assertTrue(GameOptions.rankChoicesFor(null).isEmpty());
    }

    @Test
    public void searchStillReadsTheMainRank() {
        assertEquals("Gold", GameOptions.match("Gold II", GameOptions.allRanks()));
        assertEquals("Immortal", GameOptions.match("Immortal 3", GameOptions.allRanks()));
        assertEquals("Radiant", GameOptions.match("Radiant", GameOptions.allRanks()));
    }

    @Test
    public void savedRankKeepsThisGameAndDropsTheOther() {
        assertEquals("Gold II", GameOptions.savedRankFor("Gold II", GameOptions.LEAGUE));
        assertEquals("Gold 2", GameOptions.savedRankFor("Gold 2", GameOptions.VALORANT));
        // Older values of this game stay so nothing is lost
        assertEquals("Gold", GameOptions.savedRankFor("Gold", GameOptions.LEAGUE));
        assertEquals("plat 2", GameOptions.savedRankFor("plat 2", GameOptions.LEAGUE));
        // Ranks of the other game are dropped after switching
        assertEquals("", GameOptions.savedRankFor("Radiant", GameOptions.LEAGUE));
        assertEquals("", GameOptions.savedRankFor("Gold 2", GameOptions.LEAGUE));
        assertEquals("", GameOptions.savedRankFor("Emerald", GameOptions.VALORANT));
        assertEquals("", GameOptions.savedRankFor(null, GameOptions.LEAGUE));
    }

    @Test
    public void savedRoleKeepsThisGameAndDropsTheOther() {
        assertEquals("Fill", GameOptions.savedRoleFor("Fill", GameOptions.LEAGUE));
        assertEquals("", GameOptions.savedRoleFor("Duelist", GameOptions.LEAGUE));
        assertEquals("flex", GameOptions.savedRoleFor("flex", GameOptions.VALORANT));
    }

    @Test
    public void rankChoiceForNormalisesSavedValues() {
        assertEquals("Gold II", GameOptions.rankChoiceFor("gold ii", GameOptions.LEAGUE));
        assertEquals("Gold 2", GameOptions.rankChoiceFor(" gold   2 ", GameOptions.VALORANT));
        assertEquals("Challenger", GameOptions.rankChoiceFor("CHALLENGER", GameOptions.LEAGUE));
        // No tier, or another game's rank: no choice, so no extra item in the list
        assertNull(GameOptions.rankChoiceFor("silver", GameOptions.LEAGUE));
        assertNull(GameOptions.rankChoiceFor("Silver", GameOptions.VALORANT));
        assertNull(GameOptions.rankChoiceFor("Radiant", GameOptions.LEAGUE));
        assertNull(GameOptions.rankChoiceFor(null, GameOptions.LEAGUE));
    }
}
