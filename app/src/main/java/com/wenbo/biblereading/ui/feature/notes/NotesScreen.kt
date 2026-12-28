package com.wenbo.biblereading.ui.feature.notes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wenbo.biblereading.ui.ShareLauncher
import com.wenbo.biblereading.ui.components.ShareOptionsSheet
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wenbo.biblereading.data.db.NoteEntity
import com.wenbo.biblereading.di.AppContainer
import com.wenbo.biblereading.domain.NotesFormat
import com.wenbo.biblereading.domain.Reference
import com.wenbo.biblereading.ui.components.NoteDraft
import com.wenbo.biblereading.ui.components.NoteEditorSheet
import com.wenbo.biblereading.ui.components.QuoteBlock
import com.wenbo.biblereading.ui.formatNoteDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicReference

@Composable
fun NotesScreen(container: AppContainer, modifier: Modifier = Modifier) {
    val vm: NotesViewModel = viewModel { NotesViewModel(container.readingRepository) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var sharing by remember { mutableStateOf<NoteEntity?>(null) }
    // 导出：保存为文件后的 Markdown 暂存于此，等待系统文件选择器返回
    var pendingExport by remember { mutableStateOf<String?>(null) }
    val exportMarkdown = remember { AtomicReference<String?>(null) }
    val today = remember { LocalDate.now() }
    val exportFileName = "读经感悟-$today.md"

    val saveDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri != null && text != null) {
            val ok = ShareLauncher.writeTo(context, uri, text)
            scope.launch {
                snackbarHostState.showSnackbar(if (ok) "已保存 $exportFileName" else "保存失败，请重试")
            }
        }
    }

    val buildExport: (andThen: (String) -> Unit) -> Unit = { andThen ->
        if (state.totalCount == 0) {
            scope.launch { snackbarHostState.showSnackbar("还没有可导出的感悟") }
        } else {
            vm.buildExport(andThen)
        }
    }

    var exportSheet by remember { mutableStateOf(false) }
    val export: () -> Unit = {
        buildExport { markdown ->
            exportMarkdown.set(markdown)
            exportSheet = true
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "笔记",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.width(10.dp))
                    if (state.totalCount > 0) {
                        Text(
                            "${state.totalCount} 篇感悟",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { export() }) {
                        Icon(
                            Icons.Filled.IosShare,
                            contentDescription = "导出感悟",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.query,
                    onValueChange = vm::setQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            "搜索经文出处或感悟内容",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { vm.setQuery("") }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "清除搜索",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                )
            }
        },
    ) { padding ->
        when {
            state.loading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            state.notes.isEmpty() -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyNotes(
                    searching = state.query.isNotBlank(),
                    totalCount = state.totalCount,
                )
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        languageMode = state.languageMode,
                        onClick = { editing = note },
                        onShare = { sharing = note },
                    )
                }
            }
        }
    }

    editing?.let { note ->
        NoteEditorSheet(
            draft = NoteDraft(
                bookId = note.bookId,
                chapter = note.chapter,
                verseStart = note.verseStart,
                verseEnd = note.verseEnd,
                quoteZh = note.quoteZh,
                quoteEn = note.quoteEn,
                existing = note,
            ),
            languageMode = state.languageMode,
            onDismiss = { editing = null },
            onSave = { content ->
                vm.updateNote(note, content)
                editing = null
                scope.launch { snackbarHostState.showSnackbar("感悟已更新") }
            },
            onDelete = {
                vm.deleteNote(note.id)
                editing = null
                scope.launch { snackbarHostState.showSnackbar("感悟已删除") }
            },
            onShare = { note ->
                editing = null
                // 等编辑弹层收起后再打开分享弹层，避免两个弹层同时显示
                scope.launch {
                    delay(320)
                    sharing = note
                }
            },
        )
    }

    sharing?.let { note ->
        val plain = NotesFormat.shareText(note, today, state.languageMode)
        val md = NotesFormat.exportMarkdown(listOf(note), today)
        ShareOptionsSheet(
            title = "分享感悟",
            subtitle = Reference.noteReference(note.bookId, note.chapter, note.verseStart, note.verseEnd),
            markdownFileName = "感悟-${Reference.noteReference(note.bookId, note.chapter, note.verseStart, note.verseEnd)}.md",
            onDismiss = { sharing = null },
            onCopyText = {
                ShareLauncher.copy(context, plain)
                scope.launch { snackbarHostState.showSnackbar("已复制，可粘贴到任意应用") }
            },
            onCopyMarkdown = {
                ShareLauncher.copy(context, md)
                scope.launch { snackbarHostState.showSnackbar("已复制 Markdown") }
            },
            onShareText = {
                ShareLauncher.shareText(context, "读经感悟", plain)
                scope.launch { snackbarHostState.showSnackbar("已复制全文，选择应用即可发送") }
            },
            onSaveMarkdown = {
                pendingExport = md
                saveDocument.launch(mdFileNameFor(note))
            },
        )
    }

    if (exportSheet) {
        ShareOptionsSheet(
            title = "导出全部感悟",
            subtitle = "${state.totalCount} 篇感悟，Markdown 格式",
            markdownFileName = exportFileName,
            onDismiss = { exportSheet = false },
            onCopyText = {
                exportMarkdown.get()?.let {
                    ShareLauncher.copy(context, it)
                    scope.launch { snackbarHostState.showSnackbar("已复制全部感悟") }
                }
            },
            onCopyMarkdown = {
                exportMarkdown.get()?.let {
                    ShareLauncher.copy(context, it)
                    scope.launch { snackbarHostState.showSnackbar("已复制 Markdown") }
                }
            },
            onShareText = {
                exportMarkdown.get()?.let {
                    ShareLauncher.shareText(context, "读经感悟", it)
                    scope.launch { snackbarHostState.showSnackbar("已复制全文，选择应用即可发送") }
                }
            },
            onSaveMarkdown = {
                exportMarkdown.get()?.let {
                    pendingExport = it
                    saveDocument.launch(exportFileName)
                }
            },
        )
    }
}

private fun mdFileNameFor(note: NoteEntity): String {
    val ref = Reference.noteReference(note.bookId, note.chapter, note.verseStart, note.verseEnd)
    return "感悟-$ref.md"
}

@Composable
private fun EmptyNotes(searching: Boolean, totalCount: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.size(84.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = if (searching && totalCount > 0) "没有找到匹配的感悟" else "还没有感悟",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (searching && totalCount > 0) {
                "换一个关键词试试，或清除搜索查看全部感悟。"
            } else {
                "读经时点选一节或一段经文，选择「写感悟」，记录此刻的感动与领受；也可以点右上角图标写整章感悟。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 23.sp,
        )
    }
}

@Composable
private fun NoteCard(
    note: NoteEntity,
    languageMode: com.wenbo.biblereading.data.LanguageMode,
    onClick: () -> Unit,
    onShare: () -> Unit,
) {
    val reference = Reference.noteReference(note.bookId, note.chapter, note.verseStart, note.verseEnd)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = reference,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatNoteDate(note.updatedAt, LocalDate.now()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 2.dp),
                )
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(28.dp),
                ) {
                    Icon(
                        Icons.Filled.IosShare,
                        contentDescription = "分享这条感悟",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (note.quoteZh.isNotBlank() || note.quoteEn.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                QuoteBlock(
                    quoteZh = note.quoteZh,
                    quoteEn = note.quoteEn,
                    mode = languageMode,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 27.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
