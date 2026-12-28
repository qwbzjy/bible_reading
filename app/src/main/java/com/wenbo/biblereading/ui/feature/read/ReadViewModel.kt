package com.wenbo.biblereading.ui.feature.read

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.biblereading.data.AppSettings
import com.wenbo.biblereading.data.ChapterData
import com.wenbo.biblereading.data.LanguageMode
import com.wenbo.biblereading.data.ReadingRepository
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.data.db.VerseGroupEntity
import com.wenbo.biblereading.domain.BibleCatalog
import com.wenbo.biblereading.domain.BookInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 当前选中的经节组范围（下标为章内 group 列表下标）。 */
data class Selection(val anchor: Int, val focus: Int) {
    val range: IntRange get() = if (anchor <= focus) anchor..focus else focus..anchor
}

data class ReadUiState(
    val loading: Boolean = true,
    val bookId: Int = 1,
    val chapter: Int = 1,
    val intro: String = "",
    val groups: List<VerseGroupEntity> = emptyList(),
    val readKeys: Set<Long> = emptySet(),
    /** 已导入、可以阅读的章节（bookId * 1000 + chapter）。 */
    val availableKeys: Set<Long> = emptySet(),
    val chapterNotes: List<NoteEntity> = emptyList(),
    val chapterAvailable: Boolean = true,
    val selection: IntRange? = null,
    val selectedNotes: List<NoteEntity> = emptyList(),
    val languageMode: LanguageMode = LanguageMode.BOTH,
    val fontScale: Float = 1f,
) {
    val book: BookInfo get() = BibleCatalog.byId.getValue(bookId)
    val isRead: Boolean get() = key(bookId, chapter) in readKeys
    val previousChapter: Pair<Int, Int>? get() = BibleCatalog.previousChapter(bookId, chapter)
    val nextChapter: Pair<Int, Int>? get() = BibleCatalog.nextChapter(bookId, chapter)

    /** 该经节组是否有笔记（按节号范围判断，同节合并组也能标出）。 */
    fun groupHasNote(group: VerseGroupEntity): Boolean = chapterNotes.any { note ->
        note.verseStart != 0 && note.verseStart <= group.verseEnd && note.verseEnd >= group.verseStart
    }

    companion object {
        fun key(bookId: Int, chapter: Int): Long = bookId * 1000L + chapter
    }
}

private data class BaseState(
    val bookId: Int,
    val chapter: Int,
    val data: ChapterData?,
    val notes: List<NoteEntity>,
    val settings: AppSettings,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ReadViewModel(private val repository: ReadingRepository) : ViewModel() {

    /** null 表示尚未从设置中读出上次阅读位置。 */
    private val position = MutableStateFlow<Pair<Int, Int>?>(null)
    private val selection = MutableStateFlow<Selection?>(null)


    /** 最近一次因「点按已选中的经节」而取消选中的时间（uptime）。 */
    @Volatile
    private var lastDeselectAt = 0L

    /** 最近一次因点按已选经节而被取消的选中（供界面防误触判定）。 */
    private val _dismissed = MutableStateFlow<Selection?>(null)
    val dismissedSelection: StateFlow<Selection?> = _dismissed.asStateFlow()

    private val chapterData: Flow<ChapterData> = position.flatMapLatest { pos ->
        if (pos == null) emptyFlow() else flow { emit(repository.loadChapter(pos.first, pos.second)) }
    }

    private val chapterNotes: Flow<List<NoteEntity>> = position.flatMapLatest { pos ->
        if (pos == null) emptyFlow() else repository.observeChapterNotes(pos.first, pos.second)
    }

    /** 已导入章节集合：首次安装后后台导入完成时会从空集变为全部章节。 */
    private val availableKeys = MutableStateFlow<Set<Long>>(emptySet())

    private val baseFlow: Flow<BaseState> = combine(
        position,
        chapterData,
        chapterNotes,
        repository.settings,
    ) { pos, data, notes, settings ->
        BaseState(
            bookId = pos?.first ?: 1,
            chapter = pos?.second ?: 1,
            // 切换章节时回到 loading 状态，避免短暂显示上一章内容
            data = data.takeIf { pos != null && it.groups.isNotEmpty() },
            notes = notes,
            settings = settings,
        )
    }

    val uiState: StateFlow<ReadUiState> = combine(
        baseFlow,
        repository.observeReadStatuses(),
        selection,
        availableKeys,
    ) { base, statuses, sel, available ->
        val groups = base.data?.groups.orEmpty()
        val range = sel?.range?.takeIf { r -> groups.isNotEmpty() && r.first in groups.indices && r.last in groups.indices }
        val selectedNotes = if (range == null) {
            emptyList()
        } else {
            val startVerse = groups[range.first].verseStart
            val endVerse = groups[range.last].verseEnd
            base.notes.filter { it.verseStart != 0 && it.verseStart <= endVerse && it.verseEnd >= startVerse }
        }
        ReadUiState(
            loading = false,
            bookId = base.bookId,
            chapter = base.chapter,
            intro = base.data?.intro.orEmpty(),
            groups = groups,
            readKeys = statuses.map { ReadUiState.key(it.bookId, it.chapter) }.toSet(),
            availableKeys = available,
            chapterNotes = base.notes,
            chapterAvailable = base.data != null,
            selection = range,
            selectedNotes = selectedNotes,
            languageMode = base.settings.languageMode,
            fontScale = base.settings.fontScale,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadUiState())

    init {
        viewModelScope.launch {
            // 后台导入期间，已可读章节从中途开始暴露，导入完成后为全部章节
            refreshAvailable(background = false)
            // 首次安装：后台导入完成后刷新可选章节
            launch {
                while (repository.importedChapterCount() < BibleCatalog.totalChapters) {
                    delay(2_000)
                    refreshAvailable(background = true)
                }
            }
            val s = repository.settings.first()
            val bookId = s.lastBookId.coerceIn(1, BibleCatalog.books.size)
            val maxChapter = BibleCatalog.byId.getValue(bookId).chapterCount
            val chapter = s.lastChapter.coerceIn(1, maxChapter)
            // 首次安装时后台仍在补齐经文：若上次位置尚未导入，退回最近可读的章
            position.value = if (repository.isChapterAvailable(bookId, chapter)) {
                bookId to chapter
            } else {
                lastAvailableChapter(bookId, chapter)
            }
        }
    }

    private suspend fun refreshAvailable(background: Boolean) {
        val count = repository.importedChapterCount()
        // 后台轮询期间只在前台数据已就绪后才更新，避免覆盖初次读取
        if (background && availableKeys.value.isEmpty()) return
        if (count == availableKeys.value.size) return
        availableKeys.value = (0 until count).mapNotNull { BibleCatalog.chapterAt(it) }
            .map { ReadUiState.key(it.first, it.second) }
            .toSet()
    }

    /** 从 [bookId]:[chapter] 向前寻找最近一个已导入的章（最多回溯到全书第一章）。 */
    private suspend fun lastAvailableChapter(bookId: Int, chapter: Int): Pair<Int, Int> {
        var cursor = BibleCatalog.globalChapterIndex(bookId, chapter)
        while (cursor > 0) {
            val (b, c) = BibleCatalog.chapterAt(--cursor) ?: break
            if (repository.isChapterAvailable(b, c)) return b to c
        }
        return 1 to 1
    }

    fun openChapter(bookId: Int, chapter: Int) {
        val target = bookId to chapter
        _dismissed.value = null
        // 还没导入的章（首次安装的后台导入中）不跳转
        if (!isAvailable(ReadUiState.key(bookId, chapter))) return
        selection.value = null
        if (position.value == target) return
        position.value = target
        viewModelScope.launch { repository.saveLastPosition(bookId, chapter) }
    }

    fun goNext() {
        val pos = position.value ?: return
        BibleCatalog.nextChapter(pos.first, pos.second)
            ?.takeIf { isAvailable(ReadUiState.key(it.first, it.second)) }
            ?.let { openChapter(it.first, it.second) }
    }

    fun goPrevious() {
        val pos = position.value ?: return
        BibleCatalog.previousChapter(pos.first, pos.second)?.let { openChapter(it.first, it.second) }
    }

    /** 已导入章节；数据尚未读取时为 null（默认允许）。 */
    private fun isAvailable(key: Long): Boolean =
        availableKeys.value.let { it.isEmpty() || key in it }

    /** 点按经节：首次点选单节；再点其他节扩展为范围；再点唯一选中节取消。 */
    fun onGroupTap(index: Int) {
        val cur = selection.value
        selection.value = when {
            cur == null -> {
                _dismissed.value = null
                Selection(index, index)
            }
            cur.anchor == cur.focus && cur.anchor == index -> {
                lastDeselectAt = SystemClock.uptimeMillis()
                _dismissed.value = cur
                null
            }
            else -> {
                _dismissed.value = null
                cur.copy(focus = index)
            }
        }
    }

    fun clearSelection() {
        selection.value = null
    }

    /** 恢复被误触取消的选中。 */
    fun restoreSelection(selectionToRestore: Selection) {
        selection.value = selectionToRestore
    }

    /**
     * 底部操作条上的按钮被点时，会先触发一次「点按经节」再执行按钮动作，
     * 于是选中被取消、操作条随即消失。按钮调用此方法撤销刚刚发生的取消。
     */
    fun undoPendingDeselect() {
        if (SystemClock.uptimeMillis() - lastDeselectAt > 600L) return
        val pending = _dismissed.value ?: return
        selection.value = pending
    }

    /** 标记当前章已读；若不是最后一章，自动跳到下一章。 */
    fun markReadAndContinue() {
        val pos = position.value ?: return
        val next = BibleCatalog.nextChapter(pos.first, pos.second)
        viewModelScope.launch {
            repository.markRead(pos.first, pos.second)
            if (next != null) openChapter(next.first, next.second)
        }
    }

    fun unmarkRead() {
        val pos = position.value ?: return
        viewModelScope.launch { repository.unmarkRead(pos.first, pos.second) }
    }

    fun createNote(
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
        quoteZh: String,
        quoteEn: String,
        content: String,
    ) {
        viewModelScope.launch {
            repository.createNote(bookId, chapter, verseStart, verseEnd, quoteZh, quoteEn, content)
        }
    }

    fun updateNote(note: NoteEntity, content: String) {
        viewModelScope.launch { repository.updateNote(note, content) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }
}
