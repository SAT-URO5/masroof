package com.masroof.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** نظام التتبع: رصيد كلي، أو ميزانية أسبوعية، أو ميزانية شهرية. */
enum class BudgetMode { BALANCE, WEEKLY, MONTHLY }

/**
 * إعدادات التطبيق.
 * الإجمالي = budgetMinor + carryMinor + (الدخل خلال الفترة).
 */
data class AppSettings(
    val setupDone: Boolean = false,
    val mode: BudgetMode = BudgetMode.MONTHLY,
    val budgetMinor: Long = 0L,
    val carryMinor: Long = 0L,
    val periodStart: Long = 0L,
    val currency: String = "ج.م",
    val darkMode: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderMinutes: Int = 21 * 60,
    val lastCategory: String = ""
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "masroof_settings")

class SettingsStore(context: Context) {

    private val store: DataStore<Preferences> = context.applicationContext.settingsDataStore

    private object Keys {
        val SETUP_DONE = booleanPreferencesKey("setup_done")
        val MODE = stringPreferencesKey("mode")
        val BUDGET = longPreferencesKey("budget_minor")
        val CARRY = longPreferencesKey("carry_minor")
        val PERIOD_START = longPreferencesKey("period_start")
        val CURRENCY = stringPreferencesKey("currency")
        val DARK = booleanPreferencesKey("dark_mode")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        val LAST_CATEGORY = stringPreferencesKey("last_category")
    }

    val flow: Flow<AppSettings> = store.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            val modeName = p[Keys.MODE]
            AppSettings(
                setupDone = p[Keys.SETUP_DONE] ?: false,
                mode = BudgetMode.entries.firstOrNull { it.name == modeName } ?: BudgetMode.MONTHLY,
                budgetMinor = p[Keys.BUDGET] ?: 0L,
                carryMinor = p[Keys.CARRY] ?: 0L,
                periodStart = p[Keys.PERIOD_START] ?: 0L,
                currency = p[Keys.CURRENCY] ?: "ج.م",
                darkMode = p[Keys.DARK] ?: true,
                reminderEnabled = p[Keys.REMINDER_ON] ?: false,
                reminderMinutes = p[Keys.REMINDER_MINUTES] ?: (21 * 60),
                lastCategory = p[Keys.LAST_CATEGORY] ?: ""
            )
        }

    /** أول إعداد: بيحدد النظام والمبلغ وبداية الفترة. */
    suspend fun completeSetup(mode: BudgetMode, budgetMinor: Long, periodStart: Long) {
        store.edit {
            it[Keys.SETUP_DONE] = true
            it[Keys.MODE] = mode.name
            it[Keys.BUDGET] = budgetMinor
            it[Keys.CARRY] = 0L
            it[Keys.PERIOD_START] = periodStart
        }
    }

    /** تعديل النظام/المبلغ بدون ما تبدأ فترة جديدة. */
    suspend fun updateBudget(mode: BudgetMode, budgetMinor: Long) {
        store.edit {
            it[Keys.MODE] = mode.name
            it[Keys.BUDGET] = budgetMinor
        }
    }

    suspend fun startNewPeriod(budgetMinor: Long, carryMinor: Long, periodStart: Long) {
        store.edit {
            it[Keys.BUDGET] = budgetMinor
            it[Keys.CARRY] = carryMinor
            it[Keys.PERIOD_START] = periodStart
        }
    }

    suspend fun setDarkMode(value: Boolean) {
        store.edit { it[Keys.DARK] = value }
    }

    suspend fun setCurrency(value: String) {
        store.edit { it[Keys.CURRENCY] = value }
    }

    suspend fun setReminder(enabled: Boolean, minutes: Int) {
        store.edit {
            it[Keys.REMINDER_ON] = enabled
            it[Keys.REMINDER_MINUTES] = minutes
        }
    }

    suspend fun setLastCategory(name: String) {
        store.edit { it[Keys.LAST_CATEGORY] = name }
    }

    /** استرجاع الإعدادات من نسخة احتياطية. */
    suspend fun restore(
        mode: BudgetMode,
        budgetMinor: Long,
        carryMinor: Long,
        periodStart: Long,
        currency: String
    ) {
        store.edit {
            it[Keys.SETUP_DONE] = true
            it[Keys.MODE] = mode.name
            it[Keys.BUDGET] = budgetMinor
            it[Keys.CARRY] = carryMinor
            it[Keys.PERIOD_START] = periodStart
            it[Keys.CURRENCY] = currency
        }
    }
}
