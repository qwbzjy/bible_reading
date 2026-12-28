package com.wenbo.biblereading.domain

import com.wenbo.biblereading.data.db.ReadStatusEntity
import java.time.DayOfWeek
import java.time.Month
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** 阅读统计汇总（回顾页顶部）。 */
data class ReadingStats(
    val totalRead: Int,
    val totalChapters: Int,
    val percent: Float,
    val todayCount: Int,
    val last7DaysChapters: Int,
    val streakDays: Int,
    val activeDays: Int,
)

/** 热力图单元格。 */
data class HeatmapDay(
    val date: LocalDate,
    val count: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
)

/** 热力图数据：每周一列（周一..周日），共 [weeks] 列。 */
data class Heatmap(
    val weeks: List<List<HeatmapDay>>,
    /** 列下标 -> 月份标签（"12月"），仅在该列周一所在月份变化时出现。 */
    val monthLabels: Map<Int, String>,
)

/** 阅读进度相关的纯计算，便于单元测试。 */
object ProgressStats {

    fun parseDate(key: String): LocalDate? = try {
        LocalDate.parse(key)
    } catch (_: Exception) {
        null
    }

    /** 日期 -> 当天标记已读的章节数。 */
    fun countByDate(statuses: List<ReadStatusEntity>): Map<LocalDate, Int> {
        val result = HashMap<LocalDate, Int>()
        for (s in statuses) {
            val d = parseDate(s.readDate) ?: continue
            result[d] = (result[d] ?: 0) + 1
        }
        return result
    }

    /** 日期 -> 当天读过的章节（书卷 id, 章号），按正典顺序排列。 */
    fun chaptersByDate(statuses: List<ReadStatusEntity>): Map<LocalDate, List<Pair<Int, Int>>> {
        val result = HashMap<LocalDate, MutableList<Pair<Int, Int>>>()
        for (s in statuses) {
            val d = parseDate(s.readDate) ?: continue
            result.getOrPut(d) { ArrayList() } += s.bookId to s.chapter
        }
        return result.mapValues { (_, list) -> list.sortedWith(compareBy({ it.first }, { it.second })) }
    }

    /** 连续阅读天数：从今天（若今天未读则从昨天）向前连续有读经记录的天数。 */
    fun streak(dates: Set<LocalDate>, today: LocalDate): Int {
        var cursor = when {
            today in dates -> today
            today.minusDays(1) in dates -> today.minusDays(1)
            else -> return 0
        }
        var days = 0
        while (cursor in dates) {
            days++
            cursor = cursor.minusDays(1)
        }
        return days
    }

    fun compute(
        statuses: List<ReadStatusEntity>,
        today: LocalDate,
        totalChapters: Int = BibleCatalog.totalChapters,
    ): ReadingStats {
        val counts = countByDate(statuses)
        val totalRead = statuses.size
        val last7 = (0L..6L).sumOf { counts[today.minusDays(it)] ?: 0 }
        return ReadingStats(
            totalRead = totalRead,
            totalChapters = totalChapters,
            percent = if (totalChapters == 0) 0f else totalRead * 100f / totalChapters,
            todayCount = counts[today] ?: 0,
            last7DaysChapters = last7,
            streakDays = streak(counts.keys, today),
            activeDays = counts.size,
        )
    }

    /** 书卷 id -> 已读章数。 */
    fun bookReadCounts(statuses: List<ReadStatusEntity>): Map<Int, Int> =
        statuses.groupingBy { it.bookId }.eachCount()

    /**
     * 生成以 [today] 所在周为最后一列、共 [weeks] 列的周历热力图（周一为一周起点）。
     * 若 [today] 是周一且 [includeNextWeek] 为 false，则最后一列从今天开始。
     */
    fun buildHeatmap(
        counts: Map<LocalDate, Int>,
        today: LocalDate,
        weeks: Int = 26,
    ): Heatmap {
        require(weeks >= 1) { "weeks 必须 >= 1" }
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val start = thisMonday.minusWeeks((weeks - 1).toLong())
        val columns = ArrayList<List<HeatmapDay>>(weeks)
        val labels = LinkedHashMap<Int, String>()
        var prevMonth = -1
        for (w in 0 until weeks) {
            val days = (0..6).map { offset ->
                val d = start.plusWeeks(w.toLong()).plusDays(offset.toLong())
                val future = d > today
                HeatmapDay(
                    date = d,
                    count = if (future) 0 else (counts[d] ?: 0),
                    isToday = d == today,
                    isFuture = future,
                )
            }
            columns += days
            val month = days.first().date.monthValue
            if (month != prevMonth) {
                labels[w] = "${month}月"
                prevMonth = month
            }
        }
        return Heatmap(weeks = columns, monthLabels = labels)
    }
}
