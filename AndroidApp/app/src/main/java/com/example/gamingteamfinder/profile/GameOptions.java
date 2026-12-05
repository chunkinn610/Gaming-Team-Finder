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

    // Tiers inside a rank, written the way each game shows them.
    private static final List<String> LEAGUE_TIERS = Arrays.asList("IV", "III", "II", "I");
    private static final List<String> VALORANT_TIERS = Arrays.asList("1", "2", "3");

    // Top ranks have no tiers.
    private static final List<String> NO_TIER_RANKS =
            Arrays.asList("Unranked", "Master", "Grandmaster", "Challenger", "Radiant");

    private GameOptions() {
    }

    /**
     * Rank choices for Edit Profile: the rank and its tier in one value,
     * lowest first, for example "Gold II" (League) or "Gold 2" (Valorant).
     * Search Players still filters on the main rank, because
     * {@link #match} reads "Gold II" as "Gold".
     */
    public static List<String> rankChoicesFor(String game) {
        List<String> tiers;
        if (LEAGUE.equals(game)) tiers = LEAGUE_TIERS;
        else if (VALORANT.equals(game)) tiers = VALORANT_TIERS;
        else return Collections.emptyList();

        List<String> choices = new ArrayList<>();
        for (String rank : ranksFor(game)) {
            if (NO_TIER_RANKS.contains(rank)) {
                choices.add(rank);
                continue;
            }
            for (String tier : tiers) {
                choices.add(rank + " " + tier);
            }
        }
        return Collections.unmodifiableList(choices);
    }

    /**
     * The rank choice for a saved value, ignoring case and extra spaces,
     * for example "gold ii" is "Gold II" and "gold   2" is "Gold 2" in
     * Valorant. Returns null when the value has no tier ("Silver") or
     * does not fit this game, so the list shows no odd extra item.
     */
    public static String rankChoiceFor(String value, String game) {
        if (value == null) return null;
        String v = value.trim().replaceAll("\\s+", " ");
        for (String choice : rankChoicesFor(game)) {
            if (choice.equalsIgnoreCase(v)) return choice;
        }
        return null;
    }

    /**
     * Which rank to keep selected after the player switches game
     * (the saved profile itself is always shown as it is):
     * a choice of this game, or an older value of this game typed by hand
     * (for example "Gold" or "gold 2"), is kept so it is not lost.
     * A rank of the other game, such as "Radiant" or "Gold 2" after
     * switching to League, is dropped (returns "").
     */
    public static String savedRankFor(String value, String game) {
        return savedValueFor(value, rankChoicesFor(game), ranksFor(game),
                allRankChoices(), allRanks());
    }

    /** Same as {@link #savedRankFor} for the Preferred Role. */
    public static String savedRoleFor(String value, String game) {
        return savedValueFor(value, rolesFor(game), rolesFor(game), allRoles(), allRoles());
    }

    private static List<String> allRankChoices() {
        List<String> all = new ArrayList<>(rankChoicesFor(LEAGUE));
        all.addAll(rankChoicesFor(VALORANT));
        return all;
    }

    private static String savedValueFor(
            String value,
            List<String> gameChoices,
            List<String> gameMain,
            List<String> allChoices,
            List<String> allMain
    ) {
        if (value == null || value.trim().isEmpty()) return "";
        String v = value.trim();
        if (exact(v, gameChoices)) return v;
        if (exact(v, allChoices)) return "";          // a choice of the other game
        if (match(v, gameMain) != null) return v;     // older value of this game
        if (match(v, allMain) != null) return "";     // older value of the other game
        return v;                                     // free text we don't know: keep it
    }

    private static boolean exact(String value, List<String> options) {
        for (String option : options) {
            if (option.equalsIgnoreCase(value)) return true;
        }
        return false;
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
     * The game name to show for a saved value: "lol" or "league" is
     * "League of Legends", "valorant" is "Valorant". Anything else is shown
     * as it was saved (trimmed).
     */
    public static String displayGame(String value) {
        if (value == null) return null;
        String known = match(value, GAMES);
        return known != null ? known : value.trim();
    }

    /**
     * The rank to show for a saved value, with the usual capitals and the
     * tier kept: "silver" is "Silver", "gold ii" is "Gold II", "gold   2"
     * in Valorant is "Gold 2". An unknown value is shown as it was saved.
     */
    public static String displayRank(String value, String game) {
        if (value == null) return null;
        String v = value.trim().replaceAll("\\s+", " ");
        if (v.isEmpty()) return v;
        String choice = rankChoiceFor(v, displayGame(game));
        if (choice != null) return choice;
        for (String c : allRankChoices()) {
            if (c.equalsIgnoreCase(v)) return c;
        }
        for (String r : allRanks()) {
            if (r.equalsIgnoreCase(v)) return r;
        }
        return v;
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
