package com.expensu.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.repository.AppSettings
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.work.DailyReminderWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    @param:ApplicationContext private val context: Context
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    /** False until the first real settings emission, so the lock never opens on defaults. */
    val settingsLoaded: StateFlow<Boolean> = settingsRepository.settingsFlow
        .map { true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow
                .map { Triple(it.dailyReminderEnabled, it.dailyReminderHour, it.dailyReminderMinute) }
                .distinctUntilChanged()
                .collect { (enabled, hour, minute) ->
                    DailyReminderWorker.schedule(context, enabled, hour, minute)
                }
        }
    }
}
