package com.wenbo.biblereading.domain

/**
 * 书卷元数据。由 tools/generate_bible_data.py 生成，请勿手改。
 */
data class BookInfo(
    val id: Int,
    val zh: String,
    val en: String,
    val zhShort: String,
    val enShort: String,
    val isNewTestament: Boolean,
    val chapterCount: Int,
)

object BibleCatalog {
    val books: List<BookInfo> = listOf(
        BookInfo(1, "创世记", "Genesis", "创", "Gen", false, 50),
        BookInfo(2, "出埃及记", "Exodus", "出", "Exod", false, 40),
        BookInfo(3, "利未记", "Leviticus", "利", "Lev", false, 27),
        BookInfo(4, "民数记", "Numbers", "民", "Num", false, 36),
        BookInfo(5, "申命记", "Deuteronomy", "申", "Deut", false, 34),
        BookInfo(6, "约书亚记", "Joshua", "书", "Josh", false, 24),
        BookInfo(7, "士师记", "Judges", "士", "Judg", false, 21),
        BookInfo(8, "路得记", "Ruth", "得", "Ruth", false, 4),
        BookInfo(9, "撒母耳记上", "1 Samuel", "撒上", "1Sam", false, 31),
        BookInfo(10, "撒母耳记下", "2 Samuel", "撒下", "2Sam", false, 24),
        BookInfo(11, "列王纪上", "1 Kings", "王上", "1Kgs", false, 22),
        BookInfo(12, "列王纪下", "2 Kings", "王下", "2Kgs", false, 25),
        BookInfo(13, "历代志上", "1 Chronicles", "代上", "1Chr", false, 29),
        BookInfo(14, "历代志下", "2 Chronicles", "代下", "2Chr", false, 36),
        BookInfo(15, "以斯拉记", "Ezra", "拉", "Ezra", false, 10),
        BookInfo(16, "尼希米记", "Nehemiah", "尼", "Neh", false, 13),
        BookInfo(17, "以斯帖记", "Esther", "斯", "Esth", false, 10),
        BookInfo(18, "约伯记", "Job", "伯", "Job", false, 42),
        BookInfo(19, "诗篇", "Psalms", "诗", "Ps", false, 150),
        BookInfo(20, "箴言", "Proverbs", "箴", "Prov", false, 31),
        BookInfo(21, "传道书", "Ecclesiastes", "传", "Eccl", false, 12),
        BookInfo(22, "雅歌", "Song of Solomon", "歌", "Song", false, 8),
        BookInfo(23, "以赛亚书", "Isaiah", "赛", "Isa", false, 66),
        BookInfo(24, "耶利米书", "Jeremiah", "耶", "Jer", false, 52),
        BookInfo(25, "耶利米哀歌", "Lamentations", "哀", "Lam", false, 5),
        BookInfo(26, "以西结书", "Ezekiel", "结", "Ezek", false, 48),
        BookInfo(27, "但以理书", "Daniel", "但", "Dan", false, 12),
        BookInfo(28, "何西阿书", "Hosea", "何", "Hos", false, 14),
        BookInfo(29, "约珥书", "Joel", "珥", "Joel", false, 3),
        BookInfo(30, "阿摩司书", "Amos", "摩", "Amos", false, 9),
        BookInfo(31, "俄巴底亚书", "Obadiah", "俄", "Obad", false, 1),
        BookInfo(32, "约拿书", "Jonah", "拿", "Jonah", false, 4),
        BookInfo(33, "弥迦书", "Micah", "弥", "Mic", false, 7),
        BookInfo(34, "那鸿书", "Nahum", "鸿", "Nah", false, 3),
        BookInfo(35, "哈巴谷书", "Habakkuk", "哈", "Hab", false, 3),
        BookInfo(36, "西番雅书", "Zephaniah", "番", "Zeph", false, 3),
        BookInfo(37, "哈该书", "Haggai", "该", "Hag", false, 2),
        BookInfo(38, "撒迦利亚书", "Zechariah", "亚", "Zech", false, 14),
        BookInfo(39, "玛拉基书", "Malachi", "玛", "Mal", false, 4),
        BookInfo(40, "马太福音", "Matthew", "太", "Matt", true, 28),
        BookInfo(41, "马可福音", "Mark", "可", "Mark", true, 16),
        BookInfo(42, "路加福音", "Luke", "路", "Luke", true, 24),
        BookInfo(43, "约翰福音", "John", "约", "John", true, 21),
        BookInfo(44, "使徒行传", "Acts", "徒", "Acts", true, 28),
        BookInfo(45, "罗马书", "Romans", "罗", "Rom", true, 16),
        BookInfo(46, "哥林多前书", "1 Corinthians", "林前", "1Cor", true, 16),
        BookInfo(47, "哥林多后书", "2 Corinthians", "林后", "2Cor", true, 13),
        BookInfo(48, "加拉太书", "Galatians", "加", "Gal", true, 6),
        BookInfo(49, "以弗所书", "Ephesians", "弗", "Eph", true, 6),
        BookInfo(50, "腓立比书", "Philippians", "腓", "Phil", true, 4),
        BookInfo(51, "歌罗西书", "Colossians", "西", "Col", true, 4),
        BookInfo(52, "帖撒罗尼迦前书", "1 Thessalonians", "帖前", "1Thess", true, 5),
        BookInfo(53, "帖撒罗尼迦后书", "2 Thessalonians", "帖后", "2Thess", true, 3),
        BookInfo(54, "提摩太前书", "1 Timothy", "提前", "1Tim", true, 6),
        BookInfo(55, "提摩太后书", "2 Timothy", "提后", "2Tim", true, 4),
        BookInfo(56, "提多书", "Titus", "多", "Titus", true, 3),
        BookInfo(57, "腓利门书", "Philemon", "门", "Phlm", true, 1),
        BookInfo(58, "希伯来书", "Hebrews", "来", "Heb", true, 13),
        BookInfo(59, "雅各书", "James", "雅", "Jas", true, 5),
        BookInfo(60, "彼得前书", "1 Peter", "彼前", "1Pet", true, 5),
        BookInfo(61, "彼得后书", "2 Peter", "彼后", "2Pet", true, 3),
        BookInfo(62, "约翰一书", "1 John", "约一", "1John", true, 5),
        BookInfo(63, "约翰二书", "2 John", "约二", "2John", true, 1),
        BookInfo(64, "约翰三书", "3 John", "约三", "3John", true, 1),
        BookInfo(65, "犹大书", "Jude", "犹", "Jude", true, 1),
        BookInfo(66, "启示录", "Revelation", "启", "Rev", true, 22),
    )

    val byId: Map<Int, BookInfo> = books.associateBy { it.id }

    val totalChapters: Int = books.sumOf { it.chapterCount }

    /** 每卷书第一章在全本圣经中的全局章序号（0-based）。 */
    private val chapterOffsets: IntArray = IntArray(books.size) { i ->
        var sum = 0
        for (j in 0 until i) sum += books[j].chapterCount
        sum
    }

    /** (书卷 id, 章号从 1 起) -> 全局章序号（0-based）。 */
    fun globalChapterIndex(bookId: Int, chapter: Int): Int {
        require(bookId in 1..books.size) { "未知书卷: $bookId" }
        val book = books[bookId - 1]
        require(chapter in 1..book.chapterCount) { "章号越界: $bookId:$chapter" }
        return chapterOffsets[bookId - 1] + chapter - 1
    }

    /** 全局章序号 -> (书卷 id, 章号)。 */
    fun chapterAt(globalIndex: Int): Pair<Int, Int>? {
        if (globalIndex !in 0 until totalChapters) return null
        var lo = 0
        var hi = books.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (chapterOffsets[mid] <= globalIndex) lo = mid else hi = mid - 1
        }
        return (lo + 1) to (globalIndex - chapterOffsets[lo] + 1)
    }

    /** 下一章；已是最后一章时返回 null。 */
    fun nextChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
        val g = globalChapterIndex(bookId, chapter) + 1
        return if (g < totalChapters) chapterAt(g) else null
    }

    /** 上一章；已是第一章时返回 null。 */
    fun previousChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {
        val g = globalChapterIndex(bookId, chapter) - 1
        return if (g >= 0) chapterAt(g) else null
    }
}
