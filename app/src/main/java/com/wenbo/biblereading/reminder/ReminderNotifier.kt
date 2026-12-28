package com.wenbo.biblereading.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wenbo.biblereading.MainActivity
import com.wenbo.biblereading.R
import com.wenbo.biblereading.domain.BibleCatalog
import com.wenbo.biblereading.domain.Reference

object ReminderNotifier {

    const val CHANNEL_ID = "daily_reading_reminder"
    const val NOTIFICATION_ID = 4102
    const val ACTION_FIRE_NOW = "com.wenbo.biblereading.FIRE_REMINDER_NOW"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "每日读经提醒",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "在你设定的时间提醒你读一章圣经" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

    /** 通知文案里的「接下来读哪里」。 */
    fun reminderText(bookId: Int, chapter: Int): String {
        val book = BibleCatalog.byId[bookId] ?: BibleCatalog.books.first()
        val ch = chapter.coerceIn(1, book.chapterCount)
        return "继续读《${book.zh}》第 $ch ${Reference.chapterUnit(bookId)}"
    }

    // 调用前已用 canNotify() 校验通知权限（含 API 33+ 的 POST_NOTIFICATIONS）。
    @SuppressLint("MissingPermission")
    fun notify(context: Context, bookId: Int, chapter: Int) {
        if (!canNotify(context)) return
        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            4103,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = reminderText(bookId, chapter)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("今天的经文在等你")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
