package com.wenbo.biblereading.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 每日读经提醒。使用无需特殊权限的 setAndAllowWhileIdle，
 * 系统省电策略下允许少量延迟；不申请精确闹钟权限。
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    private val pendingIntent: PendingIntent
        get() {
            val intent = Intent(context, ReminderReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

    fun scheduleNext(hour: Int, minute: Int) {
        val triggerAt = nextTriggerMillis(hour, minute, ZonedDateTime.now(ZoneId.systemDefault()))
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancel() {
        alarmManager.cancel(pendingIntent)
    }

    companion object {
        private const val REQUEST_CODE = 4101

        /** 纯函数：计算下一次触发时刻（今天未到点则今天，否则明天）。 */
        fun nextTriggerMillis(hour: Int, minute: Int, now: ZonedDateTime): Long {
            var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            return next.toInstant().toEpochMilli()
        }
    }
}
