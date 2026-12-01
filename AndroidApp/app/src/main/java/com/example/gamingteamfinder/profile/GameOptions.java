package com.example.gamingteamfinder.profile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Fixed choices for the Game, Rank and Role fields of a profile.
 * Edit Profile saves only these values, so Search Players can filter
 * on them reliably. Rank names match the ones used by Create Team.
 */
public final class GameOptions {

    public static final String LEAGUE = "League of Legends";
    public static final String VALORANT = "Valorant";

    public static final List<String> GAMES =
            Collections.unmodifiableList(Arrays.asList(LEAGUE, VALORANT));

    private static final List<String> LEAGUE_RANKS = Arrays.asList(
            "Unranked", "Iron", "Bronze", "Silver", "Gold", "Platinum",
            "Emerald", "Diamond", "Master", "Grandmaster", "Challenger"
    );

    private static final List<String> VALORANT_RANKS = Arrays.asList(
            "Unranked", "Iron", "Bronze", "Silver", "Gold", "Platinum",
            "Diamond", "Ascendant", "Immortal", "Radiant"
    );

    private static final List<String> LEAGUE_ROLES = Arrays.asList(
            "Top", "Jungle", "Mid", "ADC", "Support", "Fill"
    );

    private static final List<String> VALORANT_ROLES = Arrays.asList(
            "Duelist", "Initiator", "Controller", "Sentinel", "Flex"
    );

    private GameOptions() {
    }

    /** Ranks for the game, or an empty list when no game is chosen. */
    public static List<String> ranksFor(String game) {
        if (LEAGUE.equals(game)) return LEAGUE_RANKS;
        if (VALORANT.equals(game)) return VALORANT_RANKS;
        return Collections.emptyList();
    }

    /** Roles for the game, or an empty list when no game is chosen. */
    public static List<String> rolesFor(String game) {
        if (LEAGUE.equals(game)) return LEAGUE_ROLES;
        if (VALORANT.equals(game)) return VALORANT_ROLES;
        return Collections.emptyList();
    }

    /** All ranks of both games, without duplicates, in a sensible order. */
    public static List<String> allRanks() {
        List<String> ranks = new ArrayList<>(LEAGUE_RANKS);
        for (String rank : VALORANT_RANKS) {
            if (!ranks.contains(rank)) ranks.add(rank);
        }
        return ranks;
    }

    /** All roles of both games. */
    public static List<String> allRoles() {
        List<String> roles = new ArrayList<>(LEAGUE_ROLES);
        roles.addAll(VALORANT_ROLES);
        return roles;
    }

    /**
     * Finds the option that matches a value typed in an older version of
     * the app, ignoring case, and also matching the start of the text
     * (for example "gold 2" matches "Gold", "lol" matches League).
     * Returns null when nothing matches.
     */
    public static String match(String value, List<String> options) {
        if (value == null) return null;
        String text = value.trim().toLowerCase();
        if (text.isEmpty()) return null;

        if (text.equals("lol") || text.equals("league")) {
            text = LEAGUE.toLowerCase();
        }

        for (String option : options) {
            if (option.toLowerCase().equals(text)) return option;
        }
        for (String option : options) {
            if (text.startsWith(option.toLowerCase() + " ")) return option;
        }
        return null;
    }
}
