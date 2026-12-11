package com.example.gamingteamfinder.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Uses time zones without daylight saving time so the results do not
 * change with the date the tests run on.
 * Tokyo is UTC+9, Ho Chi Minh City and Bangkok are UTC+7.
 */
public class TeamScheduleFormatterTest {

    private static final String TOKYO = "Asia/Tokyo";
    private static final String VIETNAM = "Asia/Ho_Chi_Minh";
    private static final String BANGKOK = "Asia/Bangkok";

    private static final List<String> MON_WED = Arrays.asList("Monday", "Wednesday");

    @Test
    public void missingPartsShowScheduleNotSet() {
        assertEquals("Schedule not set",
                TeamScheduleFormatter.formatForViewer(null, "11:00 PM", MON_WED, TOKYO, VIETNAM));
        assertEquals("Schedule not set",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "", MON_WED, TOKYO, VIETNAM));
        assertEquals("Schedule not set",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM", null, TOKYO, VIETNAM));
        assertEquals("Schedule not set",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM",
                        Collections.singletonList("Someday"), TOKYO, VIETNAM));
        assertEquals("Schedule not set",
                TeamScheduleFormatter.formatForViewer("25:00", "11:00 PM", MON_WED, TOKYO, VIETNAM));
    }

    @Test
    public void sameOffsetShowsTimesAsEntered() {
        assertEquals("Mon, Wed · 9:00 PM – 11:00 PM",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM", MON_WED, BANGKOK, VIETNAM));
    }

    @Test
    public void oldTeamsWithoutTimeZoneShowTimesAsEntered() {
        assertEquals("Mon, Wed · 9:00 PM – 11:00 PM",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM", MON_WED, null, VIETNAM));
        assertEquals("Mon, Wed · 9:00 PM – 11:00 PM",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM", MON_WED, "Not/AZone", VIETNAM));
    }

    @Test
    public void convertsToTheViewersTime() {
        assertEquals("Mon, Wed · 7:00 PM – 9:00 PM (your time)",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM", MON_WED, TOKYO, VIETNAM));
    }

    @Test
    public void conversionCanMoveTheDay() {
        // 1 AM Monday in Tokyo is 11 PM Sunday in Vietnam
        assertEquals("Sun · 11:00 PM – 1:00 AM (your time)",
                TeamScheduleFormatter.formatForViewer("1:00 AM", "3:00 AM",
                        Collections.singletonList("Monday"), TOKYO, VIETNAM));
    }

    @Test
    public void acceptsLowercaseTimesAndDays() {
        assertEquals("Mon, Wed · 9:00 PM – 11:00 PM",
                TeamScheduleFormatter.formatForViewer(" 9:00 pm", "11:00 pm",
                        Arrays.asList("monday", " WEDNESDAY "), BANGKOK, VIETNAM));
    }

    @Test
    public void daysAreSortedAndNotRepeated() {
        assertEquals("Mon, Fri · 9:00 PM – 11:00 PM",
                TeamScheduleFormatter.formatForViewer("9:00 PM", "11:00 PM",
                        Arrays.asList("Friday", "Monday", "Friday"), BANGKOK, VIETNAM));
    }

    @Test
    public void teamTimeIsHiddenWhenItMatchesTheViewer() {
        assertNull(TeamScheduleFormatter.formatTeamTime("9:00 PM", "11:00 PM", MON_WED, BANGKOK, VIETNAM));
        assertNull(TeamScheduleFormatter.formatTeamTime("9:00 PM", "11:00 PM", MON_WED, null, VIETNAM));
    }

    @Test
    public void teamTimeShowsTheOwnersTime() {
        String text = TeamScheduleFormatter.formatTeamTime("9:00 PM", "11:00 PM", MON_WED, TOKYO, VIETNAM);
        assertNotNull(text);
        assertTrue(text, text.startsWith("Mon, Wed · 9:00 PM – 11:00 PM "));
    }
}
