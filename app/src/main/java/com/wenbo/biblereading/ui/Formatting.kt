package com.wenbo.biblereading.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** 进度百分比：保留一位小数，满 100% 时显示整数。 */
fun formatPercent(percent: Float): String =
    if (percent >= 100f) "100%" else String.format(Locale.US, "%.1f%%", percent)

/** "08:05" */
fun formatClock(hour: Int, minute: Int): String = String.format(Locale.US, "%02d:%02d", hour, minute)

/** 笔记时间："今天" / "昨天" / "12月28日" / "2025年12月28日"。 */
fun formatNoteDate(millis: Long, today: LocalDate): String {
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return when {
        date == today -> "今天"
        date == today.minusDays(1) -> "昨天"
        date.year == today.year -> "${date.monthValue}月${date.dayOfMonth}日"
        else -> "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    }
}

/** 热力图选中日期标题："12月28日 · 今天"。 */
fun formatDayTitle(date: LocalDate, today: LocalDate): String {
    val base = "${date.monthValue}月${date.dayOfMonth}日"
    return when (date) {
        today -> "$base · 今天"
        today.minusDays(1) -> "$base · 昨天"
        else -> "$base · 星期${"一二三四五六日"[date.dayOfWeek.value - 1]}"
    }
}
