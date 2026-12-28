package com.wenbo.biblereading.ui.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.biblereading.data.LanguageMode
import com.wenbo.biblereading.data.ReadingRepository
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.domain.BibleCatalog
import com.wenbo.biblereading.domain.NotesFormat
import com.wenbo.biblereading.domain.Reference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class NotesUiState(
    val loading: Boolean = true,
    val notes: List<NoteEntity> = emptyList(),
    val totalCount: Int = 0,
    val query: String = "",
    val languageMode: LanguageMode = LanguageMode.BOTH,
)

class NotesViewModel(private val repository: ReadingRepository) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<NotesUiState> = combine(
        repository.observeAllNotes(),
        repository.settings,
        query,
    ) { notes, settings, q ->
        val keyword = q.trim()
        val filtered = if (keyword.isEmpty()) notes else notes.filter { matches(it, keyword) }
        NotesUiState(
            loading = false,
            notes = filtered,
            totalCount = notes.size,
            query = q,
            languageMode = settings.languageMode,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    private fun matches(note: NoteEntity, keyword: String): Boolean {
        val book = BibleCatalog.byId[note.bookId]
        val haystack = buildString {
            append(Reference.noteReference(note.bookId, note.chapter, note.verseStart, note.verseEnd))
            append(' ')
            append(book?.zh.orEmpty())
            append(' ')
            append(book?.en.orEmpty())
            append(' ')
            append(note.content)
            append(' ')
            append(note.quoteZh)
            append(' ')
            append(note.quoteEn)
        }.lowercase()
        return haystack.contains(keyword.lowercase())
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun updateNote(note: NoteEntity, content: String) {
        viewModelScope.launch { repository.updateNote(note, content) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    /** 生成用于分享的 Markdown；[onReady] 在主线程回调。 */
    fun buildExport(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val all = repository.observeAllNotes().first()
            onReady(NotesFormat.exportMarkdown(all, LocalDate.now()))
        }
    }
}
