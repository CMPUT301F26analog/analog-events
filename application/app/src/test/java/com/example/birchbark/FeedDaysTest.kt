package com.example.birchbark

import com.example.birchbark.ui.notifications.FeedDays
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

// See #118 in LLM.md
/**
 * Unit tests for the day and time labels in the notification feeds. Uses UTC
 * so the results are the same on every machine.
 */
class FeedDaysTest {

    private val utc: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 11, 29)

    private fun millis(day: LocalDate, hour: Int = 12, minute: Int = 0) =
        day.atTime(hour, minute).atZone(utc).toInstant().toEpochMilli()

    @Test
    fun sentToday_saysToday() {
        assertEquals("Today", FeedDays.dayLabel(millis(today), today, utc))
    }

    @Test
    fun sentYesterday_saysYesterday() {
        assertEquals("Yesterday", FeedDays.dayLabel(millis(today.minusDays(1)), today, utc))
    }

    @Test
    fun sentEarlier_showsTheDate() {
        assertEquals("Nov 20, 2026", FeedDays.dayLabel(millis(LocalDate.of(2026, 11, 20)), today, utc))
    }

    @Test
    fun timeLabel_isHoursAndMinutes() {
        assertEquals("3:05 PM", FeedDays.timeLabel(millis(today, 15, 5), utc))
    }

    @Test
    fun byDay_groupsInOrder() {
        val sent = listOf(millis(today, 18), millis(today, 9), millis(today.minusDays(1), 20))
        val days = FeedDays.byDay(sent, { it }, utc)
        assertEquals(listOf(today, today.minusDays(1)), days.map { it.first })
        assertEquals(2, days[0].second.size)
        assertEquals(1, days[1].second.size)
    }
}
