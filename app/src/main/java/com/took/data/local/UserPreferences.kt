package com.took.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.took.domain.parser.LifeSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

        // === LifeSchedule 키 ===
        private val WORK_START_HOUR = intPreferencesKey("work_start_hour")
        private val WORK_START_MINUTE = intPreferencesKey("work_start_minute")
        private val WORK_END_HOUR = intPreferencesKey("work_end_hour")
        private val WORK_END_MINUTE = intPreferencesKey("work_end_minute")
        private val LIFE_SCHEDULE_CONFIGURED = booleanPreferencesKey("life_schedule_configured")
        private val COMMUTE_MINUTES = intPreferencesKey("commute_minutes")
        private val LUNCH_HOUR = intPreferencesKey("lunch_hour")
        private val LUNCH_MINUTE = intPreferencesKey("lunch_minute")
        private val DINNER_HOUR = intPreferencesKey("dinner_hour")
        private val DINNER_MINUTE = intPreferencesKey("dinner_minute")
        private val WAKE_UP_HOUR = intPreferencesKey("wake_up_hour")
        private val WAKE_UP_MINUTE = intPreferencesKey("wake_up_minute")
        private val BEDTIME_HOUR = intPreferencesKey("bedtime_hour")
        private val BEDTIME_MINUTE = intPreferencesKey("bedtime_minute")
        private val IS_PREMIUM = booleanPreferencesKey("is_premium")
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

    val lifeSchedule: Flow<LifeSchedule> = context.dataStore.data.map { prefs ->
        LifeSchedule(
            workStartHour = prefs[WORK_START_HOUR] ?: 9,
            workStartMinute = prefs[WORK_START_MINUTE] ?: 0,
            workEndHour = prefs[WORK_END_HOUR] ?: 18,
            workEndMinute = prefs[WORK_END_MINUTE] ?: 0,
            isConfigured = prefs[LIFE_SCHEDULE_CONFIGURED] ?: false,
            commuteMinutes = prefs[COMMUTE_MINUTES] ?: 0,
            lunchHour = prefs[LUNCH_HOUR] ?: 12,
            lunchMinute = prefs[LUNCH_MINUTE] ?: 0,
            dinnerHour = prefs[DINNER_HOUR] ?: 19,
            dinnerMinute = prefs[DINNER_MINUTE] ?: 30,
            wakeUpHour = prefs[WAKE_UP_HOUR] ?: 8,
            wakeUpMinute = prefs[WAKE_UP_MINUTE] ?: 0,
            bedtimeHour = prefs[BEDTIME_HOUR] ?: 23,
            bedtimeMinute = prefs[BEDTIME_MINUTE] ?: 0,
        )
    }

    // IS_PREMIUM은 결제 기능 구현 전까지 항상 false
    val isPremiumFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[IS_PREMIUM] ?: true
    }

    suspend fun getLifeScheduleSync(): LifeSchedule = lifeSchedule.first()

    suspend fun getIsPremiumSync(): Boolean = isPremiumFlow.first()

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

    suspend fun setBasicSchedule(
        workStartHour: Int,
        workStartMinute: Int,
        workEndHour: Int,
        workEndMinute: Int,
    ) {
        context.dataStore.edit { prefs ->
            prefs[WORK_START_HOUR] = workStartHour
            prefs[WORK_START_MINUTE] = workStartMinute
            prefs[WORK_END_HOUR] = workEndHour
            prefs[WORK_END_MINUTE] = workEndMinute
            prefs[LIFE_SCHEDULE_CONFIGURED] = true
        }
    }

    suspend fun setCommuteMinutes(minutes: Int) {
        context.dataStore.edit { it[COMMUTE_MINUTES] = minutes }
    }

    suspend fun setMealTimes(lunchHour: Int, lunchMinute: Int, dinnerHour: Int, dinnerMinute: Int) {
        context.dataStore.edit { prefs ->
            prefs[LUNCH_HOUR] = lunchHour
            prefs[LUNCH_MINUTE] = lunchMinute
            prefs[DINNER_HOUR] = dinnerHour
            prefs[DINNER_MINUTE] = dinnerMinute
        }
    }

    suspend fun setSleepTimes(wakeUpHour: Int, wakeUpMinute: Int, bedtimeHour: Int, bedtimeMinute: Int) {
        context.dataStore.edit { prefs ->
            prefs[WAKE_UP_HOUR] = wakeUpHour
            prefs[WAKE_UP_MINUTE] = wakeUpMinute
            prefs[BEDTIME_HOUR] = bedtimeHour
            prefs[BEDTIME_MINUTE] = bedtimeMinute
        }
    }
}
