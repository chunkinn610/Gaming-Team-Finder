package com.example.gamingteamfinder;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.ZoneId;

public class LeagueRegionsTest {

    @Test
    public void everyLabelHasATimeZone() {
        assertEquals(LeagueRegions.LABELS.length, LeagueRegions.TIME_ZONES.length);
    }

    @Test
    public void everyTimeZoneIsValid() {
        for (int i = 1; i < LeagueRegions.TIME_ZONES.length; i++) {
            // Throws if the id is misspelled
            ZoneId.of(LeagueRegions.getTimeZone(i));
        }
    }

    @Test
    public void findPositionFindsSavedLabels() {
        assertEquals(1, LeagueRegions.findPosition("NA (ET)"));
        assertEquals(26, LeagueRegions.findPosition("VN (ICT)"));
        assertEquals("Asia/Ho_Chi_Minh", LeagueRegions.getTimeZone(26));
    }

    @Test
    public void findPositionFallsBackToTheHint() {
        assertEquals(0, LeagueRegions.findPosition(null));
        assertEquals(0, LeagueRegions.findPosition("Mars (MST)"));
    }

    @Test
    public void serverIsTheFirstWordOfTheLabel() {
        assertEquals("NA", LeagueRegions.getServer(1));
        assertEquals("EUW", LeagueRegions.getServer(7));
        assertEquals("", LeagueRegions.getServer(0));
        assertEquals("", LeagueRegions.getServer(-1));
        assertEquals("", LeagueRegions.getServer(LeagueRegions.LABELS.length));
    }

    @Test
    public void timeZoneOutOfRangeIsEmpty() {
        assertEquals("", LeagueRegions.getTimeZone(-1));
        assertEquals("", LeagueRegions.getTimeZone(LeagueRegions.TIME_ZONES.length));
    }
}
