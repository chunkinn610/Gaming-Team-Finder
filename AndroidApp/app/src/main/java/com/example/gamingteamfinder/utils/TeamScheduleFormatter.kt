package com.example.gamingteamfinder.utils

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Turns a team's play schedule into short, readable text.
 *
 * The team owner enters times in the time zone of their own phone
 * (saved as "ownerTimeZone"). Viewers see the schedule converted to the
 * time zone of their own phone, so nobody has to pick a time zone by hand.
 */
object TeamScheduleFormatter {
    private val inputFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val dayMap = mapOf(
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "thursday" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY
    )

    /**
     * One line in the viewer's time, e.g. "Tue, Thu · 9:00 AM – 11:00 AM (your time)".
     * "(your time)" is only added when the viewer's time differs from the team's.
     * Pass null as viewerTimeZone to use the phone's time zone.
     */
    @JvmStatic
    @JvmOverloads
    fun formatForViewer(
        startTime: String?, endTime: String?, days: List<*>?,
        ownerTimeZone: String?, viewerTimeZone: String? = null
    ): String {
        val start = parseTime(startTime)
        val end = parseTime(endTime)
        val dayList = parseDays(days)
        if (start == null || end == null || dayList.isEmpty()) {
            return "Schedule not set"
        }
        val ownerZone = parseZone(ownerTimeZone)
        val viewerZone = parseZone(viewerTimeZone) ?: ZoneId.systemDefault()

        // Older teams have no owner time zone: show the times as entered.
        if (ownerZone == null || sameOffsetNow(ownerZone, viewerZone)) {
            return line(dayList, start, end)
        }

        val today = LocalDate.now(ownerZone)
        val converted = dayList.map { day ->
            val date = today.with(TemporalAdjusters.nextOrSame(day))
            ZonedDateTime.of(date, start, ownerZone).withZoneSameInstant(viewerZone)
        }
        val minutes = durationMinutes(start, end)
        val first = converted.first()
        val viewerStart = first.toLocalTime()
        val viewerEnd = first.plusMinutes(minutes).toLocalTime()
        val viewerDays = converted.map { it.dayOfWeek }
        return line(viewerDays, viewerStart, viewerEnd) + " (your time)"
    }

    /**
     * The schedule in the team owner's own time, e.g. "Mon, Wed · 9:00 PM – 11:00 PM EST".
     * Returns null when it is the same as what [formatForViewer] shows.
     */
    @JvmStatic
    @JvmOverloads
    fun formatTeamTime(
        startTime: String?, endTime: String?, days: List<*>?,
        ownerTimeZone: String?, viewerTimeZone: String? = null
    ): String? {
        val start = parseTime(startTime) ?: return null
        val end = parseTime(endTime) ?: return null
        val dayList = parseDays(days)
        val ownerZone = parseZone(ownerTimeZone) ?: return null
        val viewerZone = parseZone(viewerTimeZone) ?: ZoneId.systemDefault()
        if (dayList.isEmpty() || sameOffsetNow(ownerZone, viewerZone)) return null
        val zoneName = ownerZone.getDisplayName(TextStyle.SHORT, Locale.US)
        return line(dayList, start, end) + " " + zoneName
    }

    private fun line(days: List<DayOfWeek>, start: LocalTime, end: LocalTime): String {
        val dayText = days.distinct().sorted().joinToString(", ") {
            it.getDisplayName(TextStyle.SHORT, Locale.US)
        }
        return "$dayText · ${start.format(timeFormat)} – ${end.format(timeFormat)}"
    }

    private fun durationMinutes(start: LocalTime, end: LocalTime): Long {
        val startMin = start.toSecondOfDay() / 60L
        var endMin = end.toSecondOfDay() / 60L
        // An end time at or before the start time means the session ends the next day.
        if (endMin <= startMin) endMin += 24 * 60
        return endMin - startMin
    }

    private fun sameOffsetNow(a: ZoneId, b: ZoneId): Boolean {
        val now = java.time.Instant.now()
        return a.rules.getOffset(now) == b.rules.getOffset(now)
    }

    private fun parseTime(value: String?): LocalTime? = try {
        if (value.isNullOrBlank()) null
        else LocalTime.parse(value.trim().uppercase(Locale.US), inputFormat)
    } catch (_: Exception) {
        null
    }

    private fun parseDays(days: List<*>?): List<DayOfWeek> =
        days.orEmpty().filterIsInstance<String>()
            .mapNotNull { dayMap[it.trim().lowercase(Locale.US)] }

    private fun parseZone(value: String?): ZoneId? = try {
        if (value.isNullOrBlank()) null else ZoneId.of(value.trim())
    } catch (_: Exception) {
        null
    }
}
