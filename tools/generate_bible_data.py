#!/usr/bin/env python3
"""
从公有领域数据源生成 App 内置经文数据。

数据源：
  - 中文：和合本（简体，神版）USFM，eBible.org  cmn-cu89s_usfm.zip（Public Domain）
  - 英文：King James Version (KJV)，github.com/thiagobodruk/bible en_kjv.json（Public Domain）

输出：
  - app/src/main/assets/bible.json
      1189 章，按正典顺序排列。每章：
        intro   —— 章前小标题 / 诗篇题注（仅和合本有，可为空）
        groups  —— 对齐后的经节组 [a, b, zh, en]
                    a/b 为节号范围（和合本存在合并节，如 20-21），
                    少数 KJV 独有的节（和合本未收录）仅有 en，
                    和合本独有的节（如 3 John 1:15、Rev 12:18）仅有 zh。
  - app/src/main/java/com/wenbo/biblereading/domain/BibleCatalog.kt
      66 卷书元数据（中英文名、简称、新旧约、章数）。

用法：
  python3 tools/generate_bible_data.py [--src 缓存目录]
"""
import argparse
import json
import os
import re
import shutil
import sys
import tempfile
import urllib.request
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSET_OUT = os.path.join(ROOT, "app/src/main/assets/bible.json")
CATALOG_OUT = os.path.join(ROOT, "app/src/main/java/com/wenbo/biblereading/domain/BibleCatalog.kt")

CUV_ZIP_URL = "https://ebible.org/Scriptures/cmn-cu89s_usfm.zip"
KJV_JSON_URL = "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_kjv.json"

# 正典顺序的 66 卷：id, 中文名, 英文名, 中文简称, 英文简称, 是否新约, USFM 代号
BOOKS = [
    (1, "创世记", "Genesis", "创", "Gen", False, "GEN"),
    (2, "出埃及记", "Exodus", "出", "Exod", False, "EXO"),
    (3, "利未记", "Leviticus", "利", "Lev", False, "LEV"),
    (4, "民数记", "Numbers", "民", "Num", False, "NUM"),
    (5, "申命记", "Deuteronomy", "申", "Deut", False, "DEU"),
    (6, "约书亚记", "Joshua", "书", "Josh", False, "JOS"),
    (7, "士师记", "Judges", "士", "Judg", False, "JDG"),
    (8, "路得记", "Ruth", "得", "Ruth", False, "RUT"),
    (9, "撒母耳记上", "1 Samuel", "撒上", "1Sam", False, "1SA"),
    (10, "撒母耳记下", "2 Samuel", "撒下", "2Sam", False, "2SA"),
    (11, "列王纪上", "1 Kings", "王上", "1Kgs", False, "1KI"),
    (12, "列王纪下", "2 Kings", "王下", "2Kgs", False, "2KI"),
    (13, "历代志上", "1 Chronicles", "代上", "1Chr", False, "1CH"),
    (14, "历代志下", "2 Chronicles", "代下", "2Chr", False, "2CH"),
    (15, "以斯拉记", "Ezra", "拉", "Ezra", False, "EZR"),
    (16, "尼希米记", "Nehemiah", "尼", "Neh", False, "NEH"),
    (17, "以斯帖记", "Esther", "斯", "Esth", False, "EST"),
    (18, "约伯记", "Job", "伯", "Job", False, "JOB"),
    (19, "诗篇", "Psalms", "诗", "Ps", False, "PSA"),
    (20, "箴言", "Proverbs", "箴", "Prov", False, "PRO"),
    (21, "传道书", "Ecclesiastes", "传", "Eccl", False, "ECC"),
    (22, "雅歌", "Song of Solomon", "歌", "Song", False, "SNG"),
    (23, "以赛亚书", "Isaiah", "赛", "Isa", False, "ISA"),
    (24, "耶利米书", "Jeremiah", "耶", "Jer", False, "JER"),
    (25, "耶利米哀歌", "Lamentations", "哀", "Lam", False, "LAM"),
    (26, "以西结书", "Ezekiel", "结", "Ezek", False, "EZK"),
    (27, "但以理书", "Daniel", "但", "Dan", False, "DAN"),
    (28, "何西阿书", "Hosea", "何", "Hos", False, "HOS"),
    (29, "约珥书", "Joel", "珥", "Joel", False, "JOL"),
    (30, "阿摩司书", "Amos", "摩", "Amos", False, "AMO"),
    (31, "俄巴底亚书", "Obadiah", "俄", "Obad", False, "OBA"),
    (32, "约拿书", "Jonah", "拿", "Jonah", False, "JON"),
    (33, "弥迦书", "Micah", "弥", "Mic", False, "MIC"),
    (34, "那鸿书", "Nahum", "鸿", "Nah", False, "NAM"),
    (35, "哈巴谷书", "Habakkuk", "哈", "Hab", False, "HAB"),
    (36, "西番雅书", "Zephaniah", "番", "Zeph", False, "ZEP"),
    (37, "哈该书", "Haggai", "该", "Hag", False, "HAG"),
    (38, "撒迦利亚书", "Zechariah", "亚", "Zech", False, "ZEC"),
    (39, "玛拉基书", "Malachi", "玛", "Mal", False, "MAL"),
    (40, "马太福音", "Matthew", "太", "Matt", True, "MAT"),
    (41, "马可福音", "Mark", "可", "Mark", True, "MRK"),
    (42, "路加福音", "Luke", "路", "Luke", True, "LUK"),
    (43, "约翰福音", "John", "约", "John", True, "JHN"),
    (44, "使徒行传", "Acts", "徒", "Acts", True, "ACT"),
    (45, "罗马书", "Romans", "罗", "Rom", True, "ROM"),
    (46, "哥林多前书", "1 Corinthians", "林前", "1Cor", True, "1CO"),
    (47, "哥林多后书", "2 Corinthians", "林后", "2Cor", True, "2CO"),
    (48, "加拉太书", "Galatians", "加", "Gal", True, "GAL"),
    (49, "以弗所书", "Ephesians", "弗", "Eph", True, "EPH"),
    (50, "腓立比书", "Philippians", "腓", "Phil", True, "PHP"),
    (51, "歌罗西书", "Colossians", "西", "Col", True, "COL"),
    (52, "帖撒罗尼迦前书", "1 Thessalonians", "帖前", "1Thess", True, "1TH"),
    (53, "帖撒罗尼迦后书", "2 Thessalonians", "帖后", "2Thess", True, "2TH"),
    (54, "提摩太前书", "1 Timothy", "提前", "1Tim", True, "1TI"),
    (55, "提摩太后书", "2 Timothy", "提后", "2Tim", True, "2TI"),
    (56, "提多书", "Titus", "多", "Titus", True, "TIT"),
    (57, "腓利门书", "Philemon", "门", "Phlm", True, "PHM"),
    (58, "希伯来书", "Hebrews", "来", "Heb", True, "HEB"),
    (59, "雅各书", "James", "雅", "Jas", True, "JAS"),
    (60, "彼得前书", "1 Peter", "彼前", "1Pet", True, "1PE"),
    (61, "彼得后书", "2 Peter", "彼后", "2Pet", True, "2PE"),
    (62, "约翰一书", "1 John", "约一", "1John", True, "1JN"),
    (63, "约翰二书", "2 John", "约二", "2John", True, "2JN"),
    (64, "约翰三书", "3 John", "约三", "3John", True, "3JN"),
    (65, "犹大书", "Jude", "犹", "Jude", True, "JUD"),
    (66, "启示录", "Revelation", "启", "Rev", True, "REV"),
]


def download(url: str, dest: str) -> None:
    if os.path.exists(dest) and os.path.getsize(dest) > 0:
        return
    print(f"下载 {url} ...")
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "bible-reading-data-builder/1.0"})
    with urllib.request.urlopen(req, timeout=120) as r, open(dest, "wb") as f:
        shutil.copyfileobj(r, f)


def clean_inline(s: str) -> str:
    """去掉行内标记（保留文字）：\\pn 专名、\\add 补充字、\\qs 细拉、\\wj 等。"""
    s = re.sub(r"\\\+?(?:pn|add|qs|wj|nd|bk|it|bd|sc|tl|sls|no|ord)\*?", "", s)
    # 兜底：去掉任何残留的行内标记
    s = re.sub(r"\\\+?[a-z0-9]+\*?", "", s)
    return s


def normalize_text(s: str) -> str:
    s = clean_inline(s)
    s = s.replace("\r", "")
    # 行首尾空白去掉
    lines = [ln.strip() for ln in s.split("\n")]
    lines = [ln for ln in lines if ln != ""]
    # 行内多余空格合并（保留全角空格　）
    lines = [re.sub(r"[ \t]{2,}", " ", ln) for ln in lines]
    return "\n".join(lines).strip()


def parse_cuv_usfm(text: str):
    """解析和合本 USFM，返回 [(intro, [(a, b, zh), ...]), ...] 按章。"""
    # 1) 先去脚注 \f ... \f* 与交叉引用 \x ... \x*
    text = re.sub(r"\\f\b.*?\\f\*", "", text, flags=re.S)
    text = re.sub(r"\\x\b.*?\\x\*", "", text, flags=re.S)

    chapters = []
    cur_ch = None
    cur_unit = None          # [a, b, [parts]]
    intro_parts = []         # 章前文字（\ms1 卷标、\d 题注）
    pending_label = None     # \sp 说话人标签，归属下一节

    def finish_unit():
        nonlocal cur_unit
        if cur_unit is not None and cur_ch is not None:
            cur_ch["units"].append(cur_unit)
        cur_unit = None

    for raw_line in text.split("\n"):
        line = raw_line.rstrip("\r")
        m = re.match(r"^\\([a-z0-9]+)\*?[ \t]?(.*)$", line)
        if not m:
            # 无标记的续行
            if cur_unit is not None:
                cur_unit[2].append(line)
            elif cur_ch is not None:
                intro_parts.append(line)
            continue
        marker, rest = m.group(1), m.group(2)
        if marker == "c":
            finish_unit()
            cur_ch = {"chapter": int(rest.strip().split()[0]), "units": [], "intro": []}
            chapters.append(cur_ch)
            intro_parts = cur_ch["intro"]
            pending_label = None
        elif marker == "v":
            finish_unit()
            mm = re.match(r"^(\d+)(?:-(\d+))?\s?(.*)$", rest)
            if not mm:
                raise ValueError(f"无法解析的节标记: {line!r}")
            a = int(mm.group(1))
            b = int(mm.group(2) or a)
            body = mm.group(3)
            parts = []
            if pending_label:
                parts.append(pending_label + "\n")
                pending_label = None
            parts.append(body)
            cur_unit = [a, b, parts]
        elif marker == "sp":
            pending_label = rest.strip()
        elif marker == "d":
            if cur_ch is not None:
                intro_parts.append(rest)
        elif marker == "ms1":
            if cur_ch is not None:
                intro_parts.append(re.sub(r"\s+", "", rest))
        elif marker in ("q1", "q2", "q3", "q4", "qm1", "qm2", "li1", "li2", "li3"):
            if cur_unit is not None:
                cur_unit[2].append("\n")
                cur_unit[2].append(rest)
        elif marker in ("p", "m", "mi", "nb", "pc", "pm"):
            if cur_unit is not None and rest.strip():
                cur_unit[2].append(rest)
        elif marker in ("b", "s1", "s2", "s3", "r", "id", "ide", "h", "toc1", "toc2", "toc3",
                        "mt1", "mt2", "mt3", "rem", "sts1", "usfm"):
            pass  # 空行 / 小标题 / 交叉引用行，不进入正文
        else:
            # 未知行内标记：保留文字
            if cur_unit is not None:
                cur_unit[2].append(rest)
    finish_unit()

    result = []
    for ch in chapters:
        units = []
        for a, b, parts in ch["units"]:
            txt = normalize_text("".join(parts))
            units.append((a, b, txt))
        intro = normalize_text("\n".join(ch["intro"]))
        result.append((intro, units))
    return result


def build_groups(units, kjv_verses):
    """把和合本节组 [a, b, zh] 与 KJV 按节号对齐，生成 [{a, b, zh?, en?}]。"""
    n = len(kjv_verses)
    covered = [False] * (n + 1)
    groups = []
    next_en = 1  # 下一个尚未被消费的 KJV 节号

    def flush_en_only(upto):
        nonlocal next_en
        while next_en <= upto and next_en <= n:
            if not covered[next_en]:
                groups.append({"a": next_en, "b": next_en, "en": kjv_verses[next_en - 1]})
            next_en += 1

    for a, b, zh in units:
        flush_en_only(a - 1)
        ens = []
        for v in range(a, b + 1):
            if 1 <= v <= n and not covered[v]:
                covered[v] = True
                ens.append(kjv_verses[v - 1])
        g = {"a": a, "b": b, "zh": zh}
        if ens:
            g["en"] = " ".join(ens)
        groups.append(g)
        if b >= next_en:
            next_en = b + 1
    flush_en_only(n)
    return groups


def load_sources(src_dir: str):
    zip_path = os.path.join(src_dir, "cmn-cu89s_usfm.zip")
    kjv_path = os.path.join(src_dir, "en_kjv.json")
    usfm_dir = os.path.join(src_dir, "cu89s")
    download(CUV_ZIP_URL, zip_path)
    download(KJV_JSON_URL, kjv_path)
    if not os.path.isdir(usfm_dir) or not any(f.endswith(".usfm") for f in os.listdir(usfm_dir)):
        os.makedirs(usfm_dir, exist_ok=True)
        with zipfile.ZipFile(zip_path) as z:
            for name in z.namelist():
                if name.lower().endswith(".usfm"):
                    with z.open(name) as src, open(os.path.join(usfm_dir, os.path.basename(name)), "wb") as dst:
                        shutil.copyfileobj(src, dst)
    return usfm_dir, json.load(open(kjv_path, encoding="utf-8"))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--src", default=os.path.join(tempfile.gettempdir(), "bible_reading_src"),
                    help="数据源缓存目录（默认系统临时目录）")
    args = ap.parse_args()

    usfm_dir, kjv = load_sources(args.src)
    assert len(kjv) == 66, f"KJV 书卷数异常: {len(kjv)}"

    chapters_out = []
    book_chapter_counts = []
    total_zh = total_en = total_groups = 0

    for idx, (bid, zh, en, zh_short, en_short, is_nt, usfm_code) in enumerate(BOOKS):
        # 找到对应的 USFM 文件（形如 02-GENcmn-cu89s.usfm）
        matches = [f for f in os.listdir(usfm_dir) if f.endswith(".usfm") and f.split("-")[1][:3].upper() == usfm_code]
        assert len(matches) == 1, f"找不到 {usfm_code} 的 USFM 文件: {matches}"
        cuv = parse_cuv_usfm(open(os.path.join(usfm_dir, matches[0]), encoding="utf-8").read())
        kb = kjv[idx]
        assert len(cuv) == len(kb["chapters"]), f"{zh} 章数不一致: CUV {len(cuv)} vs KJV {len(kb['chapters'])}"
        book_chapter_counts.append(len(cuv))

        for ci, ((intro, units), kjv_raw) in enumerate(zip(cuv, kb["chapters"])):
            kjv_verses = [re.sub(r"\s+", " ", v).strip() for v in kjv_raw]
            groups = build_groups(units, kjv_verses)
            for g in groups:
                total_groups += 1
                if g.get("zh"):
                    total_zh += 1
                if g.get("en"):
                    total_en += 1
                assert g.get("zh") or g.get("en"), f"空节组: {zh} {ci + 1}:{g}"
            ch = {"groups": groups}
            if intro:
                ch = {"intro": intro, **ch}
            chapters_out.append(ch)

    assert len(chapters_out) == 1189, f"总章数异常: {len(chapters_out)}"

    os.makedirs(os.path.dirname(ASSET_OUT), exist_ok=True)
    with open(ASSET_OUT, "w", encoding="utf-8") as f:
        json.dump({"version": 1, "chapters": chapters_out}, f, ensure_ascii=False, separators=(",", ":"))
    size_mb = os.path.getsize(ASSET_OUT) / 1024 / 1024
    print(f"已生成 {os.path.relpath(ASSET_OUT, ROOT)}: {size_mb:.2f} MB, 章 {len(chapters_out)}, "
          f"节组 {total_groups}（含中文 {total_zh} / 英文 {total_en}）")

    # 生成 BibleCatalog.kt
    lines = []
    lines.append("package com.wenbo.biblereading.domain")
    lines.append("")
    lines.append("/**")
    lines.append(" * 书卷元数据。由 tools/generate_bible_data.py 生成，请勿手改。")
    lines.append(" */")
    lines.append("data class BookInfo(")
    lines.append("    val id: Int,")
    lines.append("    val zh: String,")
    lines.append("    val en: String,")
    lines.append("    val zhShort: String,")
    lines.append("    val enShort: String,")
    lines.append("    val isNewTestament: Boolean,")
    lines.append("    val chapterCount: Int,")
    lines.append(")")
    lines.append("")
    lines.append("object BibleCatalog {")
    lines.append("    val books: List<BookInfo> = listOf(")
    for (bid, zh, en, zh_short, en_short, is_nt, _), cc in zip(BOOKS, book_chapter_counts):
        lines.append(
            f'        BookInfo({bid}, "{zh}", "{en}", "{zh_short}", "{en_short}", '
            f'{"true" if is_nt else "false"}, {cc}),'
        )
    lines.append("    )")
    lines.append("")
    lines.append("    val byId: Map<Int, BookInfo> = books.associateBy { it.id }")
    lines.append("")
    lines.append("    val totalChapters: Int = books.sumOf { it.chapterCount }")
    lines.append("")
    lines.append("    /** 每卷书第一章在全本圣经中的全局章序号（0-based）。 */")
    lines.append("    private val chapterOffsets: IntArray = IntArray(books.size) { i ->")
    lines.append("        var sum = 0")
    lines.append("        for (j in 0 until i) sum += books[j].chapterCount")
    lines.append("        sum")
    lines.append("    }")
    lines.append("")
    lines.append("    /** (书卷 id, 章号从 1 起) -> 全局章序号（0-based）。 */")
    lines.append("    fun globalChapterIndex(bookId: Int, chapter: Int): Int {")
    lines.append("        require(bookId in 1..books.size) { \"未知书卷: $bookId\" }")
    lines.append("        val book = books[bookId - 1]")
    lines.append("        require(chapter in 1..book.chapterCount) { \"章号越界: $bookId:$chapter\" }")
    lines.append("        return chapterOffsets[bookId - 1] + chapter - 1")
    lines.append("    }")
    lines.append("")
    lines.append("    /** 全局章序号 -> (书卷 id, 章号)。 */")
    lines.append("    fun chapterAt(globalIndex: Int): Pair<Int, Int> {")
    lines.append("        require(globalIndex in 0 until totalChapters) { \"全局章序号越界: $globalIndex\" }")
    lines.append("        var lo = 0")
    lines.append("        var hi = books.size - 1")
    lines.append("        while (lo < hi) {")
    lines.append("            val mid = (lo + hi + 1) / 2")
    lines.append("            if (chapterOffsets[mid] <= globalIndex) lo = mid else hi = mid - 1")
    lines.append("        }")
    lines.append("        return (lo + 1) to (globalIndex - chapterOffsets[lo] + 1)")
    lines.append("    }")
    lines.append("")
    lines.append("    /** 下一章；已是最后一章时返回 null。 */")
    lines.append("    fun nextChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {")
    lines.append("        val g = globalChapterIndex(bookId, chapter) + 1")
    lines.append("        return if (g < totalChapters) chapterAt(g) else null")
    lines.append("    }")
    lines.append("")
    lines.append("    /** 上一章；已是第一章时返回 null。 */")
    lines.append("    fun previousChapter(bookId: Int, chapter: Int): Pair<Int, Int>? {")
    lines.append("        val g = globalChapterIndex(bookId, chapter) - 1")
    lines.append("        return if (g >= 0) chapterAt(g) else null")
    lines.append("    }")
    lines.append("}")
    os.makedirs(os.path.dirname(CATALOG_OUT), exist_ok=True)
    with open(CATALOG_OUT, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print(f"已生成 {os.path.relpath(CATALOG_OUT, ROOT)}")


if __name__ == "__main__":
    main()
