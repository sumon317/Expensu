package com.expensu.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository
) : ViewModel() {
    val currencyCode = settings.currencyCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "INR")

    fun setCurrency(code: String) {
        viewModelScope.launch { settings.setCurrencyCode(code) }
    }
}
