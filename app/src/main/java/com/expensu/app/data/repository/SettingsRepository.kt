package com.expensu.app.data.repository

import com.expensu.app.data.datastore.SettingsDataStore
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Settings repository — currently currency only. */
@Singleton
class SettingsRepository @Inject constructor(
    private val store: SettingsDataStore
) {
    val currencyCode: Flow<String> = store.currencyCode

    suspend fun setCurrencyCode(code: String) = store.setCurrencyCode(code)
}
