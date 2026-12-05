package com.example.gamingteamfinder.messages.team;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class TeamUnreadCountsTest {

    private static TeamChat chat(String teamId, String owner, String asker, long ownerUnread, long askerUnread) {
        return new TeamChat(teamId + "_" + asker, teamId, "T", owner, asker, "P",
                "", null, null, ownerUnread, askerUnread, 0);
    }

    @Test
    public void ownerUnreadIsGroupedByTeam() {
        List<TeamChat> chats = Arrays.asList(
                chat("t1", "me", "a", 2, 0),
                chat("t1", "me", "b", 3, 0),
                chat("t2", "me", "a", 1, 0),
                chat("t3", "me", "c", 0, 4)
        );
        Map<String, Long> byTeam = TeamUnreadCounts.ownerUnreadByTeam(chats, "me");
        assertEquals(Long.valueOf(5), byTeam.get("t1"));
        assertEquals(Long.valueOf(1), byTeam.get("t2"));
        assertFalse(byTeam.containsKey("t3"));
    }

    @Test
    public void chatsOwnedBySomeoneElseAreIgnored() {
        List<TeamChat> chats = Arrays.asList(chat("t1", "other", "me", 7, 0));
        assertFalse(TeamUnreadCounts.ownerUnreadByTeam(chats, "me").containsKey("t1"));
    }

    @Test
    public void askerTotalAddsRepliesOnly() {
        List<TeamChat> chats = Arrays.asList(
                chat("t1", "o1", "me", 9, 2),
                chat("t2", "o2", "me", 0, 1),
                chat("t3", "me", "x", 4, 6)
        );
        assertEquals(3L, TeamUnreadCounts.askerUnreadTotal(chats, "me"));
    }

    @Test
    public void badgeText() {
        assertEquals("", TeamUnreadCounts.badgeText(0));
        assertEquals("7", TeamUnreadCounts.badgeText(7));
        assertEquals("99+", TeamUnreadCounts.badgeText(120));
    }
}
