package com.example.gamingteamfinder.messages.team;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

public class TeamChatReadMarkerTest {

    private static TeamChat chat(long updated, long ownerUnread, long askerUnread) {
        return new TeamChat("t_asker", "t", "T", "owner", "asker", "P", "hi", "owner",
                new Date(updated), ownerUnread, askerUnread, 0);
    }

    @Test
    public void noWriteWithoutUnread() {
        TeamChatReadMarker marker = new TeamChatReadMarker();
        assertFalse(marker.shouldMark(chat(100, 0, 0), "asker"));
        assertFalse(marker.shouldMark(chat(100, 0, 0), "owner"));
    }

    @Test
    public void writesOncePerChatUpdate() {
        TeamChatReadMarker marker = new TeamChatReadMarker();
        assertTrue(marker.shouldMark(chat(100, 0, 2), "asker"));
        // Same snapshot again (or the write failed and the count came back)
        assertFalse(marker.shouldMark(chat(100, 0, 2), "asker"));
    }

    @Test
    public void newMessageAllowsAnotherWrite() {
        TeamChatReadMarker marker = new TeamChatReadMarker();
        assertTrue(marker.shouldMark(chat(100, 0, 1), "asker"));
        assertTrue(marker.shouldMark(chat(200, 0, 1), "asker"));
    }

    @Test
    public void ownSideOnly() {
        TeamChatReadMarker marker = new TeamChatReadMarker();
        assertFalse(marker.shouldMark(chat(100, 0, 3), "owner"));
        assertTrue(marker.shouldMark(chat(100, 3, 0), "owner"));
    }

    @Test
    public void missingChatOrUserNeverWrites() {
        TeamChatReadMarker marker = new TeamChatReadMarker();
        assertFalse(marker.shouldMark(null, "asker"));
        assertFalse(marker.shouldMark(chat(100, 0, 1), null));
    }
}
