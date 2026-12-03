package com.example.gamingteamfinder.home;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Filters the Home search items by what the player typed.
 * Matching ignores case and accents. Within each group, names that start
 * with the query come first, then names with a word that starts with it,
 * then names that contain it, then keyword matches.
 */
public final class HomeSearch {

    private static final int NO_MATCH = Integer.MAX_VALUE;

    private HomeSearch() {
    }

    /** All app features as search items. */
    public static List<HomeSearchItem> featureItems() {
        List<HomeSearchItem> items = new ArrayList<>();
        for (HomeFeature feature : HomeFeature.values()) {
            items.add(HomeSearchItem.feature(feature));
        }
        return items;
    }

    /**
     * Returns the matching items grouped as friends, teams, features,
     * at most maxPerType of each. An empty query returns an empty list.
     */
    public static List<HomeSearchItem> filter(String query, List<HomeSearchItem> items, int maxPerType) {
        String q = normalize(query);
        List<HomeSearchItem> result = new ArrayList<>();
        if (q.isEmpty() || items == null) {
            return result;
        }

        Map<HomeSearchItem.Type, List<Scored>> groups = new EnumMap<>(HomeSearchItem.Type.class);
        for (int i = 0; i < items.size(); i++) {
            HomeSearchItem item = items.get(i);
            int score = score(q, item);
            if (score == NO_MATCH) {
                continue;
            }
            List<Scored> group = groups.get(item.type());
            if (group == null) {
                group = new ArrayList<>();
                groups.put(item.type(), group);
            }
            group.add(new Scored(item, score, i));
        }

        for (HomeSearchItem.Type type : HomeSearchItem.Type.values()) {
            List<Scored> group = groups.get(type);
            if (group == null) {
                continue;
            }
            Collections.sort(group, (a, b) -> a.score != b.score
                    ? Integer.compare(a.score, b.score)
                    : Integer.compare(a.index, b.index));
            for (int i = 0; i < group.size() && i < maxPerType; i++) {
                result.add(group.get(i).item);
            }
        }
        return result;
    }

    /** Lower case, no accents, single spaces. "  Kiên " becomes "kien". */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return noAccents.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private static int score(String q, HomeSearchItem item) {
        String title = normalize(item.title());
        if (title.startsWith(q)) {
            return 0;
        }
        if (title.contains(" " + q)) {
            return 1;
        }
        if (title.contains(q)) {
            return 2;
        }
        String keywords = normalize(item.keywords());
        if (!keywords.isEmpty() && (keywords.startsWith(q) || keywords.contains(" " + q))) {
            return 3;
        }
        return NO_MATCH;
    }

    private static final class Scored {
        final HomeSearchItem item;
        final int score;
        final int index;

        Scored(HomeSearchItem item, int score, int index) {
            this.item = item;
            this.score = score;
            this.index = index;
        }
    }
}
