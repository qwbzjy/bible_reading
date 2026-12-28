package com.wenbo.biblereading.ui.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.biblereading.data.ReadingRepository
import com.wenbo.biblereading.domain.Heatmap
import com.wenbo.biblereading.domain.ProgressStats
import com.wenbo.biblereading.domain.ReadingStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class ReviewUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val stats: ReadingStats = ReadingStats(0, 1189, 0f, 0, 0, 0, 0),
    val heatmap: Heatmap? = null,
    val bookCounts: Map<Int, Int> = emptyMap(),
    val noteCount: Int = 0,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedDayChapters: List<Pair<Int, Int>> = emptyList(),
)

class ReviewViewModel(repository: ReadingRepository) : ViewModel() {

    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    val uiState: StateFlow<ReviewUiState> = combine(
        repository.observeReadStatuses(),
        repository.observeNoteCount(),
        selectedDate,
    ) { statuses, noteCount, picked ->
        val today = LocalDate.now()
        val counts = ProgressStats.countByDate(statuses)
        val byDate = ProgressStats.chaptersByDate(statuses)
        val day = picked?.takeIf { !it.isAfter(today) } ?: today
        ReviewUiState(
            loading = false,
            today = today,
            stats = ProgressStats.compute(statuses, today),
            heatmap = ProgressStats.buildHeatmap(counts, today, weeks = 26),
            bookCounts = ProgressStats.bookReadCounts(statuses),
            noteCount = noteCount,
            selectedDate = day,
            selectedDayChapters = byDate[day].orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReviewUiState())

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }
}
