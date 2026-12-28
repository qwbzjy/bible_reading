package com.wenbo.biblereading

import android.app.Application
import com.wenbo.biblereading.di.AppContainer
import com.wenbo.biblereading.di.createApplicationScope
import com.wenbo.biblereading.reminder.ReminderNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 应用入口：初始化依赖容器、导入离线经文数据、恢复每日提醒。 */
class BibleApp : Application() {

    val applicationScope: CoroutineScope = createApplicationScope()

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, applicationScope)
        ReminderNotifier.createChannel(this)
        applicationScope.launch {
            container.readingRepository.ensureSeeded(assets)
            val settings = container.settingsRepository.settings.first()
            if (settings.reminderEnabled) {
                container.reminderScheduler.scheduleNext(settings.reminderHour, settings.reminderMinute)
            } else {
                container.reminderScheduler.cancel()
            }
        }
    }
}
