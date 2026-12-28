package com.wenbo.biblereading.domain

import com.wenbo.biblereading.data.db.ReadStatusEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ProgressStatsTest {

    private fun status(bookId: Int, chapter: Int, date: String): ReadStatusEntity =
        ReadStatusEntity(bookId = bookId, chapter = chapter, readAt = 0L, readDate = date)

    @Test
    fun countByDate_groupsAndIgnoresInvalidDates() {
        val statuses = listOf(
            status(1, 1, "2026-01-01"),
            status(1, 2, "2026-01-01"),
            status(1, 3, "2026-01-02"),
            status(1, 4, "not-a-date"),
        )
        val counts = ProgressStats.countByDate(statuses)
        assertEquals(2, counts[LocalDate.of(2026, 1, 1)])
        assertEquals(1, counts[LocalDate.of(2026, 1, 2)])
        assertEquals(2, counts.size)
    }

    @Test
    fun chaptersByDate_sortedInCanonicalOrder() {
        val statuses = listOf(status(2, 5, "2026-01-01"), status(1, 20, "2026-01-01"), status(1, 2, "2026-01-01"))
        val byDate = ProgressStats.chaptersByDate(statuses)
        assertEquals(listOf(1 to 2, 1 to 20, 2 to 5), byDate[LocalDate.of(2026, 1, 1)])
    }

    @Test
    fun streak_countsBackwardsFromToday() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(
            today,
            today.minusDays(1),
            today.minusDays(2),
            today.minusDays(4),
        )
        assertEquals(3, ProgressStats.streak(dates, today))
    }

    @Test
    fun streak_todayMissingFallsBackToYesterday() {
        val today = LocalDate.of(2026, 3, 10)
        val dates = setOf(today.minusDays(1), today.minusDays(2))
        assertEquals(2, ProgressStats.streak(dates, today))
    }

    @Test
    fun streak_emptyWhenLastReadTooLongAgo() {
        val today = LocalDate.of(2026, 3, 10)
        assertEquals(0, ProgressStats.streak(emptySet(), today))
        assertEquals(0, ProgressStats.streak(setOf(today.minusDays(2)), today))
    }

    @Test
    fun compute_basicAggregates() {
        val today = LocalDate.of(2026, 3, 10)
        val statuses = listOf(
            status(1, 1, "2026-03-10"),
            status(1, 2, "2026-03-10"),
            status(1, 3, "2026-03-09"),
            status(1, 4, "2026-03-01"),
            status(1, 5, "2026-02-01"),
        )
        val stats = ProgressStats.compute(statuses, today, totalChapters = 100)
        assertEquals(5, stats.totalRead)
        assertEquals(2, stats.todayCount)
        assertEquals(3, stats.last7DaysChapters) // 03-10 x2 + 03-09
        assertEquals(2, stats.streakDays)
        assertEquals(4, stats.activeDays)
        assertEquals(5f, stats.percent, 0.001f)
    }

    @Test
    fun compute_percentZeroWhenNoChapters() {
        val stats = ProgressStats.compute(emptyList(), LocalDate.of(2026, 3, 10), totalChapters = 0)
        assertEquals(0f, stats.percent, 0.001f)
    }

    @Test
    fun heatmap_hasRequestedWeeksAndMondayStart() {
        val today = LocalDate.of(2026, 3, 10) // 星期二
        val heatmap = ProgressStats.buildHeatmap(
            counts = mapOf(today to 3, today.minusDays(1) to 1),
            today = today,
            weeks = 4,
        )
        assertEquals(4, heatmap.weeks.size)
        heatmap.weeks.forEach { week ->
            assertEquals(7, week.size)
            assertEquals(DayOfWeek.MONDAY, week.first().date.dayOfWeek)
            assertEquals(DayOfWeek.SUNDAY, week.last().date.dayOfWeek)
        }
        val lastWeek = heatmap.weeks.last()
        val todayCell = lastWeek.first { it.date == today }
        assertEquals(3, todayCell.count)
        assertTrue(todayCell.isToday)
        assertFalse(todayCell.isFuture)
        // 今天之后的日子标记为未来
        assertTrue(lastWeek.first { it.date == today.plusDays(1) }.isFuture)
        // 上一天
        assertEquals(1, lastWeek.first { it.date == today.minusDays(1) }.count)
    }

    @Test
    fun heatmap_monthLabelsMarkMonthChanges() {
        val today = LocalDate.of(2026, 3, 10)
        val heatmap = ProgressStats.buildHeatmap(emptyMap(), today, weeks = 6)
        assertTrue(heatmap.monthLabels.isNotEmpty())
        // 每个标签都应与前一列周一所在月份不同（第一列除外）
        heatmap.monthLabels.keys.sorted().drop(1).forEach { col ->
            val prev = heatmap.weeks[col - 1].first().date.monthValue
            val cur = heatmap.weeks[col].first().date.monthValue
            assertTrue(prev != cur)
        }
    }

    @Test
    fun bookReadCounts_groupsByBook() {
        val statuses = listOf(status(1, 1, "2026-01-01"), status(1, 2, "2026-01-01"), status(2, 1, "2026-01-02"))
        val counts = ProgressStats.bookReadCounts(statuses)
        assertEquals(2, counts[1])
        assertEquals(1, counts[2])
        assertNull(counts[3])
    }
}
