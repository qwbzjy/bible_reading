package com.wenbo.biblereading.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 章信息（目前只存章前题注：诗篇标题、卷标等）。 */
@Entity(tableName = "chapters", primaryKeys = ["bookId", "chapter"])
data class ChapterEntity(
    val bookId: Int,
    val chapter: Int,
    val intro: String,
    val groupCount: Int,
)

/**
 * 对齐后的经节组：中文（和合本）与英文（KJV）按节号对齐。
 *  - [verseStart]..[verseEnd] 为节号范围（和合本存在合并节，如 20-21）
 *  - [zh] / [en] 缺失时为空字符串
 */
@Entity(tableName = "verse_groups", primaryKeys = ["bookId", "chapter", "groupIndex"])
data class VerseGroupEntity(
    val bookId: Int,
    val chapter: Int,
    val groupIndex: Int,
    val verseStart: Int,
    val verseEnd: Int,
    val zh: String,
    val en: String,
)

/** 章节已读标记；重复标记时覆盖（依赖 bookId+chapter 唯一索引）。 */
@Entity(
    tableName = "read_status",
    indices = [Index(value = ["bookId", "chapter"], unique = true)],
)
data class ReadStatusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Int,
    val chapter: Int,
    val readAt: Long,
    /** 本地日期 yyyy-MM-dd，用于日历热力图与连续天数统计。 */
    val readDate: String,
)

/** 感悟笔记；verseStart == 0 表示整章感悟。 */
@Entity(
    tableName = "notes",
    indices = [Index(value = ["bookId", "chapter"])],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int,
    /** 写下笔记时的经文快照（和合本），可为空字符串。 */
    val quoteZh: String,
    /** 写下笔记时的经文快照（KJV），可为空字符串。 */
    val quoteEn: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
)
