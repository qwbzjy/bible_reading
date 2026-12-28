package com.wenbo.biblereading

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.wenbo.biblereading.reminder.ReminderNotifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 调试用：启动后立即发一条与每日提醒相同的通知（按当前阅读位置），供验证通知样式与权限。
 * 用 `adb shell am start -n com.wenbo.biblereading/.DebugActivity` 触发，随后自动关闭。
 */
class DebugActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as BibleApp
        app.applicationScope.launch {
            val settings = app.container.settingsRepository.settings.first()
            ReminderNotifier.notify(app, settings.lastBookId, settings.lastChapter)
            sendBroadcast(Intent(ReminderNotifier.ACTION_FIRE_NOW))
            finish()
        }
    }
}
