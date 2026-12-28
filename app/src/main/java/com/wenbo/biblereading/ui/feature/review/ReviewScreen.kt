package com.wenbo.biblereading.ui.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wenbo.biblereading.di.AppContainer
import com.wenbo.biblereading.domain.BibleCatalog
import com.wenbo.biblereading.domain.BookInfo
import com.wenbo.biblereading.domain.HeatmapDay
import com.wenbo.biblereading.ui.formatDayTitle
import com.wenbo.biblereading.ui.formatPercent

@Composable
fun ReviewScreen(container: AppContainer, modifier: Modifier = Modifier) {
    val vm: ReviewViewModel = viewModel { ReviewViewModel(container.readingRepository) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    val oldBooks = remember { BibleCatalog.books.filter { !it.isNewTestament } }
    val newBooks = remember { BibleCatalog.books.filter { it.isNewTestament } }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 6.dp),
            ) {
                Text(
                    "回顾",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "每一天的阅读，都在心里扎根",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) { padding ->
        if (state.loading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val stats = state.stats
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "progress") {
                    ProgressCard(
                        percent = stats.percent,
                        totalRead = stats.totalRead,
                        totalChapters = stats.totalChapters,
                    )
                }
                item(key = "stats") {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatTile(
                            value = state.stats.streakDays.toString(),
                            unit = "天",
                            label = "连续读经",
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = stats.todayCount.toString(),
                            unit = "章",
                            label = "今日已读",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = stats.last7DaysChapters.toString(),
                            unit = "章",
                            label = "近 7 天",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = state.noteCount.toString(),
                            unit = "篇",
                            label = "感悟笔记",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "heatmap") {
                    val heatmap = state.heatmap
                    if (heatmap != null) {
                        HeatmapCard(
                            weeks = heatmap.weeks,
                            monthLabels = heatmap.monthLabels,
                            today = state.today,
                            selectedDate = state.selectedDate,
                            dayChapters = state.selectedDayChapters,
                            onSelect = vm::selectDate,
                        )
                    }
                }
                item(key = "ot-header") {
                    BookGroupHeader(
                        title = "旧约",
                        books = oldBooks,
                        bookCounts = state.bookCounts,
                    )
                }
                items(oldBooks.size, key = { "ot-${oldBooks[it].id}" }) { index ->
                    val book = oldBooks[index]
                    BookProgressRow(book = book, read = state.bookCounts[book.id] ?: 0)
                }
                item(key = "nt-header") {
                    BookGroupHeader(
                        title = "新约",
                        books = newBooks,
                        bookCounts = state.bookCounts,
                    )
                }
                items(newBooks.size, key = { "nt-${newBooks[it].id}" }) { index ->
                    val book = newBooks[index]
                    BookProgressRow(book = book, read = state.bookCounts[book.id] ?: 0)
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(percent: Float, totalRead: Int, totalChapters: Int) {
    val remaining = (totalChapters - totalRead).coerceAtLeast(0)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                "全书阅读进度",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatPercent(percent),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "已读 $totalRead / $totalChapters 章",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (remaining == 0) {
                    "你已经读完整本圣经，愿主的话常与你同在。"
                } else {
                    "还剩 $remaining 章 · 每天读一章，约需 $remaining 天读完"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    unit: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                    ),
                    color = accent,
                    maxLines = 1,
                )
                Spacer(Modifier.width(1.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.copy(alpha = 0.8f),
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeatmapCard(
    weeks: List<List<HeatmapDay>>,
    monthLabels: Map<Int, String>,
    today: java.time.LocalDate,
    selectedDate: java.time.LocalDate,
    dayChapters: List<Pair<Int, Int>>,
    onSelect: (java.time.LocalDate) -> Unit,
) {
    val scrollState = rememberScrollState()
    // 默认滚到最右，显示最近几周
    // 等首帧布局完成后再滚动（首帧时 maxValue 还是 0，滚到最右会失效）
    LaunchedEffect(weeks.size) {
        withFrameNanos { }
        snapshotFlow { scrollState.maxValue }.first { it > 0 }
        scrollState.scrollTo(scrollState.maxValue)
    }
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val futureCell = MaterialTheme.colorScheme.surfaceContainerLow
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "读经日历",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "少",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(5.dp))
                LegendCell(Color(0x00000000), empty)
                LegendCell(primary.copy(alpha = 0.30f), empty)
                LegendCell(primary.copy(alpha = 0.55f), empty)
                LegendCell(primary.copy(alpha = 0.80f), empty)
                LegendCell(primary, empty)
                Spacer(Modifier.width(5.dp))
                Text(
                    "多",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.horizontalScroll(scrollState)) {
                // 月份标签
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(22.dp))
                    weeks.forEachIndexed { index, _ ->
                        val label = monthLabels[index]
                        Box(Modifier.width(18.dp)) {
                            if (label != null) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                val weekdayLabels = listOf("一", "", "三", "", "五", "", "日")
                for (row in 0..6) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = weekdayLabels[row],
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(22.dp),
                        )
                        weeks.forEach { week ->
                            val day = week[row]
                            val color = when {
                                day.isFuture -> futureCell
                                day.count <= 0 -> empty
                                day.count == 1 -> primary.copy(alpha = 0.30f)
                                day.count == 2 -> primary.copy(alpha = 0.55f)
                                day.count == 3 -> primary.copy(alpha = 0.80f)
                                else -> primary
                            }
                            val selected = day.date == selectedDate
                            Box(
                                Modifier
                                    .padding(end = 3.dp)
                                    .size(15.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = RoundedCornerShape(4.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable(enabled = !day.isFuture) { onSelect(day.date) },
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
            Text(
                text = formatDayTitle(selectedDate, today),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            if (dayChapters.isEmpty()) {
                Text(
                    text = "这一天没有读经记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dayChapters.forEach { (bookId, chapter) ->
                        val book = BibleCatalog.byId[bookId]
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = "${book?.zhShort.orEmpty()} $chapter",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendCell(color: Color, fallback: Color) {
    Box(
        Modifier
            .padding(end = 3.dp)
            .size(10.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (color.alpha == 0f) fallback else color),
    )
}

@Composable
private fun BookGroupHeader(title: String, books: List<BookInfo>, bookCounts: Map<Int, Int>) {
    val total = books.sumOf { it.chapterCount }
    val read = books.sumOf { bookCounts[it.id] ?: 0 }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "已读 $read / $total 章",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun BookProgressRow(book: BookInfo, read: Int) {
    val fraction = if (book.chapterCount == 0) 0f else read.toFloat() / book.chapterCount
    val finished = read >= book.chapterCount
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(96.dp)) {
            Text(
                text = book.zh,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (finished) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = book.en,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(10.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            drawStopIndicator = {},
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "$read / ${book.chapterCount}",
            style = MaterialTheme.typography.labelSmall,
            color = if (finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(52.dp),
        )
    }
}
