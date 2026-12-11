package com.example.gamingteamfinder.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class HomeSearchTest {

    private static List<HomeSearchItem> sample() {
        List<HomeSearchItem> items = new ArrayList<>();
        items.add(HomeSearchItem.friend("u1", "Kiên Phạm", "Valorant · Gold 2"));
        items.add(HomeSearchItem.friend("u2", "Alex Mendez", ""));
        items.add(HomeSearchItem.team("t1", "Midnight Five"));
        items.addAll(HomeSearch.featureItems());
        return items;
    }

    private static List<String> titles(List<HomeSearchItem> items) {
        List<String> titles = new ArrayList<>();
        for (HomeSearchItem item : items) {
            titles.add(item.title());
        }
        return titles;
    }

    @Test
    public void emptyQuery_returnsNothing() {
        assertTrue(HomeSearch.filter("", sample(), 5).isEmpty());
        assertTrue(HomeSearch.filter("   ", sample(), 5).isEmpty());
        assertTrue(HomeSearch.filter(null, sample(), 5).isEmpty());
    }

    @Test
    public void ignoresCaseAndAccents() {
        assertEquals(Arrays.asList("Kiên Phạm"), titles(HomeSearch.filter("KIEN", sample(), 5)));
        assertEquals(Arrays.asList("Kiên Phạm"), titles(HomeSearch.filter("pham", sample(), 5)));
    }

    @Test
    public void groupsFriendsThenTeamsThenFeatures() {
        List<HomeSearchItem> found = HomeSearch.filter("m", sample(), 5);
        HomeSearchItem.Type last = HomeSearchItem.Type.FRIEND;
        for (HomeSearchItem item : found) {
            assertTrue(item.type().ordinal() >= last.ordinal());
            last = item.type();
        }
    }

    @Test
    public void startOfNameRanksFirst() {
        List<HomeSearchItem> found = HomeSearch.filter("me", sample(), 5);
        // Friends: none start with "me", but "Alex Mendez" has a word that does
        assertEquals("Alex Mendez", found.get(0).title());
        // Features: "Messages" starts with "me"; it comes before "My Profile" (keyword "me")
        List<String> features = new ArrayList<>();
        for (HomeSearchItem item : found) {
            if (item.type() == HomeSearchItem.Type.FEATURE) {
                features.add(item.title());
            }
        }
        assertEquals("Messages", features.get(0));
        assertTrue(features.contains("My Profile"));
    }

    @Test
    public void keywordsFindFeatures() {
        List<HomeSearchItem> found = HomeSearch.filter("dark", sample(), 5);
        assertEquals(Arrays.asList("Settings"), titles(found));
        assertEquals(HomeFeature.SETTINGS, found.get(0).feature());
    }

    @Test
    public void limitsEachGroup() {
        List<HomeSearchItem> found = HomeSearch.filter("e", sample(), 2);
        int features = 0;
        for (HomeSearchItem item : found) {
            if (item.type() == HomeSearchItem.Type.FEATURE) {
                features++;
            }
        }
        assertEquals(2, features);
    }

    @Test
    public void noMatch_returnsEmpty() {
        assertTrue(HomeSearch.filter("zzzz", sample(), 5).isEmpty());
    }

    @Test
    public void normalize_trimsAndLowers() {
        assertEquals("kien pham", HomeSearch.normalize("  Kiên   PHẠM "));
        assertEquals("do", HomeSearch.normalize("Đỗ"));
    }
}
