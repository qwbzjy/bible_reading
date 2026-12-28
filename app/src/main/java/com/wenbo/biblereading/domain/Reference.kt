package com.wenbo.biblereading.domain

/** 经文章节显示与引用相关的纯函数。 */
object Reference {

    /** 诗篇用「篇」，其余用「章」。 */
    fun chapterUnit(bookId: Int): String = if (bookId == 19) "篇" else "章"

    /** "创世记 第 1 章" / "诗篇 第 23 篇" */
    fun chapterTitle(bookId: Int, chapter: Int): String {
        val book = BibleCatalog.byId[bookId] ?: return ""
        return "${book.zh} 第 $chapter ${chapterUnit(bookId)}"
    }

    /**
     * 笔记引用：
     *  - 整章：[verseStart] == 0 → "创世记 第 1 章"
     *  - 单节 → "创世记 1:1"
     *  - 多节 → "创世记 1:1-3"
     */
    fun noteReference(bookId: Int, chapter: Int, verseStart: Int, verseEnd: Int): String {
        val book = BibleCatalog.byId[bookId] ?: return ""
        return when {
            verseStart <= 0 -> chapterTitle(bookId, chapter)
            verseStart == verseEnd -> "${book.zh} $chapter:$verseStart"
            else -> "${book.zh} $chapter:$verseStart-$verseEnd"
        }
    }

    /** 节号标签："3" 或 "20-21"。 */
    fun verseLabel(verseStart: Int, verseEnd: Int): String =
        if (verseStart == verseEnd) verseStart.toString() else "$verseStart-$verseEnd"

    /** 当前选中经节的范围描述（不含书卷名）："1:3" / "1:1-3"。 */
    fun selectionSpan(chapter: Int, verseStart: Int, verseEnd: Int): String =
        if (verseStart == verseEnd) "$chapter:$verseStart" else "$chapter:$verseStart-$verseEnd"
}
