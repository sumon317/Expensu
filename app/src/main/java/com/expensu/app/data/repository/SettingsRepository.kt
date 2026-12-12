package com.expensu.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.expensu.app.ui.theme.AppThemePalette
import com.expensu.app.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "expensu_settings")

data class AppSettings(
    val themePalette: AppThemePalette = AppThemePalette.FOREST_LINEN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencyCode: String = "INR",
    val userName: String = "Me",
    val notificationsEnabled: Boolean = true,
    val autoMirrorGroupShare: Boolean = true
)

@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object Keys {
        val PALETTE = stringPreferencesKey("theme_palette")
        val MODE = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency_code")
        val USER_NAME = stringPreferencesKey("user_name")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val AUTO_MIRROR_GROUP = booleanPreferencesKey("auto_mirror_group_share")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themePalette = AppThemePalette.fromId(prefs[Keys.PALETTE]),
            themeMode = ThemeMode.fromId(prefs[Keys.MODE]),
            currencyCode = prefs[Keys.CURRENCY] ?: "INR",
            userName = prefs[Keys.USER_NAME] ?: "Me",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            autoMirrorGroupShare = prefs[Keys.AUTO_MIRROR_GROUP] ?: true
        )
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.dataStore.edit { it[Keys.PALETTE] = palette.id }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.MODE] = mode.id }
    }

    suspend fun setCurrencyCode(code: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = code }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim().ifBlank { "Me" } }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setAutoMirrorGroupShare(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_MIRROR_GROUP] = enabled }
    }
}
