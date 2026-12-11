package com.example.gamingteamfinder.messages;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;

public class ChatDayIdTest {

    private Locale savedLocale;

    @Before
    public void saveLocale() {
        savedLocale = Locale.getDefault();
    }

    @After
    public void restoreLocale() {
        Locale.setDefault(savedLocale);
    }

    private static Date december3rd2026() {
        return new GregorianCalendar(2026, Calendar.DECEMBER, 3, 15, 30).getTime();
    }

    @Test
    public void formatsYearMonthDay() {
        assertEquals("2026-12-03", ChatDayId.forDate(december3rd2026()));
    }

    @Test
    public void ignoresAThaiPhoneLocale() {
        // Thai locale with the Buddhist calendar would give year 2569
        Locale.setDefault(Locale.forLanguageTag("th-TH-u-ca-buddhist"));
        assertEquals("2026-12-03", ChatDayId.forDate(december3rd2026()));
    }

    @Test
    public void ignoresAnArabicPhoneLocale() {
        // Arabic locales may use Arabic-Indic digits
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"));
        assertEquals("2026-12-03", ChatDayId.forDate(december3rd2026()));
    }

    @Test
    public void todayHasTheExpectedShape() {
        assertTrue(ChatDayId.today().matches("\\d{4}-\\d{2}-\\d{2}"));
    }
}
