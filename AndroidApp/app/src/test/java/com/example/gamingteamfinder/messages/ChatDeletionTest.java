package com.example.gamingteamfinder.messages;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

public class ChatDeletionTest {

    @Test
    public void fieldNames() {
        assertEquals("user1DeletedAt", ChatDeletion.field("user1"));
        assertEquals("askerDeletedAt", ChatDeletion.field("asker"));
    }

    @Test
    public void laterPicksNewest() {
        assertEquals(new Date(200), ChatDeletion.later(new Date(100), new Date(200)));
        assertEquals(new Date(200), ChatDeletion.later(new Date(200), new Date(100)));
    }

    @Test
    public void laterWithMissingTimes() {
        assertEquals(new Date(5), ChatDeletion.later(null, new Date(5)));
        assertEquals(new Date(5), ChatDeletion.later(new Date(5), null));
        assertNull(ChatDeletion.later((Date) null, null));
    }

    @Test
    public void messagesUpToDeleteTimeAreHidden() {
        assertTrue(ChatDeletion.isDeleted(new Date(100), new Date(200)));
        assertTrue(ChatDeletion.isDeleted(new Date(200), new Date(200)));
        assertFalse(ChatDeletion.isDeleted(new Date(300), new Date(200)));
    }

    @Test
    public void nothingHiddenWithoutDeleteOrTime() {
        assertFalse(ChatDeletion.isDeleted(new Date(100), null));
        assertFalse(ChatDeletion.isDeleted(null, new Date(200)));
    }
}
