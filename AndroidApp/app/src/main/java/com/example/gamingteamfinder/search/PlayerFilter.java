package com.example.gamingteamfinder.search;

import com.example.gamingteamfinder.LeagueRegions;
import com.example.gamingteamfinder.profile.GameOptions;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * The choices made in the Search Players filter. An empty value means
 * "any". Matching is done on the players already loaded, so no extra
 * Firestore indexes are needed.
 */
public final class PlayerFilter {

    public final String game;
    public final String server;
    public final String rank;
    public final String role;

    public static final PlayerFilter NONE = new PlayerFilter("", "", "", "");

    public PlayerFilter(String game, String server, String rank, String role) {
        this.game = clean(game);
        this.server = clean(server);
        this.rank = clean(rank);
        this.role = clean(role);
    }

    /** Number of filters in use, shown on the Filter button. */
    public int activeCount() {
        int count = 0;
        if (!game.isEmpty()) count++;
        if (!server.isEmpty()) count++;
        if (!rank.isEmpty()) count++;
        if (!role.isEmpty()) count++;
        return count;
    }

    public boolean isActive() {
        return activeCount() > 0;
    }

    /** True when the player's profile fits every chosen filter. */
    public boolean matches(DocumentSnapshot player) {
        return matches(
                player.getString("game"),
                player.getString("server"),
                player.getString("region"),
                player.getString("rank"),
                player.getString("role")
        );
    }

    /**
     * Same check on plain profile values, so it can be unit tested
     * without Firestore. Any value may be null.
     */
    public boolean matches(String playerGame, String playerServer, String playerRegion,
                           String playerRank, String playerRole) {
        if (!game.isEmpty()) {
            String value = GameOptions.match(playerGame, GameOptions.GAMES);
            if (!game.equals(value)) return false;
        }
        if (!server.isEmpty() && !server.equals(serverOf(playerServer, playerRegion))) {
            return false;
        }
        if (!rank.isEmpty()) {
            String value = GameOptions.match(playerRank, GameOptions.allRanks());
            if (!rank.equals(value)) return false;
        }
        if (!role.isEmpty()) {
            String value = GameOptions.match(playerRole, GameOptions.allRoles());
            if (!role.equals(value)) return false;
        }
        return true;
    }

    /** Server codes such as NA, EUW, KR, in the order of the region list. */
    public static List<String> allServers() {
        List<String> servers = new ArrayList<>();
        for (int i = 1; i < LeagueRegions.LABELS.length; i++) {
            String server = LeagueRegions.getServer(i);
            if (!server.isEmpty() && !servers.contains(server)) {
                servers.add(server);
            }
        }
        return servers;
    }

    private static String serverOf(String server, String region) {
        if (server != null && !server.trim().isEmpty()) {
            return server.trim();
        }
        // Older profiles only saved the region label, e.g. "NA (ET)"
        if (region == null || region.trim().isEmpty()) return "";
        return region.trim().split(" ")[0];
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
