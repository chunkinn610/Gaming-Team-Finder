package com.example.gamingteamfinder.messages;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Builds the id of a chat day document (conversations/{id}/days/{dayId}),
 * for example "2026-12-03". Messages are sorted by this text, so it must
 * always use Western digits and the Gregorian calendar. The phone's own
 * locale could otherwise give other digits (Arabic) or another year
 * (Thai Buddhist calendar, 2569 instead of 2026).
 */
public final class ChatDayId {

    private static final String PATTERN = "yyyy-MM-dd";

    private ChatDayId() {
    }

    /** Day id for the given time, in the phone's time zone. */
    public static String forDate(Date date) {
        return new SimpleDateFormat(PATTERN, Locale.US).format(date);
    }

    /** Day id for today, in the phone's time zone. */
    public static String today() {
        return forDate(new Date());
    }
}
