package com.wenbo.biblereading.domain

import com.wenbo.biblereading.data.LanguageMode
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.data.db.VerseGroupEntity
import java.time.LocalDate

/** 笔记与经文的文本格式化纯函数。 */
object NotesFormat {

    /** 按显示语言模式挑出笔记要展示的经文引用；对照模式中文在前、英文在后。 */
    fun quote(note: NoteEntity, mode: LanguageMode): String = when (mode) {
        LanguageMode.EN -> note.quoteEn.ifBlank { note.quoteZh }
        LanguageMode.ZH -> note.quoteZh.ifBlank { note.quoteEn }
        LanguageMode.BOTH -> listOf(note.quoteZh, note.quoteEn)
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    /** 复制所选经文的文本：首行出处，其后按显示模式排列中英文。 */
    fun copyText(
        bookId: Int,
        chapter: Int,
        groups: List<VerseGroupEntity>,
        mode: LanguageMode,
    ): String {
        if (groups.isEmpty()) return ""
        val start = groups.first().verseStart
        val end = groups.last().verseEnd
        val sb = StringBuilder(Reference.noteReference(bookId, chapter, start, end))
        for (g in groups) {
            if (mode != LanguageMode.EN && g.zh.isNotEmpty()) {
                sb.append('\n').append(g.zh)
            }
            if (mode != LanguageMode.ZH && g.en.isNotEmpty()) {
                sb.append('\n').append(g.en)
            }
        }
        return sb.toString()
    }

    /** 单条感悟分享文本：出处 + 经文摘录 + 感悟正文。 */
    fun shareText(note: NoteEntity, exportedOn: LocalDate, mode: LanguageMode = LanguageMode.BOTH): String {
        val sb = StringBuilder()
        sb.append(Reference.noteReference(note.bookId, note.chapter, note.verseStart, note.verseEnd)).append('\n')
        val quote = quote(note, mode)
        if (quote.isNotBlank()) sb.append(quote).append('\n')
        sb.append('\n').append(note.content.trim()).append("\n\n—— 每日读经 · ").append(exportedOn).append('\n')
        return sb.toString()
    }

    /** 导出全部感悟为 Markdown 文本。 */
    fun exportMarkdown(notes: List<NoteEntity>, exportedOn: LocalDate): String {
        val sb = StringBuilder()
        sb.append("# 读经感悟\n\n")
        sb.append("导出日期：").append(exportedOn).append("\n\n")
        if (notes.isEmpty()) {
            sb.append("（暂无感悟）\n")
            return sb.toString()
        }
        for (n in notes) {
            sb.append("## ")
                .append(Reference.noteReference(n.bookId, n.chapter, n.verseStart, n.verseEnd))
                .append("\n\n")
            if (n.quoteZh.isNotBlank()) {
                sb.append("> ").append(n.quoteZh.replace("\n", " ")).append("\n")
            }
            if (n.quoteEn.isNotBlank()) {
                sb.append("> *").append(n.quoteEn.replace("\n", " ")).append("*\n")
            }
            if (n.quoteZh.isNotBlank() || n.quoteEn.isNotBlank()) sb.append("\n")
            sb.append(n.content.trim()).append("\n\n")
        }
        return sb.toString().trimEnd() + "\n"
    }
}
