package com.example.gamingteamfinder.messages.team.group;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.gamingteamfinder.messages.team.TeamChatMessage;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class GroupUnreadTest {

    private static TeamChatMessage msg(String id, String sender, Long time) {
        return new TeamChatMessage(id, sender, "hi", time == null ? null : new Date(time));
    }

    private final List<TeamChatMessage> messages = Arrays.asList(
            msg("1", "a", 1000L),
            msg("2", "me", 2000L),
            msg("3", "b", 3000L),
            msg("4", "a", 4000L)
    );

    @Test
    public void countsOnlyOthersAfterLastRead() {
        assertEquals(2, GroupUnread.count(messages, "me", new Date(2500)));
    }

    @Test
    public void neverOpenedCountsAllFromOthers() {
        assertEquals(3, GroupUnread.count(messages, "me", null));
    }

    @Test
    public void readAfterLastMessageIsZero() {
        assertEquals(0, GroupUnread.count(messages, "me", new Date(5000)));
    }

    @Test
    public void messageAtExactReadTimeIsRead() {
        assertEquals(1, GroupUnread.count(messages, "me", new Date(3000)));
    }

    @Test
    public void pendingMessagesAreNotCounted() {
        List<TeamChatMessage> list = Arrays.asList(msg("1", "a", null), msg("2", "a", 1000L));
        assertEquals(1, GroupUnread.count(list, "me", null));
    }

    @Test
    public void latestIsNewestByTime() {
        List<TeamChatMessage> list = Arrays.asList(msg("1", "a", 3000L), msg("2", "b", 1000L));
        assertEquals("1", GroupUnread.latest(list).id);
    }

    @Test
    public void latestPrefersPendingMessage() {
        assertEquals("5", GroupUnread.latest(Arrays.asList(
                msg("4", "a", 4000L), msg("5", "me", null))).id);
    }

    @Test
    public void latestOfEmptyIsNull() {
        assertNull(GroupUnread.latest(Collections.emptyList()));
    }
}
