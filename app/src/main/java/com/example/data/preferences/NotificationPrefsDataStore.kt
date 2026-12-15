package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.wallyDataStore: DataStore<Preferences> by preferencesDataStore(name = "wally_prefs")

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

data class LocalNotificationSnapshot(
    val reminderEnabled: Boolean = true,
    val reminderIntervalHours: Int = 6,
    val weeklyStatementEnabled: Boolean = true,
    val monthlyPromptEnabled: Boolean = true,
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val weeklySummaryLine: String = "Tap to view where you spent this week.",
    val weeklyGoalTip: String = "Log daily expenses to stay on track for your budget goal.",
    val lastMonthlyPromptedMonth: String = "",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

class NotificationPrefsDataStore(private val context: Context) {
    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOURS = intPreferencesKey("reminder_hours")
        val WEEKLY_ENABLED = booleanPreferencesKey("weekly_enabled")
        val MONTHLY_ENABLED = booleanPreferencesKey("monthly_enabled")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val WEEKLY_SUMMARY = stringPreferencesKey("weekly_summary")
        val WEEKLY_TIP = stringPreferencesKey("weekly_tip")
        val LAST_MONTHLY_PROMPT = stringPreferencesKey("last_monthly_prompt")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themeModeFlow: Flow<AppThemeMode> = context.wallyDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.SYSTEM
    }

    val snapshotFlow: Flow<LocalNotificationSnapshot> = context.wallyDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val themeMode = AppThemeMode.entries.firstOrNull { it.name == rawTheme } ?: AppThemeMode.SYSTEM
        LocalNotificationSnapshot(
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            reminderIntervalHours = prefs[Keys.REMINDER_HOURS] ?: 6,
            weeklyStatementEnabled = prefs[Keys.WEEKLY_ENABLED] ?: true,
            monthlyPromptEnabled = prefs[Keys.MONTHLY_ENABLED] ?: true,
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "USD",
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$",
            weeklySummaryLine = prefs[Keys.WEEKLY_SUMMARY]
                ?: "Tap to view where you spent this week.",
            weeklyGoalTip = prefs[Keys.WEEKLY_TIP]
                ?: "Log daily expenses to stay on track for your budget goal.",
            lastMonthlyPromptedMonth = prefs[Keys.LAST_MONTHLY_PROMPT] ?: "",
            themeMode = themeMode
        )
    }

    suspend fun getSnapshot(): LocalNotificationSnapshot = snapshotFlow.first()

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.wallyDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateSettings(
        reminderEnabled: Boolean,
        reminderIntervalHours: Int,
        weeklyStatementEnabled: Boolean,
        monthlyPromptEnabled: Boolean,
        currencyCode: String,
        currencySymbol: String
    ) {
        context.wallyDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = reminderEnabled
            prefs[Keys.REMINDER_HOURS] = reminderIntervalHours.coerceIn(1, 168)
            prefs[Keys.WEEKLY_ENABLED] = weeklyStatementEnabled
            prefs[Keys.MONTHLY_ENABLED] = monthlyPromptEnabled
            prefs[Keys.CURRENCY_CODE] = currencyCode
            prefs[Keys.CURRENCY_SYMBOL] = currencySymbol
        }
    }

    suspend fun updateWeeklyDigest(summaryLine: String, goalTip: String) {
        context.wallyDataStore.edit { prefs ->
            prefs[Keys.WEEKLY_SUMMARY] = summaryLine
            prefs[Keys.WEEKLY_TIP] = goalTip
        }
    }

    suspend fun markMonthlyPromptSent(monthKey: String) {
        context.wallyDataStore.edit { prefs ->
            prefs[Keys.LAST_MONTHLY_PROMPT] = monthKey
        }
    }
}
