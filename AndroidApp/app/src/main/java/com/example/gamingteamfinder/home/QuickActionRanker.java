package com.example.gamingteamfinder.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Picks the Quick Actions tiles: the features the player opens most.
 * Ties keep the HomeFeature order, so a new player sees
 * Players / Teams, Create Team, Messages and Looking for Group.
 * Plain values only, so it can be unit tested.
 */
public final class QuickActionRanker {

    public static final int TILE_COUNT = 4;

    private QuickActionRanker() {
    }

    /**
     * @param counts how many times each feature was opened, keyed by HomeFeature name;
     *               unknown keys are ignored and missing ones count as 0
     */
    public static List<HomeFeature> top(Map<String, Integer> counts, int size) {
        List<HomeFeature> candidates = new ArrayList<>();
        for (HomeFeature feature : HomeFeature.values()) {
            if (feature.isQuickAction()) {
                candidates.add(feature);
            }
        }
        Collections.sort(candidates, (a, b) -> {
            int byCount = Integer.compare(count(counts, b), count(counts, a));
            return byCount != 0 ? byCount : Integer.compare(a.ordinal(), b.ordinal());
        });
        return new ArrayList<>(candidates.subList(0, Math.min(size, candidates.size())));
    }

    private static int count(Map<String, Integer> counts, HomeFeature feature) {
        if (counts == null) {
            return 0;
        }
        Integer value = counts.get(feature.name());
        return value == null ? 0 : value;
    }
}
