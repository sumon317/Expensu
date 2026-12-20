package com.expensu.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.expensu.app.ui.theme.AppThemePalette
import com.expensu.app.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
    val autoMirrorGroupShare: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val biometricLockEnabled: Boolean = false,
    val activeProfileId: Long = 1L,
    val txSortOrder: String = "date_desc"
)

/** IDs of every row created by [com.expensu.app.data.local.seed.DemoDataSeeder]. */
data class DemoIds(
    val transactionIds: List<Long> = emptyList(),
    val billIds: List<Long> = emptyList(),
    val groupIds: List<Long> = emptyList(),
    val budgetIds: List<Long> = emptyList(),
    val accountIds: List<Long> = emptyList(),
    val profileIds: List<Long> = emptyList(),
    val categoryBudgetIds: List<Long> = emptyList(),
    val goalIds: List<Long> = emptyList(),
    val loanIds: List<Long> = emptyList(),
    val templateIds: List<Long> = emptyList(),
    val investmentIds: List<Long> = emptyList(),
    val policyIds: List<Long> = emptyList()
) {
    val isEmpty: Boolean
        get() = transactionIds.isEmpty() && billIds.isEmpty() && groupIds.isEmpty() &&
            budgetIds.isEmpty() && accountIds.isEmpty() && profileIds.isEmpty() &&
            categoryBudgetIds.isEmpty() && goalIds.isEmpty() && loanIds.isEmpty() &&
            templateIds.isEmpty() && investmentIds.isEmpty() && policyIds.isEmpty()
}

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
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val TX_SORT = stringPreferencesKey("tx_sort_order")
        val DEMO_TX_IDS = stringPreferencesKey("demo_transaction_ids")
        val DEMO_BILL_IDS = stringPreferencesKey("demo_bill_ids")
        val DEMO_GROUP_IDS = stringPreferencesKey("demo_group_ids")
        val DEMO_BUDGET_IDS = stringPreferencesKey("demo_budget_ids")
        val DEMO_ACCOUNT_IDS = stringPreferencesKey("demo_account_ids")
        val DEMO_PROFILE_IDS = stringPreferencesKey("demo_profile_ids")
        val DEMO_CAT_BUDGET_IDS = stringPreferencesKey("demo_cat_budget_ids")
        val DEMO_GOAL_IDS = stringPreferencesKey("demo_goal_ids")
        val DEMO_LOAN_IDS = stringPreferencesKey("demo_loan_ids")
        val DEMO_TEMPLATE_IDS = stringPreferencesKey("demo_template_ids")
        val DEMO_INVESTMENT_IDS = stringPreferencesKey("demo_investment_ids")
        val DEMO_POLICY_IDS = stringPreferencesKey("demo_policy_ids")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themePalette = AppThemePalette.fromId(prefs[Keys.PALETTE]),
            themeMode = ThemeMode.fromId(prefs[Keys.MODE]),
            currencyCode = prefs[Keys.CURRENCY] ?: "INR",
            userName = prefs[Keys.USER_NAME] ?: "Me",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            autoMirrorGroupShare = prefs[Keys.AUTO_MIRROR_GROUP] ?: true,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 21,
            dailyReminderMinute = prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: 1L,
            txSortOrder = prefs[Keys.TX_SORT] ?: "date_desc"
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

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_REMINDER] = enabled }
    }

    suspend fun setDailyReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setActiveProfileId(profileId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setTxSortOrder(order: String) {
        context.dataStore.edit { it[Keys.TX_SORT] = order }
    }

    suspend fun setDemoIds(ids: DemoIds) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEMO_TX_IDS] = ids.transactionIds.joinToString(",")
            prefs[Keys.DEMO_BILL_IDS] = ids.billIds.joinToString(",")
            prefs[Keys.DEMO_GROUP_IDS] = ids.groupIds.joinToString(",")
            prefs[Keys.DEMO_BUDGET_IDS] = ids.budgetIds.joinToString(",")
            prefs[Keys.DEMO_ACCOUNT_IDS] = ids.accountIds.joinToString(",")
            prefs[Keys.DEMO_PROFILE_IDS] = ids.profileIds.joinToString(",")
            prefs[Keys.DEMO_CAT_BUDGET_IDS] = ids.categoryBudgetIds.joinToString(",")
            prefs[Keys.DEMO_GOAL_IDS] = ids.goalIds.joinToString(",")
            prefs[Keys.DEMO_LOAN_IDS] = ids.loanIds.joinToString(",")
            prefs[Keys.DEMO_TEMPLATE_IDS] = ids.templateIds.joinToString(",")
            prefs[Keys.DEMO_INVESTMENT_IDS] = ids.investmentIds.joinToString(",")
            prefs[Keys.DEMO_POLICY_IDS] = ids.policyIds.joinToString(",")
        }
    }

    suspend fun getDemoIds(): DemoIds {
        val prefs = context.dataStore.data.first()
        fun parse(key: androidx.datastore.preferences.core.Preferences.Key<String>): List<Long> =
            prefs[key]?.split(',')?.mapNotNull { it.trim().toLongOrNull() } ?: emptyList()
        return DemoIds(
            transactionIds = parse(Keys.DEMO_TX_IDS),
            billIds = parse(Keys.DEMO_BILL_IDS),
            groupIds = parse(Keys.DEMO_GROUP_IDS),
            budgetIds = parse(Keys.DEMO_BUDGET_IDS),
            accountIds = parse(Keys.DEMO_ACCOUNT_IDS),
            profileIds = parse(Keys.DEMO_PROFILE_IDS),
            categoryBudgetIds = parse(Keys.DEMO_CAT_BUDGET_IDS),
            goalIds = parse(Keys.DEMO_GOAL_IDS),
            loanIds = parse(Keys.DEMO_LOAN_IDS),
            templateIds = parse(Keys.DEMO_TEMPLATE_IDS),
            investmentIds = parse(Keys.DEMO_INVESTMENT_IDS),
            policyIds = parse(Keys.DEMO_POLICY_IDS)
        )
    }

    suspend fun clearDemoIds() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.DEMO_TX_IDS)
            prefs.remove(Keys.DEMO_BILL_IDS)
            prefs.remove(Keys.DEMO_GROUP_IDS)
            prefs.remove(Keys.DEMO_BUDGET_IDS)
            prefs.remove(Keys.DEMO_ACCOUNT_IDS)
            prefs.remove(Keys.DEMO_PROFILE_IDS)
            prefs.remove(Keys.DEMO_CAT_BUDGET_IDS)
            prefs.remove(Keys.DEMO_GOAL_IDS)
            prefs.remove(Keys.DEMO_LOAN_IDS)
            prefs.remove(Keys.DEMO_TEMPLATE_IDS)
            prefs.remove(Keys.DEMO_INVESTMENT_IDS)
            prefs.remove(Keys.DEMO_POLICY_IDS)
        }
    }
}
