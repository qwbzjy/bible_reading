package com.wenbo.biblereading.ui.feature.read

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wenbo.biblereading.data.LanguageMode
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.data.db.VerseGroupEntity
import com.wenbo.biblereading.di.AppContainer
import com.wenbo.biblereading.domain.BibleCatalog
import com.wenbo.biblereading.domain.NotesFormat
import com.wenbo.biblereading.domain.Reference
import com.wenbo.biblereading.ui.components.NoteDraft
import com.wenbo.biblereading.ui.components.NoteEditorSheet
import com.wenbo.biblereading.ui.components.NoteListSheet
import com.wenbo.biblereading.ui.formatPercent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 操作条出现后忽略点击的时长（毫秒）。 */
private const val SELECTION_GUARD_MS = 320L

private data class NoteListRequest(
    val reference: String,
    val notes: List<NoteEntity>,
    val newDraft: NoteDraft,
)

@Composable
fun ReadScreen(container: AppContainer, modifier: Modifier = Modifier) {
    val vm: ReadViewModel = viewModel { ReadViewModel(container.readingRepository) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    // 选中后短暂忽略操作条上的点击：按钮出现瞬间屏幕还在闪烁，容易误触（如误扩选经文）
    var barReadyAt by remember { mutableLongStateOf(0L) }
    var pendingUndo by remember { mutableStateOf(false) }
    val guard: () -> Boolean = {
        if (SystemClock.uptimeMillis() < barReadyAt) {
            pendingUndo = true
            false
        } else {
            true
        }
    }
    val selectionVisible = state.selection != null && state.groups.isNotEmpty()
    LaunchedEffect(state.selection) {
        val sel = state.selection
        if (sel != null) {
            barReadyAt = SystemClock.uptimeMillis() + SELECTION_GUARD_MS
            pendingUndo = false
        } else if (pendingUndo) {
            pendingUndo = false
            val restore = vm.dismissedSelection.value
            if (restore != null) vm.restoreSelection(restore)
        }
    }
    var pickerOpen by remember { mutableStateOf(false) }
    var editorDraft by remember { mutableStateOf<NoteDraft?>(null) }
    var listRequest by remember { mutableStateOf<NoteListRequest?>(null) }
    // 列表弹层收起后再打开编辑弹层，避免两个 ModalBottomSheet 同时显示导致闪屏
    var pendingDraft by remember { mutableStateOf<NoteDraft?>(null) }
    val openEditor: (NoteDraft) -> Unit = { draft ->
        listRequest = null
        pendingDraft = draft
    }
    LaunchedEffect(pendingDraft) {
        pendingDraft?.let {
            delay(320)
            editorDraft = it
            pendingDraft = null
        }
    }

    // 切章后回到顶部
    LaunchedEffect(state.bookId, state.chapter, state.loading) {
        if (!state.loading) listState.scrollToItem(0)
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ReadTopBar(
                state = state,
                onOpenPicker = { pickerOpen = true },
                onChapterNote = {
                    editorDraft = NoteDraft(
                        bookId = state.bookId,
                        chapter = state.chapter,
                        verseStart = 0,
                        verseEnd = 0,
                        quoteZh = "",
                        quoteEn = "",
                        existing = null,
                    )
                },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = state.selection != null && !state.loading,
                enter = slideInVertically { it / 2 },
                exit = fadeOut(animationSpec = tween(90)) + slideOutVertically { it / 2 },
            ) {
                // 退出动画期间 range 仍取最后一次非空选中，避免按钮在动画结束前被移除
                val remembered = remember { mutableStateOf(state.selection) }
                if (state.selection != null) remembered.value = state.selection
                val range = remembered.value
                if (range != null) {
                    SelectionBar(
                        state = state,
                        range = range,
                        onReady = guard,
                        onClose = vm::clearSelection,
                        onCopy = {
                            if (!guard()) return@SelectionBar
                            vm.undoPendingDeselect()
                            val text = NotesFormat.copyText(
                                state.bookId,
                                state.chapter,
                                state.groups.slice(range),
                                state.languageMode,
                            )
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("经文", text))
                            // Android 13+ 系统自带复制确认，不再重复提示
                            if (Build.VERSION.SDK_INT < 33) {
                                scope.launch { snackbarHostState.showSnackbar("已复制经文") }
                            }
                            vm.clearSelection()
                        },
                        onWrite = {
                            if (!guard()) return@SelectionBar
                            vm.undoPendingDeselect()
                            draftFromSelection(state)?.let { openEditor(it) }
                        },
                        onShowNotes = {
                            if (!guard()) return@SelectionBar
                            vm.undoPendingDeselect()
                            draftFromSelection(state)?.let { draft ->
                                listRequest = NoteListRequest(
                                    reference = draft.reference,
                                    notes = state.selectedNotes,
                                    newDraft = draft,
                                )
                            }
                        },
                    )
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                state = listState,
                contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
            ) {
                item(key = "header-${state.bookId}-${state.chapter}") {
                    ChapterHeader(state = state)
                }
                item(key = "divider-${state.bookId}-${state.chapter}") {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )
                }
                if (!state.chapterAvailable) {
                    item(key = "loading-${state.bookId}-${state.chapter}") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "正在整理经文…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                // 整章正文放进同一个系统选择容器：长按任意文字后可拖动手柄，
                // 跨节、跨行连续选择，用系统菜单复制/分享（自由复制）。
                item(key = "body-${state.bookId}-${state.chapter}") {
                    SelectionContainer {
                        Column {
                            state.groups.forEachIndexed { index, group ->
                                VerseRow(
                                    group = group,
                                    selected = state.selection?.contains(index) == true,
                                    hasNote = state.groupHasNote(group),
                                    mode = state.languageMode,
                                    fontScale = state.fontScale,
                                    onClick = { vm.onGroupTap(index) },
                                )
                            }
                        }
                    }
                }
                if (state.chapterAvailable) item(key = "footer") {
                    ChapterFooter(
                        state = state,
                        onPrimary = {
                            if (state.isRead) {
                                vm.goNext()
                            } else {
                                val wasLast = state.nextChapter == null
                                vm.markReadAndContinue()
                                if (wasLast) {
                                    scope.launch { snackbarHostState.showSnackbar("感谢主，你已经读完了整本圣经") }
                                }
                            }
                        },
                        onUnmark = {
                            vm.unmarkRead()
                            scope.launch { snackbarHostState.showSnackbar("已取消本章的已读标记") }
                        },
                        onPrevious = vm::goPrevious,
                        onNext = vm::goNext,
                    )
                }
            }
        }
    }

    if (pickerOpen) {
        ChapterPickerSheet(
            currentBookId = state.bookId,
            currentChapter = state.chapter,
            readKeys = state.readKeys,
            isAvailable = { bookId, chapter -> ReadUiState.key(bookId, chapter) in state.availableKeys },
            onDismiss = { pickerOpen = false },
            onSelect = { bookId, chapter ->
                pickerOpen = false
                vm.openChapter(bookId, chapter)
            },
        )
    }

    editorDraft?.let { draft ->
        NoteEditorSheet(
            draft = draft,
            languageMode = state.languageMode,
            onDismiss = { editorDraft = null },
            onSave = { content ->
                val existing = draft.existing
                if (existing == null) {
                    vm.createNote(
                        draft.bookId, draft.chapter, draft.verseStart, draft.verseEnd,
                        draft.quoteZh, draft.quoteEn, content,
                    )
                } else {
                    vm.updateNote(existing, content)
                }
                editorDraft = null
                vm.clearSelection()
                scope.launch {
                    snackbarHostState.showSnackbar(if (existing == null) "感悟已保存" else "感悟已更新")
                }
            },
            onDelete = { note ->
                vm.deleteNote(note.id)
                editorDraft = null
                vm.clearSelection()
                scope.launch { snackbarHostState.showSnackbar("感悟已删除") }
            },
        )
    }

    listRequest?.let { request ->
        NoteListSheet(
            reference = request.reference,
            notes = request.notes,
            languageMode = state.languageMode,
            onDismiss = { listRequest = null },
            onEdit = { note ->
                openEditor(
                    NoteDraft(
                        bookId = note.bookId,
                        chapter = note.chapter,
                        verseStart = note.verseStart,
                        verseEnd = note.verseEnd,
                        quoteZh = note.quoteZh,
                        quoteEn = note.quoteEn,
                        existing = note,
                    ),
                )
            },
            onAddAnother = { openEditor(request.newDraft) },
        )
    }
}

private fun draftFromSelection(state: ReadUiState): NoteDraft? {
    val range = state.selection ?: return null
    if (state.groups.isEmpty()) return null
    val safe = range.first.coerceIn(state.groups.indices)..range.last.coerceIn(state.groups.indices)
    val groups = state.groups.slice(safe)
    return NoteDraft(
        bookId = state.bookId,
        chapter = state.chapter,
        verseStart = groups.first().verseStart,
        verseEnd = groups.last().verseEnd,
        quoteZh = groups.mapNotNull { it.zh.takeIf(String::isNotEmpty) }.joinToString(" "),
        quoteEn = groups.mapNotNull { it.en.takeIf(String::isNotEmpty) }.joinToString(" "),
        existing = null,
    )
}

@Composable
private fun ReadTopBar(
    state: ReadUiState,
    onOpenPicker: () -> Unit,
    onChapterNote: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !state.loading, onClick = onOpenPicker)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (state.loading) "读经" else state.book.zh,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (!state.loading) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "第 ${state.chapter} ${Reference.chapterUnit(state.bookId)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                contentDescription = "选择章节",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (!state.loading) {
                        Text(
                            text = "${state.book.en.uppercase()} · CHAPTER ${state.chapter}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(onClick = onChapterNote, enabled = !state.loading) {
                Icon(
                    Icons.Outlined.EditNote,
                    contentDescription = "写本章感悟",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChapterHeader(state: ReadUiState) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 12.dp, bottom = 12.dp),
    ) {
        Text(
            text = state.book.zh,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "第 ${state.chapter} ${Reference.chapterUnit(state.bookId)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${state.book.en} ${state.chapter}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isRead) {
                Spacer(Modifier.width(10.dp))
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "已读",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (state.intro.isNotBlank() && state.languageMode != LanguageMode.EN) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.intro,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        lineHeight = 24.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun zhReadingStyle(scale: Float): TextStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = (19f * scale).sp,
    lineHeight = (32f * scale).sp,
    letterSpacing = 0.2.sp,
)

private fun enReadingStyle(scale: Float): TextStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = (15.5f * scale).sp,
    lineHeight = (24.5f * scale).sp,
)

@Composable
private fun VerseRow(
    group: VerseGroupEntity,
    selected: Boolean,
    hasNote: Boolean,
    mode: LanguageMode,
    fontScale: Float,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "verseBg",
    )
    val showZh = mode != LanguageMode.EN && group.zh.isNotEmpty()
    val showEn = mode != LanguageMode.ZH && group.en.isNotEmpty()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        // 节号不参与文字选择，复制时不会带上数字
        DisableSelection {
        Column(
            Modifier
                .width(36.dp)
                .padding(top = (4f * fontScale).dp),
        ) {
            Text(
                text = Reference.verseLabel(group.verseStart, group.verseEnd),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = (12f * fontScale.coerceAtLeast(0.95f)).sp),
                color = if (hasNote) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                fontWeight = if (hasNote) FontWeight.SemiBold else FontWeight.Medium,
            )
            if (hasNote) {
                Box(
                    Modifier
                        .padding(top = 3.dp, start = 1.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary),
                )
            }
        }
        }
        Column(Modifier.weight(1f)) {
            if (showZh) {
                Text(
                    text = group.zh,
                    style = zhReadingStyle(fontScale),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (showEn) {
                Text(
                    text = group.en,
                    style = enReadingStyle(fontScale),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (showZh) (5f * fontScale).dp else 0.dp),
                )
            }
        }
    }
}

@Composable
private fun ChapterFooter(
    state: ReadUiState,
    onPrimary: () -> Unit,
    onUnmark: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val prev = state.previousChapter
    val next = state.nextChapter
    val isLast = next == null
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 28.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(18.dp))
        if (state.isRead) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isLast) "已读完整本圣经" else "本章已读",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onUnmark) {
                    Text("取消标记", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Button(
            onClick = onPrimary,
            enabled = !(state.isRead && isLast),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            if (!state.isRead) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = when {
                    !state.isRead && isLast -> "我已读完，标记已读"
                    !state.isRead -> "我已读完，标记并继续"
                    isLast -> "阿们，已读完全书"
                    else -> "继续下一章"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            )
            if (!isLast) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = prev != null,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(2.dp))
                Text("上一章")
            }
            Spacer(Modifier.width(10.dp))
            OutlinedButton(
                onClick = onNext,
                enabled = next != null,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("下一章")
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        val readCount = state.readKeys.size
        val percent = readCount * 100f / BibleCatalog.totalChapters
        Text(
            text = if (isLast && state.isRead) {
                "全书进度 $readCount / ${BibleCatalog.totalChapters} 章 · ${formatPercent(percent)} · 愿恩典常伴"
            } else {
                "全书进度 $readCount / ${BibleCatalog.totalChapters} 章 · ${formatPercent(percent)}"
            },
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SelectionBar(
    state: ReadUiState,
    range: IntRange,
    onReady: () -> Boolean,
    onClose: () -> Unit,
    onCopy: () -> Unit,
    onWrite: () -> Unit,
    onShowNotes: () -> Unit,
) {
    val groups = state.groups.slice(range)
    val startVerse = groups.first().verseStart
    val endVerse = groups.last().verseEnd
    val reference = "${state.book.zh} ${Reference.selectionSpan(state.chapter, startVerse, endVerse)}"
    // 操作条位于 Scaffold 的 bottomBar：导航栏（手势条）会覆盖在这一层之上，
    // 因此手动留出导航栏高度，避免按钮被盖住、点击穿透到下方经文。
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        // 整条操作条整体可点：按钮被点的瞬间，弹出的操作条仍在上滑，
        // 首次触摸可能落在条外；这里兜住这类点击，同时阻止穿透到下方经文（避免误扩选）。
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .padding(start = 18.dp, end = 18.dp, top = 10.dp)
                .padding(bottom = 12.dp + navBarBottom),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = reference,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "取消选择",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("复制", maxLines = 1)
                }
                if (state.selectedNotes.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onShowNotes,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("感悟 ${state.selectedNotes.size}", maxLines = 1)
                    }
                }
                Button(
                    onClick = onWrite,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("写感悟", maxLines = 1)
                }
            }
        }
    }
}
