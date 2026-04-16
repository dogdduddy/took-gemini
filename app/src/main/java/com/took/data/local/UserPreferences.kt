package com.took.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "took_prefs")

data class UserSettings(
    val nightReviewHour: Int = 22,
    val nightReviewMinute: Int = 0,
    val nagIntervalMinutes: Int = 5,
    val isCalendarConnected: Boolean = false,
    val calendarAccountName: String? = null,
)

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        private val KEY_NIGHT_REVIEW_HOUR = intPreferencesKey("night_review_hour")
        private val KEY_NIGHT_REVIEW_MINUTE = intPreferencesKey("night_review_minute")
        private val KEY_NAG_INTERVAL = intPreferencesKey("nag_interval_minutes")
        private val KEY_CALENDAR_CONNECTED = booleanPreferencesKey("calendar_connected")
        private val KEY_CALENDAR_ACCOUNT = stringPreferencesKey("calendar_account_name")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            nightReviewHour = prefs[KEY_NIGHT_REVIEW_HOUR] ?: 22,
            nightReviewMinute = prefs[KEY_NIGHT_REVIEW_MINUTE] ?: 0,
            nagIntervalMinutes = prefs[KEY_NAG_INTERVAL] ?: 5,
            isCalendarConnected = prefs[KEY_CALENDAR_CONNECTED] ?: false,
            calendarAccountName = prefs[KEY_CALENDAR_ACCOUNT],
        )
    }

    suspend fun setNightReviewTime(hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NIGHT_REVIEW_HOUR] = hour
            prefs[KEY_NIGHT_REVIEW_MINUTE] = minute
        }
    }

    suspend fun setNagInterval(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NAG_INTERVAL] = minutes
        }
    }

    suspend fun setCalendarConnected(connected: Boolean, accountName: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CALENDAR_CONNECTED] = connected
            if (accountName != null) {
                prefs[KEY_CALENDAR_ACCOUNT] = accountName
            } else {
                prefs.remove(KEY_CALENDAR_ACCOUNT)
            }
        }
    }
}
