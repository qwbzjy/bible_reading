package com.wenbo.biblereading.di

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.wenbo.biblereading.data.ReadingRepository
import com.wenbo.biblereading.data.SettingsRepository
import com.wenbo.biblereading.data.db.AppDatabase
import com.wenbo.biblereading.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * 手动依赖注入容器（单模块，无 DI 框架）。
 * 数据库/仓库按需懒加载，避免主线程初始化开销。
 */
class AppContainer(
    context: Context,
    applicationScope: CoroutineScope,
) {
    private val appContext = context.applicationContext

    val applicationScope: CoroutineScope = applicationScope

    val database: AppDatabase by lazy { AppDatabase.build(appContext) }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }

    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }

    val readingRepository: ReadingRepository by lazy {
        ReadingRepository(database, settingsRepository)
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer 未提供：请在 MainActivity 中通过 CompositionLocalProvider 注入")
}

/** 应用级协程作用域：默认在 IO 线程执行，不会因页面销毁而取消。 */
fun createApplicationScope(): CoroutineScope =
    CoroutineScope(SupervisorJob() + Dispatchers.IO)
