package com.wenbo.biblereading.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * 分享与保存工具。
 *
 * 经验：手机上很多应用不支持接收 .md 文件，直接分享文件常常「选了应用却什么都没收到」，
 * 因此分享文本时始终把全文放进剪贴板做兜底；另提供「保存为文件」走系统的文件选择器。
 */
object ShareLauncher {

    fun copy(context: Context, text: String) {
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("读经", text))
    }

    fun shareText(context: Context, subject: String, text: String) {
        copy(context, text)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        openIntent(context, Intent.createChooser(intent, subject))
    }

    /** 让用户选择保存位置，返回可写 Uri；调用方随后用 [writeTo] 写入。 */
    fun createDocumentIntent(fileName: String): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/markdown"
            putExtra(Intent.EXTRA_TITLE, fileName)
        }

    fun writeTo(context: Context, uri: Uri, text: String): Boolean = try {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    } catch (_: Exception) {
        false
    }

    /** 把文本写成缓存里的 .md，返回可分享的 Uri（用于分享文件型应用如邮件/云盘）。 */
    fun markdownUri(context: Context, fileName: String, text: String): Uri? = try {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { f ->
            if (System.currentTimeMillis() - f.lastModified() > DAY_MS) f.delete()
        }
        val file = File(dir, fileName)
        file.writeText(text, Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }

    private fun openIntent(context: Context, intent: Intent) {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private const val DAY_MS = 24L * 60 * 60 * 1000
}
