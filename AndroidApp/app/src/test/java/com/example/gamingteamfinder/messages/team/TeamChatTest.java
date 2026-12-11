package com.example.gamingteamfinder.messages.team;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class TeamChatTest {

    private static Map<String, Object> fields(long streak, String lastSender) {
        Map<String, Object> f = new HashMap<>();
        f.put("teamId", "team1");
        f.put("teamName", "Night Owls");
        f.put("ownerUid", "owner");
        f.put("askerUid", "asker");
        f.put("askerName", "Kai");
        f.put("lastMessage", "hi");
        f.put("lastSenderUid", lastSender);
        f.put("updatedAt", new Date(5L));
        f.put("ownerUnreadCount", 2L);
        f.put("askerUnreadCount", 1L);
        f.put("askerStreak", streak);
        return f;
    }

    @Test
    public void chatIdIsTeamThenAsker() {
        assertEquals("team1_asker", TeamChat.chatId("team1", "asker"));
    }

    @Test
    public void readsAllFields() {
        TeamChat chat = TeamChat.fromFields("team1_asker", fields(1, "asker"));
        assertNotNull(chat);
        assertEquals("Night Owls", chat.teamName);
        assertEquals("Kai", chat.askerName);
        assertEquals(2L, chat.ownerUnreadCount);
        assertEquals(new Date(5L), chat.updatedAt);
    }

    @Test
    public void missingRequiredFieldGivesNull() {
        Map<String, Object> f = fields(0, null);
        f.remove("ownerUid");
        assertNull(TeamChat.fromFields("x", f));
        assertNull(TeamChat.fromFields("x", null));
    }

    @Test
    public void missingNamesUseDefaults() {
        Map<String, Object> f = fields(0, null);
        f.remove("teamName");
        f.remove("askerName");
        TeamChat chat = TeamChat.fromFields("x", f);
        assertEquals("Team", chat.teamName);
        assertEquals("Player", chat.askerName);
    }

    @Test
    public void unreadDependsOnSide() {
        TeamChat chat = TeamChat.fromFields("x", fields(0, null));
        assertEquals(2L, chat.unreadFor("owner"));
        assertEquals(1L, chat.unreadFor("asker"));
        assertEquals(0L, chat.unreadFor("stranger"));
    }

    @Test
    public void askerStopsAfterThreeMessagesInARow() {
        assertTrue(TeamChat.fromFields("x", fields(2, "asker")).canSend("asker"));
        assertFalse(TeamChat.fromFields("x", fields(3, "asker")).canSend("asker"));
    }

    @Test
    public void ownerCanAlwaysReply() {
        assertTrue(TeamChat.fromFields("x", fields(3, "asker")).canSend("owner"));
    }

    @Test
    public void strangerCannotSend() {
        assertFalse(TeamChat.fromFields("x", fields(0, null)).canSend("stranger"));
    }

    @Test
    public void waitingForOwnerWhenAskerSentLast() {
        assertTrue(TeamChat.fromFields("x", fields(1, "asker")).isWaitingForOwner());
        assertFalse(TeamChat.fromFields("x", fields(0, "owner")).isWaitingForOwner());
    }

    private static TeamChat withDeletes(long updated, Long askerDel, Long ownerDel) {
        return new TeamChat("team1_asker", "team1", "T", "owner", "asker", "P", "hi", "owner",
                new Date(updated), 0, 0, 0,
                askerDel == null ? null : new Date(askerDel),
                ownerDel == null ? null : new Date(ownerDel));
    }

    @Test
    public void deletedChatIsHiddenOnlyForThatPlayer() {
        TeamChat chat = withDeletes(100, 200L, null);
        assertTrue(chat.isDeletedFor("asker"));
        assertFalse(chat.isDeletedFor("owner"));
    }

    @Test
    public void newMessageAfterDeleteShowsChatAgain() {
        assertFalse(withDeletes(300, 200L, null).isDeletedFor("asker"));
    }

    @Test
    public void deletedAtReadFromFields() {
        Map<String, Object> f = fields(0, "owner");
        f.put("updatedAt", new Date(100));
        f.put("ownerDeletedAt", new Date(150));
        TeamChat chat = TeamChat.fromFields("team1_asker", f);
        assertEquals(new Date(150), chat.deletedAtFor("owner"));
        assertNull(chat.deletedAtFor("asker"));
        assertTrue(chat.isDeletedFor("owner"));
    }
}
