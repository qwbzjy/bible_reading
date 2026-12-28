package com.wenbo.biblereading.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleCatalogTest {

    @Test
    fun totals_matchCanon() {
        assertEquals(66, BibleCatalog.books.size)
        assertEquals(39, BibleCatalog.books.count { !it.isNewTestament })
        assertEquals(27, BibleCatalog.books.count { it.isNewTestament })
        assertEquals(1189, BibleCatalog.totalChapters)
    }

    @Test
    fun chapterAt_mapsGlobalIndex() {
        assertEquals(1 to 1, BibleCatalog.chapterAt(0))
        assertEquals(1 to 50, BibleCatalog.chapterAt(49))
        // 创世记至约伯记共 478 章，诗篇 1 篇由此开始
        assertEquals(19 to 1, BibleCatalog.chapterAt(478))
        assertEquals(20 to 1, BibleCatalog.chapterAt(628)) // 诗篇 150 篇之后是箴言
        assertNull(BibleCatalog.chapterAt(-1))
        assertNull(BibleCatalog.chapterAt(1189))
    }

    @Test
    fun nextAndPreviousChapter_crossBookBoundaries() {
        assertEquals(1 to 2, BibleCatalog.nextChapter(1, 1))
        assertEquals(2 to 1, BibleCatalog.nextChapter(1, 50))
        assertEquals(1 to 50, BibleCatalog.previousChapter(2, 1))
        assertNull(BibleCatalog.previousChapter(1, 1))
        assertNull(BibleCatalog.nextChapter(66, 22))
        assertEquals(66 to 22, BibleCatalog.nextChapter(66, 21))
    }

    @Test
    fun psalmIsInOldTestamentAndMatthewStartsNew() {
        assertEquals("诗篇", BibleCatalog.byId.getValue(19).zh)
        assertTrue(!BibleCatalog.byId.getValue(39).isNewTestament) // 玛拉基书
        assertEquals("马太福音", BibleCatalog.byId.getValue(40).zh)
        assertTrue(BibleCatalog.byId.getValue(40).isNewTestament)
    }

    @Test
    fun globalChapterIndex_isInverseOfChapterAt() {
        for (book in BibleCatalog.books) {
            for (chapter in 1..book.chapterCount) {
                val index = BibleCatalog.globalChapterIndex(book.id, chapter)
                assertEquals(book.id to chapter, BibleCatalog.chapterAt(index))
            }
        }
    }
}
