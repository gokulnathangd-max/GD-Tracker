package com.gdtracker.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gd_tracker_prefs")

data class UserPrefsState(
    val isMonitoringEnabled: Boolean = true,
    val strictFocusUntilMillis: Long = 0L,
    val currentStreakDays: Int = 0,
    val lastStreakEvaluatedDate: String = "",
    val lastDayBreached: Boolean = false,
    val rolloverBankMinutes: Int = 0,
    val totalTimeSavedMillis: Long = 0L,
    val focusPinHash: String? = null
) {
    val isPinEnabled: Boolean get() = !focusPinHash.isNullOrBlank()
    fun isStrictFocusActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        strictFocusUntilMillis > nowMillis
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_MONITORING_ENABLED = booleanPreferencesKey("is_monitoring_enabled")
        val STRICT_FOCUS_UNTIL = longPreferencesKey("strict_focus_until_millis")
        val CURRENT_STREAK_DAYS = intPreferencesKey("current_streak_days")
        val LAST_STREAK_DATE = stringPreferencesKey("last_streak_evaluated_date")
        val LAST_DAY_BREACHED = booleanPreferencesKey("last_day_breached")
        val ROLLOVER_BANK_MINUTES = intPreferencesKey("rollover_bank_minutes")
        val TOTAL_TIME_SAVED_MILLIS = longPreferencesKey("total_time_saved_millis")
        val FOCUS_PIN_HASH = stringPreferencesKey("focus_pin_hash")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { prefs ->
        UserPrefsState(
            isMonitoringEnabled = prefs[Keys.IS_MONITORING_ENABLED] ?: true,
            strictFocusUntilMillis = prefs[Keys.STRICT_FOCUS_UNTIL] ?: 0L,
            currentStreakDays = prefs[Keys.CURRENT_STREAK_DAYS] ?: 0,
            lastStreakEvaluatedDate = prefs[Keys.LAST_STREAK_DATE] ?: "",
            lastDayBreached = prefs[Keys.LAST_DAY_BREACHED] ?: false,
            rolloverBankMinutes = prefs[Keys.ROLLOVER_BANK_MINUTES] ?: 0,
            totalTimeSavedMillis = prefs[Keys.TOTAL_TIME_SAVED_MILLIS] ?: 0L,
            focusPinHash = prefs[Keys.FOCUS_PIN_HASH]
        )
    }

    suspend fun getSnapshot(): UserPrefsState = prefsFlow.first()

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_MONITORING_ENABLED] = enabled }
    }

    suspend fun setStrictFocusUntil(untilMillis: Long) {
        context.dataStore.edit { it[Keys.STRICT_FOCUS_UNTIL] = untilMillis }
    }

    suspend fun updateStreakAndRollover(
        newStreakDays: Int,
        evaluatedDate: String,
        breached: Boolean,
        addedRolloverMinutes: Int,
        addedSavedMillis: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENT_STREAK_DAYS] = newStreakDays
            prefs[Keys.LAST_STREAK_DATE] = evaluatedDate
            prefs[Keys.LAST_DAY_BREACHED] = breached
            val currentBank = prefs[Keys.ROLLOVER_BANK_MINUTES] ?: 0
            prefs[Keys.ROLLOVER_BANK_MINUTES] = (currentBank + addedRolloverMinutes).coerceAtMost(300)
            val currentSaved = prefs[Keys.TOTAL_TIME_SAVED_MILLIS] ?: 0L
            prefs[Keys.TOTAL_TIME_SAVED_MILLIS] = currentSaved + addedSavedMillis
        }
    }

    suspend fun setLastEvaluatedDateIfEmpty(date: String) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.LAST_STREAK_DATE].isNullOrBlank()) {
                prefs[Keys.LAST_STREAK_DATE] = date
            }
        }
    }

    suspend fun redeemRolloverMinutes(minutesToRedeem: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ROLLOVER_BANK_MINUTES] ?: 0
            if (current >= minutesToRedeem && minutesToRedeem > 0) {
                prefs[Keys.ROLLOVER_BANK_MINUTES] = current - minutesToRedeem
                success = true
            }
        }
        return success
    }

    suspend fun setFocusPin(pin: String?) {
        context.dataStore.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs.remove(Keys.FOCUS_PIN_HASH)
            } else {
                prefs[Keys.FOCUS_PIN_HASH] = hashPin(pin)
            }
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val stored = getSnapshot().focusPinHash ?: return true
        return stored == hashPin(pin)
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("gdtracker_salt_$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
