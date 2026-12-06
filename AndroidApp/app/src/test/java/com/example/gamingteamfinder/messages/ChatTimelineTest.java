package com.example.gamingteamfinder.messages;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

public class ChatTimelineTest {

    /** A message with a name and a send time in milliseconds (null = pending). */
    private static final class Msg {
        final String name;
        final Long millis;

        Msg(String name, Long millis) {
            this.name = name;
            this.millis = millis;
        }
    }

    private static Date timeOf(Msg m) {
        return m.millis == null ? null : new Date(m.millis);
    }

    private static String names(List<Msg> messages) {
        StringBuilder text = new StringBuilder();
        for (Msg m : messages) text.append(m.name);
        return text.toString();
    }

    // 2026-12-06 17:30 UTC = Dec 7 00:30 in Vietnam = Dec 6 12:30 in Orlando
    private static final long VIETNAM_AFTER_MIDNIGHT = 1_796_578_200_000L;

    @Test
    public void ordersMessagesFromDifferentDayDocumentsBySendTime() {
        // The Vietnam friend's message is stored under "2026-12-07",
        // the Orlando reply five minutes later under "2026-12-06".
        Msg fromVietnam = new Msg("A", VIETNAM_AFTER_MIDNIGHT);
        Msg replyFromOrlando = new Msg("B", VIETNAM_AFTER_MIDNIGHT + 5 * 60_000);

        // Loaded day by day the reply would come first
        List<Msg> loaded = Arrays.asList(replyFromOrlando, fromVietnam);

        assertEquals("AB", names(ChatTimeline.sortByTime(loaded, ChatTimelineTest::timeOf)));
    }

    @Test
    public void pendingMessagesGoLastAndEqualTimesKeepOrder() {
        List<Msg> loaded = Arrays.asList(
                new Msg("P", null), new Msg("X", 100L), new Msg("Y", 100L), new Msg("W", 50L));

        assertEquals("WXYP", names(ChatTimeline.sortByTime(loaded, ChatTimelineTest::timeOf)));
    }

    @Test
    public void dateLineWhenTheDayChangesInTheViewersZone() {
        TimeZone orlando = TimeZone.getTimeZone("America/New_York");
        TimeZone vietnam = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        Date before = new Date(VIETNAM_AFTER_MIDNIGHT - 60 * 60_000); // 23:30 in Vietnam
        Date after = new Date(VIETNAM_AFTER_MIDNIGHT);

        assertTrue(ChatTimeline.startsNewDay(before, after, vietnam));
        assertFalse(ChatTimeline.startsNewDay(before, after, orlando));
    }

    @Test
    public void firstMessageGetsADateLineButPendingOnesDoNot() {
        TimeZone zone = TimeZone.getTimeZone("UTC");
        assertTrue(ChatTimeline.startsNewDay(null, new Date(0), zone));
        assertFalse(ChatTimeline.startsNewDay(new Date(0), null, zone));
        assertFalse(ChatTimeline.startsNewDay(null, null, zone));
    }
}
