package com.example.gamingteamfinder.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class QuickActionRankerTest {

    @Test
    public void newPlayer_getsDefaultTiles() {
        assertEquals(
                Arrays.asList(HomeFeature.FIND_PLAYERS, HomeFeature.CREATE_TEAM,
                        HomeFeature.MESSAGES, HomeFeature.LFG),
                QuickActionRanker.top(new HashMap<>(), 4));
        assertEquals(4, QuickActionRanker.top(null, 4).size());
    }

    @Test
    public void mostOpenedComeFirst() {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("SETTINGS", 9);
        counts.put("FRIENDS", 5);
        counts.put("MESSAGES", 5);
        counts.put("LFG", 1);
        // FRIENDS and MESSAGES tie: MESSAGES is earlier in HomeFeature order
        assertEquals(
                Arrays.asList(HomeFeature.SETTINGS, HomeFeature.MESSAGES,
                        HomeFeature.FRIENDS, HomeFeature.LFG),
                QuickActionRanker.top(counts, 4));
    }

    @Test
    public void onlyQuickActionFeatures_andUnknownKeysIgnored() {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("EDIT_PROFILE", 50);
        counts.put("BLOCKED_PLAYERS", 50);
        counts.put("OLD_FEATURE", 99);
        assertFalse(QuickActionRanker.top(counts, 4).contains(HomeFeature.EDIT_PROFILE));
        assertEquals(HomeFeature.FIND_PLAYERS, QuickActionRanker.top(counts, 4).get(0));
    }
}
