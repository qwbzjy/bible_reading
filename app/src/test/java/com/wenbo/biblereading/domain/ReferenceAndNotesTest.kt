package com.wenbo.biblereading.domain

import com.wenbo.biblereading.data.LanguageMode
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.data.db.VerseGroupEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReferenceAndNotesTest {

    @Test
    fun chapterTitle_usesPsalmUnit() {
        assertEquals("创世记 第 1 章", Reference.chapterTitle(1, 1))
        assertEquals("诗篇 第 23 篇", Reference.chapterTitle(19, 23))
        assertEquals("启示录 第 22 章", Reference.chapterTitle(66, 22))
    }

    @Test
    fun noteReference_wholeChapterSingleAndRange() {
        assertEquals("约翰福音 第 3 章", Reference.noteReference(43, 3, 0, 0))
        assertEquals("约翰福音 3:16", Reference.noteReference(43, 3, 16, 16))
        assertEquals("约翰福音 3:16-17", Reference.noteReference(43, 3, 16, 17))
    }

    @Test
    fun verseLabel_formatsRange() {
        assertEquals("3", Reference.verseLabel(3, 3))
        assertEquals("20-21", Reference.verseLabel(20, 21))
    }

    private fun group(index: Int, start: Int, end: Int, zh: String, en: String) = VerseGroupEntity(
        bookId = 1, chapter = 1, groupIndex = index, verseStart = start, verseEnd = end, zh = zh, en = en,
    )

    @Test
    fun copyText_followsLanguageMode() {
        val groups = listOf(
            group(1, 1, 1, "起初", "In the beginning"),
            group(2, 2, 3, "地是空虚", "And the earth"),
        )
        val both = NotesFormat.copyText(1, 1, groups, LanguageMode.BOTH)
        assertEquals(
            "创世记 1:1-3\n起初\nIn the beginning\n地是空虚\nAnd the earth",
            both,
        )
        val zh = NotesFormat.copyText(1, 1, groups, LanguageMode.ZH)
        assertEquals("创世记 1:1-3\n起初\n地是空虚", zh)
        val en = NotesFormat.copyText(1, 1, groups, LanguageMode.EN)
        assertEquals("创世记 1:1-3\nIn the beginning\nAnd the earth", en)
    }

    @Test
    fun quote_fallsBackWhenLanguageMissing() {
        val note = NoteEntity(
            id = 1, bookId = 43, chapter = 3, verseStart = 16, verseEnd = 16,
            quoteZh = "神爱世人", quoteEn = "", content = "c", createdAt = 0, updatedAt = 0,
        )
        assertEquals("神爱世人", NotesFormat.quote(note, LanguageMode.EN))
        assertEquals("神爱世人", NotesFormat.quote(note, LanguageMode.ZH))
    }

    @Test
    fun exportMarkdown_containsAllNotes() {
        val notes = listOf(
            NoteEntity(
                id = 1, bookId = 43, chapter = 3, verseStart = 16, verseEnd = 16,
                quoteZh = "神爱世人", quoteEn = "For God so loved", content = "感谢主",
                createdAt = 0, updatedAt = 0,
            ),
            NoteEntity(
                id = 2, bookId = 19, chapter = 23, verseStart = 0, verseEnd = 0,
                quoteZh = "", quoteEn = "", content = "牧者引领",
                createdAt = 0, updatedAt = 0,
            ),
        )
        val md = NotesFormat.exportMarkdown(notes, LocalDate.of(2026, 12, 28))
        assertTrue(md.startsWith("# 读经感悟"))
        assertTrue(md.contains("## 约翰福音 3:16"))
        assertTrue(md.contains("> 神爱世人"))
        assertTrue(md.contains("感谢主"))
        assertTrue(md.contains("## 诗篇 第 23 篇"))
        assertTrue(md.contains("牧者引领"))
        assertTrue(md.contains("2026-12-28"))
    }

    @Test
    fun shareText_singleNote() {
        val note = NoteEntity(
            id = 1, bookId = 43, chapter = 3, verseStart = 16, verseEnd = 17,
            quoteZh = "神爱世人", quoteEn = "For God so loved", content = " 感谢主 ",
            createdAt = 0, updatedAt = 0,
        )
        val text = NotesFormat.shareText(note, LocalDate.of(2026, 12, 28), LanguageMode.BOTH)
        assertEquals(
            "约翰福音 3:16-17\n神爱世人\nFor God so loved\n\n感谢主\n\n—— 每日读经 · 2026-12-28\n",
            text,
        )
    }

    @Test
    fun shareText_wholeChapterWithoutQuote() {
        val note = NoteEntity(
            id = 2, bookId = 19, chapter = 23, verseStart = 0, verseEnd = 0,
            quoteZh = "", quoteEn = "", content = "牧者引领",
            createdAt = 0, updatedAt = 0,
        )
        val text = NotesFormat.shareText(note, LocalDate.of(2026, 12, 28))
        assertTrue(text.startsWith("诗篇 第 23 篇\n\n牧者引领"))
    }

    @Test
    fun exportMarkdown_emptyNotes() {
        val md = NotesFormat.exportMarkdown(emptyList(), LocalDate.of(2026, 12, 28))
        assertTrue(md.contains("暂无感悟"))
    }
}
