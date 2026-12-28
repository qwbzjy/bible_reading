package com.wenbo.biblereading.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.biblereading.data.AppSettings
import com.wenbo.biblereading.data.LanguageMode
import com.wenbo.biblereading.data.ReadingRepository
import com.wenbo.biblereading.data.ThemeMode
import com.wenbo.biblereading.domain.NotesFormat
import com.wenbo.biblereading.reminder.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class SettingsViewModel(
    private val repository: ReadingRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setReminderEnabled(enabled)
            val s = repository.currentSettings()
            if (s.reminderEnabled) scheduler.scheduleNext(s.reminderHour, s.reminderMinute) else scheduler.cancel()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setReminderTime(hour, minute)
            val s = repository.currentSettings()
            if (s.reminderEnabled) scheduler.scheduleNext(s.reminderHour, s.reminderMinute)
        }
    }

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch { repository.setLanguageMode(mode) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { repository.setFontScale(scale) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    /** 生成用于分享的 Markdown；[onReady] 在主线程回调。 */
    fun buildExport(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val notes = repository.observeAllNotes().first()
            onReady(NotesFormat.exportMarkdown(notes, LocalDate.now()))
        }
    }
}
