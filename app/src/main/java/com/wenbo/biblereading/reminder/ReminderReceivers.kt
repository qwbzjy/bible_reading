package com.wenbo.biblereading.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wenbo.biblereading.BibleApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 触发每日提醒通知，并安排下一天的提醒。 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as? BibleApp
        if (app == null) {
            pending.finish()
            return
        }
        val container = app.container
        app.applicationScope.launch {
            try {
                val settings = container.settingsRepository.settings.first()
                if (!settings.reminderEnabled) return@launch
                // 通知后为下一次设定闹钟；调试用的「立即提醒」不重复排期
                if (intent.action != ReminderNotifier.ACTION_FIRE_NOW) {
                    container.reminderScheduler.scheduleNext(settings.reminderHour, settings.reminderMinute)
                }
                ReminderNotifier.notify(app, settings.lastBookId, settings.lastChapter)
            } finally {
                pending.finish()
            }
        }
    }
}

/** 开机、时间或时区变化后重新安排提醒。 */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in RESCHEDULE_ACTIONS) return
        val pending = goAsync()
        val app = context.applicationContext as? BibleApp
        if (app == null) {
            pending.finish()
            return
        }
        val container = app.container
        app.applicationScope.launch {
            try {
                val settings = container.settingsRepository.settings.first()
                if (settings.reminderEnabled) {
                    container.reminderScheduler.scheduleNext(settings.reminderHour, settings.reminderMinute)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.intent.action.TIME_SET",
        )
    }
}
