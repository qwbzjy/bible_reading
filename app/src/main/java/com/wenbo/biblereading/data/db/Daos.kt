package com.wenbo.biblereading.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE bookId = :bookId AND chapter = :chapter LIMIT 1")
    suspend fun getChapter(bookId: Int, chapter: Int): ChapterEntity?

    @Query("SELECT * FROM verse_groups WHERE bookId = :bookId AND chapter = :chapter ORDER BY groupIndex")
    suspend fun getGroups(bookId: Int, chapter: Int): List<VerseGroupEntity>

    @Query("SELECT COUNT(*) FROM verse_groups")
    suspend fun verseGroupCount(): Int

    /** 已导入（可阅读）章节的 id 列表（bookId * 1000 + chapter）。 */

    @Query("SELECT (bookId * 1000 + chapter) FROM chapters")
    suspend fun importedChapterIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<VerseGroupEntity>)
}

@Dao
interface ReadStatusDao {
    @Query("SELECT * FROM read_status")
    fun observeAll(): Flow<List<ReadStatusEntity>>

    @Query("SELECT * FROM read_status")
    suspend fun getAll(): List<ReadStatusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(status: ReadStatusEntity)

    @Query("DELETE FROM read_status WHERE bookId = :bookId AND chapter = :chapter")
    suspend fun delete(bookId: Int, chapter: Int)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE bookId = :bookId AND chapter = :chapter ORDER BY verseStart, updatedAt DESC")
    fun observeByChapter(bookId: Int, chapter: Int): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM notes ORDER BY bookId, chapter, verseStart, createdAt")
    suspend fun getAll(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
