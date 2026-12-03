package com.example.gamingteamfinder.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZonedDateTime;

public class TeamTimeConverterTest {

    @Test
    public void convertsBetweenTimeZones() {
        ZonedDateTime result = TeamTimeConverter.convert(
                "9:00 PM", LocalDate.of(2026, 12, 7), "Asia/Tokyo", "Asia/Ho_Chi_Minh");

        assertEquals(LocalDate.of(2026, 12, 7), result.toLocalDate());
        assertEquals(19, result.getHour());
        assertEquals("Asia/Ho_Chi_Minh", result.getZone().getId());
    }

    @Test
    public void conversionCanMoveTheDate() {
        ZonedDateTime result = TeamTimeConverter.convert(
                "1:00 AM", LocalDate.of(2026, 12, 7), "Asia/Tokyo", "Asia/Ho_Chi_Minh");

        assertEquals(LocalDate.of(2026, 12, 6), result.toLocalDate());
        assertEquals(23, result.getHour());
    }

    @Test
    public void formatShowsDayDateAndTime() {
        ZonedDateTime result = TeamTimeConverter.convert(
                "9:00 PM", LocalDate.of(2026, 12, 7), "Asia/Tokyo", "Asia/Ho_Chi_Minh");

        String text = TeamTimeConverter.format(result);
        assertTrue(text, text.startsWith("Mon, Dec 7 · 7:00 PM "));
    }
}
