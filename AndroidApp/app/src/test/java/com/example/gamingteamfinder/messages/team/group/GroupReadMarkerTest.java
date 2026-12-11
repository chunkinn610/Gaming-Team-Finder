package com.example.gamingteamfinder.messages.team.group;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.gamingteamfinder.messages.team.TeamChatMessage;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class GroupReadMarkerTest {

    private static TeamChatMessage msg(String id, String sender, Long time) {
        return new TeamChatMessage(id, sender, "hi", time == null ? null : new Date(time));
    }

    @Test
    public void waitsUntilSavedReadTimeIsLoaded() {
        GroupReadMarker marker = new GroupReadMarker();
        List<TeamChatMessage> messages = Collections.singletonList(msg("1", "a", 1000L));
        assertFalse(marker.shouldMark(messages, "me", false, null));
        assertTrue(marker.shouldMark(messages, "me", true, null));
    }

    @Test
    public void noWriteWhenEverythingWasAlreadyRead() {
        GroupReadMarker marker = new GroupReadMarker();
        List<TeamChatMessage> messages = Arrays.asList(msg("1", "a", 1000L), msg("2", "b", 2000L));
        assertFalse(marker.shouldMark(messages, "me", true, new Date(2000)));
    }

    @Test
    public void myOwnMessagesNeverCauseAWrite() {
        GroupReadMarker marker = new GroupReadMarker();
        List<TeamChatMessage> messages = Arrays.asList(msg("1", "a", 1000L), msg("2", "me", 5000L));
        assertFalse(marker.shouldMark(messages, "me", true, new Date(1500)));
    }

    @Test
    public void pendingMessagesWithoutServerTimeAreIgnored() {
        GroupReadMarker marker = new GroupReadMarker();
        List<TeamChatMessage> messages = Collections.singletonList(msg("1", "a", null));
        assertFalse(marker.shouldMark(messages, "me", true, null));
    }

    @Test
    public void writesOncePerNewMessageFromOthers() {
        GroupReadMarker marker = new GroupReadMarker();
        List<TeamChatMessage> messages = new ArrayList<>();
        messages.add(msg("1", "a", 1000L));
        assertTrue(marker.shouldMark(messages, "me", true, new Date(500)));

        // Same list again (for example a name or local echo update): no new write
        assertFalse(marker.shouldMark(messages, "me", true, new Date(500)));

        // I send a message: still no write
        messages.add(msg("2", "me", 2000L));
        assertFalse(marker.shouldMark(messages, "me", true, new Date(500)));

        // Someone else sends: one write
        messages.add(msg("3", "b", 3000L));
        assertTrue(marker.shouldMark(messages, "me", true, new Date(500)));
        assertFalse(marker.shouldMark(messages, "me", true, new Date(500)));
    }
}
