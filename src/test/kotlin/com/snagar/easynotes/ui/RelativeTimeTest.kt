package com.snagar.easynotes.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class RelativeTimeTest {

    private val zone = ZoneId.of("UTC")
    private val now = millis(2026, 12, 22, 10, 53)

    private fun millis(y: Int, mo: Int, d: Int, h: Int, mi: Int) =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    private fun format(timestamp: Long, at: Long = now) = RelativeTime.format(timestamp, at, zone, Locale.US)

    private fun formatDate(timestamp: Long) = RelativeTime.formatDate(timestamp, now, zone, Locale.US)

    @Test
    fun `today and yesterday include the time`() {
        assertEquals("Today, 10:52 AM", format(now - 60_000))
        assertEquals("Today, 8:05 AM", format(millis(2026, 12, 22, 8, 5)))
        assertEquals("Yesterday, 4:10 PM", format(millis(2026, 12, 21, 16, 10)))
    }

    @Test
    fun `this year and older years include the time`() {
        assertEquals("Mar 4, 9:00 AM", format(millis(2026, 3, 4, 9, 0)))
        assertEquals("Dec 31, 2025, 9:00 AM", format(millis(2025, 12, 31, 9, 0)))
    }

    @Test
    fun `day boundary uses calendar days, not elapsed time`() {
        assertEquals("Yesterday, 11:50 PM", format(millis(2026, 12, 21, 23, 50), at = millis(2026, 12, 22, 0, 10)))
    }

    @Test
    fun `date only drops the time`() {
        assertEquals("Today", formatDate(millis(2026, 12, 22, 8, 5)))
        assertEquals("Yesterday", formatDate(millis(2026, 12, 21, 16, 10)))
        assertEquals("Mar 4", formatDate(millis(2026, 3, 4, 9, 0)))
        assertEquals("Dec 31, 2025", formatDate(millis(2025, 12, 31, 9, 0)))
    }
}

 