package dev.rusteditor.app

import dev.rusteditor.app.core.util.TimeFormat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TimeFormatTest {
    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-11-29T10:00:00Z").toEpochMilli()

    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test
    fun formatsToday() {
        assertEquals("Today, 09:12", TimeFormat.lastOpened(at("2026-11-29T09:12:00Z"), now, zone))
    }

    @Test
    fun formatsYesterday() {
        assertEquals("Yesterday, 20:45", TimeFormat.lastOpened(at("2026-11-28T20:45:00Z"), now, zone))
    }

    @Test
    fun formatsDaysAgoAndOlderDates() {
        assertEquals("2 days ago", TimeFormat.lastOpened(at("2026-11-27T08:00:00Z"), now, zone))
        assertEquals("15 Sep 2026", TimeFormat.lastOpened(at("2026-09-15T08:00:00Z"), now, zone))
    }
}