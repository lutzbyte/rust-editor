package dev.rusteditor.app.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object TimeFormat {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val fullFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

    fun lastOpened(
        timestamp: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val then = Instant.ofEpochMilli(timestamp).atZone(zone)
        val current = Instant.ofEpochMilli(now).atZone(zone)
        val days = ChronoUnit.DAYS.between(then.toLocalDate(), current.toLocalDate())
        return when {
            days <= 0L -> "Today, ${then.format(timeFormat)}"
            days == 1L -> "Yesterday, ${then.format(timeFormat)}"
            days < 30L -> "$days days ago"
            else -> then.format(dateFormat)
        }
    }

    fun full(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(timestamp).atZone(zone).format(fullFormat)
}