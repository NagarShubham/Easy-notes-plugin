package com.snagar.easynotes.ui

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formats timestamps as a friendly date plus time: "Today, 10:53 AM",
 * "Yesterday, 4:10 PM", "Dec 20, 10:53 AM" (this year) and
 * "Dec 31, 2025, 9:00 AM" (older years).
 */
object RelativeTime {

    /** Friendly date and time, e.g. "Today, 10:53 AM". */
    fun format(
        timestamp: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): String {
        val then = Instant.ofEpochMilli(timestamp).atZone(zone)
        val time = then.format(DateTimeFormatter.ofPattern("h:mm a", locale))
        return "${dateLabel(then, now, zone, locale)}, $time"
    }

    /** Friendly date only, e.g. "Today" or "Dec 20"; used when space is tight. */
    fun formatDate(
        timestamp: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): String = dateLabel(Instant.ofEpochMilli(timestamp).atZone(zone), now, zone, locale)

    private fun dateLabel(then: ZonedDateTime, now: Long, zone: ZoneId, locale: Locale): String {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val date = then.toLocalDate()
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> then.format(DateTimeFormatter.ofPattern("MMM d", locale))
            else -> then.format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))
        }
    }
}
