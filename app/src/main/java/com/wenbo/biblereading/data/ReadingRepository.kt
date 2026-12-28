package com.wenbo.biblereading.data

import android.content.res.AssetManager
import android.os.SystemClock
import android.util.Log
import androidx.room.withTransaction
import com.wenbo.biblereading.data.db.AppDatabase
import com.wenbo.biblereading.data.db.ChapterEntity
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.data.db.ReadStatusEntity
import com.wenbo.biblereading.data.db.VerseGroupEntity
import com.wenbo.biblereading.domain.BibleCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId

sealed interface SeedState {
    data object Idle : SeedState
    data object Loading : SeedState
    data object Ready : SeedState
    data class Error(val message: String) : SeedState
}

data class ChapterData(
    val intro: String = "",
    val groups: List<VerseGroupEntity> = emptyList(),
)

@Serializable
private data class BibleAsset(
    val version: Int = 1,
    val chapters: List<ChapterAsset>,
)

@Serializable
private data class ChapterAsset(
    val intro: String = "",
    val groups: List<GroupAsset>,
)

@Serializable
private data class GroupAsset(
    val a: Int,
    val b: Int,
    val zh: String = "",
    val en: String = "",
)

/**
 * 读经数据仓库：首次启动时把内置 JSON 经文字典导入 Room，
 * 其余时间全部从本地数据库读取。
 */
class ReadingRepository(
    private val database: AppDatabase,
    private val settingsRepository: SettingsRepository,
) {
    /** 数据已可用（可立即显示经文，后台补全扫描仍在进行）。 */
    private val _seeded = MutableStateFlow(false)
    val seeded: StateFlow<Boolean> = _seeded.asStateFlow()

    private val _seedState = MutableStateFlow<SeedState>(SeedState.Idle)
    val seedState: StateFlow<SeedState> = _seedState.asStateFlow()

    private val seedMutex = Mutex()

    val settings: Flow<AppSettings> get() = settingsRepository.settings

    /** 把内置的 bible.json 导入数据库（只需成功执行一次）。 */
    suspend fun ensureSeeded(assets: AssetManager) {
        seedMutex.withLock {
            if (_seedState.value == SeedState.Ready) return
            _seedState.value = SeedState.Loading
            try {
                val dao = database.chapterDao()
                // 首次安装：先同步导入「读经起点」用到的前若干章，界面立刻可用；
                // 其余章节在后台继续导入（阅读位置做过边界限制，不会读到尚未导入的章）。
                if (dao.verseGroupCount() == 0) {
                    seedFromAsset(assets, untilChapter = FAST_SEED_CHAPTERS)
                }
                _seeded.value = true
                _seedState.value = SeedState.Ready
                if (dao.verseGroupCount() < EXPECTED_GROUPS) {
                    seedFromAsset(assets, untilChapter = Int.MAX_VALUE)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "经文数据初始化失败", t)
                _seedState.value = SeedState.Error(t.message ?: "未知错误")
            }
        }
    }

    /**
     * 把内置经文写入数据库。[untilChapter] 为全局章序号上限（不含），
     * 例如 78 表示只导入创世记全部 50 章 + 出埃及记前 28 章；已存在的章会跳过。
     */
    private suspend fun seedFromAsset(assets: AssetManager, untilChapter: Int) {
        val started = SystemClock.elapsedRealtime()
        val text = assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val asset = jsonFormat.decodeFromString(BibleAsset.serializer(), text)
        check(asset.chapters.size == BibleCatalog.totalChapters) {
            "经文数据章数不符：${asset.chapters.size} != ${BibleCatalog.totalChapters}"
        }
        val end = untilChapter.coerceAtMost(asset.chapters.size)
        val existing = database.chapterDao().importedChapterIds().toHashSet()
        val chapters = ArrayList<ChapterEntity>(end)
        val groups = ArrayList<VerseGroupEntity>(31_500)
        var index = 0
        for (book in BibleCatalog.books) {
            for (chapter in 1..book.chapterCount) {
                val ch = asset.chapters[index++]
                if (index > end) break
                if (chapterKey(book.id, chapter) in existing) continue
                chapters += ChapterEntity(book.id, chapter, ch.intro, ch.groups.size)
                ch.groups.forEachIndexed { i, g ->
                    groups += VerseGroupEntity(
                        bookId = book.id,
                        chapter = chapter,
                        groupIndex = i + 1,
                        verseStart = g.a,
                        verseEnd = g.b,
                        zh = g.zh,
                        en = g.en,
                    )
                }
            }
        }
        database.withTransaction {
            database.chapterDao().insertChapters(chapters)
            database.chapterDao().insertGroups(groups)
        }
        Log.i(
            TAG,
            "经文导入（至第 $end 章）：${chapters.size} 章 / ${groups.size} 节组，耗时 ${SystemClock.elapsedRealtime() - started}ms",
        )
    }

    /** 该章是否已导入（可阅读）。 */
    suspend fun isChapterAvailable(bookId: Int, chapter: Int): Boolean =
        database.chapterDao().getChapter(bookId, chapter) != null

    /** 已导入的总章数。 */
    suspend fun importedChapterCount(): Int = database.chapterDao().importedChapterIds().size

    suspend fun loadChapter(bookId: Int, chapter: Int): ChapterData {
        val ch = database.chapterDao().getChapter(bookId, chapter)
        val groups = database.chapterDao().getGroups(bookId, chapter)
        return ChapterData(intro = ch?.intro.orEmpty(), groups = groups)
    }

    fun observeReadStatuses(): Flow<List<ReadStatusEntity>> = database.readStatusDao().observeAll()

    fun observeChapterNotes(bookId: Int, chapter: Int): Flow<List<NoteEntity>> =
        database.noteDao().observeByChapter(bookId, chapter)

    fun observeAllNotes(): Flow<List<NoteEntity>> = database.noteDao().observeAll()

    fun observeNoteCount(): Flow<Int> = database.noteDao().observeCount()

    suspend fun markRead(bookId: Int, chapter: Int, now: Long = System.currentTimeMillis()) {
        val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        database.readStatusDao().upsert(
            ReadStatusEntity(bookId = bookId, chapter = chapter, readAt = now, readDate = date),
        )
    }

    suspend fun unmarkRead(bookId: Int, chapter: Int) {
        database.readStatusDao().delete(bookId, chapter)
    }

    suspend fun createNote(
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
        quoteZh: String,
        quoteEn: String,
        content: String,
        now: Long = System.currentTimeMillis(),
    ) {
        database.noteDao().upsert(
            NoteEntity(
                bookId = bookId,
                chapter = chapter,
                verseStart = verseStart,
                verseEnd = verseEnd,
                quoteZh = quoteZh,
                quoteEn = quoteEn,
                content = content.trim(),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun updateNote(note: NoteEntity, content: String, now: Long = System.currentTimeMillis()) {
        database.noteDao().upsert(note.copy(content = content.trim(), updatedAt = now))
    }

    suspend fun deleteNote(id: Long) {
        database.noteDao().deleteById(id)
    }

    suspend fun getAllNotes(): List<NoteEntity> = database.noteDao().getAll()

    suspend fun saveLastPosition(bookId: Int, chapter: Int) {
        settingsRepository.setLastPosition(bookId, chapter)
    }

    // ── 设置 ─────────────────────────────────────────────

    suspend fun setReminderEnabled(enabled: Boolean) = settingsRepository.setReminderEnabled(enabled)

    suspend fun setReminderTime(hour: Int, minute: Int) = settingsRepository.setReminderTime(hour, minute)

    suspend fun setLanguageMode(mode: LanguageMode) = settingsRepository.setLanguageMode(mode)

    suspend fun setFontScale(scale: Float) = settingsRepository.setFontScale(scale)

    suspend fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)

    suspend fun setNotificationPrompted(prompted: Boolean) = settingsRepository.setNotificationPrompted(prompted)

    suspend fun currentSettings(): AppSettings = settingsRepository.settings.first()

    private companion object {
        const val TAG = "ReadingRepository"
        const val ASSET_NAME = "bible.json"
        /** 首屏同步导入的章数：创世记全部 + 出埃及记前 28 章。 */
        const val FAST_SEED_CHAPTERS = 78
        /** 内置经文的总节组数（31,033），用于判断后台导入是否完成。 */
        const val EXPECTED_GROUPS = 31_033

        fun chapterKey(bookId: Int, chapter: Int): Long = bookId * 1000L + chapter

        val jsonFormat = Json { ignoreUnknownKeys = true }
    }
}
