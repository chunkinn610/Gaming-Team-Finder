package com.example.gamingteamfinder.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.firebase.firestore.DocumentSnapshot;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;

public class PlayerFilterTest {

    private static DocumentSnapshot player(
            String game, String server, String region, String rank, String role) {
        DocumentSnapshot doc = mock(DocumentSnapshot.class);
        when(doc.getString("game")).thenReturn(game);
        when(doc.getString("server")).thenReturn(server);
        when(doc.getString("region")).thenReturn(region);
        when(doc.getString("rank")).thenReturn(rank);
        when(doc.getString("role")).thenReturn(role);
        return doc;
    }

    @Test
    public void emptyFilterMatchesEveryone() {
        assertFalse(PlayerFilter.NONE.isActive());
        assertEquals(0, PlayerFilter.NONE.activeCount());
        assertTrue(PlayerFilter.NONE.matches(player(null, null, null, null, null)));
    }

    @Test
    public void countsOnlyChosenFilters() {
        PlayerFilter filter = new PlayerFilter("Valorant", null, " ", "Duelist");
        assertEquals(2, filter.activeCount());
        assertTrue(filter.isActive());
    }

    @Test
    public void matchesEveryChosenField() {
        PlayerFilter filter = new PlayerFilter("League of Legends", "NA", "Gold", "Jungle");
        assertTrue(filter.matches(player("League of Legends", "NA", null, "Gold", "Jungle")));
        assertFalse(filter.matches(player("League of Legends", "EUW", null, "Gold", "Jungle")));
        assertFalse(filter.matches(player("League of Legends", "NA", null, "Silver", "Jungle")));
        assertFalse(filter.matches(player("Valorant", "NA", null, "Gold", "Jungle")));
    }

    @Test
    public void readsOldProfiles() {
        // Older profiles saved free text and only the region label
        PlayerFilter filter = new PlayerFilter("League of Legends", "NA", "Gold", "");
        assertTrue(filter.matches(player("lol", null, "NA (ET)", "gold 2", null)));
        assertFalse(filter.matches(player("lol", null, null, "gold 2", null)));
    }

    @Test
    public void serverListHasNoDuplicates() {
        List<String> servers = PlayerFilter.allServers();
        assertEquals("NA", servers.get(0));
        assertEquals(new HashSet<>(servers).size(), servers.size());
        assertTrue(servers.contains("VN"));
        assertFalse(servers.contains(""));
    }
}
