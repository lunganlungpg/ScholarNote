package com.scholarnote.core.common

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {

    @Test
    fun `formatBytes formats bytes kilobytes megabytes and gigabytes cleanly`() {
        assertEquals("0 B", Formatters.formatBytes(0L))
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("2.0 KB", Formatters.formatBytes(2048L))
        assertEquals("1.50 MB", Formatters.formatBytes(1_572_864L))
        assertEquals("1.00 GB", Formatters.formatBytes(1_073_741_824L))
    }

    @Test
    fun `formatRelativeTime calculates minutes hours and days from anchor`() {
        val now = 1_750_000_000_000L
        assertEquals("Just now", Formatters.formatRelativeTime(0L, now))
        assertEquals("Just now", Formatters.formatRelativeTime(now - 20_000L, now))
        assertEquals("15m ago", Formatters.formatRelativeTime(now - 15 * 60_000L, now))
        assertEquals("3h ago", Formatters.formatRelativeTime(now - 3 * 3_600_000L, now))
        assertEquals("2d ago", Formatters.formatRelativeTime(now - 2 * 86_400_000L, now))
    }

    @Test
    fun `formatHeaderDateTime outputs human readable date and time in UTC`() {
        val epochMs = 1_735_689_600_000L // 2025-01-01 00:00:00 UTC (Wednesday)
        val formatted = Formatters.formatHeaderDateTime(
            epochMs = epochMs,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertTrue(formatted.contains("Wednesday"))
        assertTrue(formatted.contains("Jan 1, 2025"))
    }
}
