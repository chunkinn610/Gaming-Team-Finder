package com.example.gamingteamfinder.messages;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/**
 * Puts chat messages in the order they were sent.
 *
 * Messages are stored in day documents named after the sender's own date,
 * so two friends in different time zones can write the same moment into
 * different days. Showing day by day could then put a newer reply above an
 * older message. Sorting every message by its send time avoids that.
 */
public final class ChatTimeline {

    /** Reads the send time of one message, or null while it is not known yet. */
    public interface TimeOf<T> {
        Date timeOf(T item);
    }

    private ChatTimeline() {
    }

    /**
     * Oldest first. Messages without a time yet (just sent, waiting for the
     * server) go last. Messages with the same time keep their order.
     */
    public static <T> List<T> sortByTime(List<T> items, TimeOf<T> time) {
        List<T> sorted = new ArrayList<>(items);
        Collections.sort(sorted, (a, b) -> {
            Date ta = time.timeOf(a);
            Date tb = time.timeOf(b);
            if (ta == null && tb == null) return 0;
            if (ta == null) return 1;
            if (tb == null) return -1;
            return ta.compareTo(tb);
        });
        return sorted;
    }

    /**
     * True when a date line should go before this message: it is the first
     * message with a time, or it falls on another day than the previous one
     * in the viewer's time zone.
     */
    public static boolean startsNewDay(Date previous, Date current, TimeZone zone) {
        if (current == null) {
            return false;
        }
        if (previous == null) {
            return true;
        }
        Calendar a = Calendar.getInstance(zone);
        a.setTime(previous);
        Calendar b = Calendar.getInstance(zone);
        b.setTime(current);
        return a.get(Calendar.YEAR) != b.get(Calendar.YEAR)
                || a.get(Calendar.DAY_OF_YEAR) != b.get(Calendar.DAY_OF_YEAR);
    }
}
