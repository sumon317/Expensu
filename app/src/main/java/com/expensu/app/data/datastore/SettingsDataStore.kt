package com.expensu.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Settings backed by DataStore. currencyCode defaults to INR. P1 can add more keys here. */
@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
    }

    companion object {
        const val DEFAULT_CURRENCY_CODE = "INR"
    }

    val currencyCode: Flow<String> = context.settingsDataStore.data
        .map { prefs -> prefs[Keys.CURRENCY_CODE] ?: DEFAULT_CURRENCY_CODE }

    suspend fun setCurrencyCode(code: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = code.uppercase()
        }
    }
}
