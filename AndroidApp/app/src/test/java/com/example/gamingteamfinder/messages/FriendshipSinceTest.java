package com.example.gamingteamfinder.messages;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

public class FriendshipSinceTest {

    private static final Date SINCE = new Date(1_000_000L);

    @Test
    public void messageBeforeFriendshipIsHidden() {
        assertTrue(FriendshipSince.isBeforeFriendship(new Date(999_999L), SINCE));
    }

    @Test
    public void messageAfterFriendshipIsShown() {
        assertFalse(FriendshipSince.isBeforeFriendship(new Date(1_000_001L), SINCE));
    }

    @Test
    public void messageAtFriendshipStartIsShown() {
        assertFalse(FriendshipSince.isBeforeFriendship(new Date(1_000_000L), SINCE));
    }

    @Test
    public void messageWithoutTimeIsShown() {
        // A message that is still being sent has no server time yet
        assertFalse(FriendshipSince.isBeforeFriendship((Date) null, SINCE));
    }

    @Test
    public void everythingShownWhenFriendshipHasNoStartTime() {
        assertFalse(FriendshipSince.isBeforeFriendship(new Date(1L), (Date) null));
    }
}
