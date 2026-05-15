package com.dd.took.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dd.tookparser.LifeSchedule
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
    val calendarAccountSub: String? = null,
    val quickCaptureEnabled: Boolean = false,
    val anonymousLogCollectionEnabled: Boolean = false,
    val consentPromptLastDeclinedAt: Long = 0L,
    val consentPromptDeclineCount: Int = 0,
    val consentPromptDismissedPermanently: Boolean = false,
)

data class PremiumPurchaseCache(
    val purchaseToken: String? = null,
    val productId: String? = null,
    val lastCheckedAtMillis: Long = 0L,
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
        private val KEY_CALENDAR_ACCOUNT_SUB = stringPreferencesKey("calendar_account_sub")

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
        private val PREMIUM_PURCHASE_TOKEN = stringPreferencesKey("premium_purchase_token")
        private val PREMIUM_PRODUCT_ID = stringPreferencesKey("premium_product_id")
        private val PREMIUM_LAST_CHECKED_AT = longPreferencesKey("premium_last_checked_at")
        private val KEY_QUICK_CAPTURE_ENABLED = booleanPreferencesKey("quick_capture_enabled")
        private val KEY_ANONYMOUS_LOG_COLLECTION = booleanPreferencesKey("anonymous_log_collection")
        private val KEY_CONSENT_PROMPT_LAST_DECLINED_AT = longPreferencesKey("consent_prompt_last_declined_at")
        private val KEY_CONSENT_PROMPT_DECLINE_COUNT = intPreferencesKey("consent_prompt_decline_count")
        private val KEY_CONSENT_PROMPT_DISMISSED_PERMANENTLY = booleanPreferencesKey("consent_prompt_dismissed_permanently")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            nightReviewHour = prefs[KEY_NIGHT_REVIEW_HOUR] ?: 22,
            nightReviewMinute = prefs[KEY_NIGHT_REVIEW_MINUTE] ?: 0,
            nagIntervalMinutes = prefs[KEY_NAG_INTERVAL] ?: 5,
            isCalendarConnected = prefs[KEY_CALENDAR_CONNECTED] ?: false,
            calendarAccountName = prefs[KEY_CALENDAR_ACCOUNT],
            calendarAccountSub = prefs[KEY_CALENDAR_ACCOUNT_SUB],
            quickCaptureEnabled = prefs[KEY_QUICK_CAPTURE_ENABLED] ?: false,
            anonymousLogCollectionEnabled = prefs[KEY_ANONYMOUS_LOG_COLLECTION] ?: false,
            consentPromptLastDeclinedAt = prefs[KEY_CONSENT_PROMPT_LAST_DECLINED_AT] ?: 0L,
            consentPromptDeclineCount = prefs[KEY_CONSENT_PROMPT_DECLINE_COUNT] ?: 0,
            consentPromptDismissedPermanently = prefs[KEY_CONSENT_PROMPT_DISMISSED_PERMANENTLY] ?: false,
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

    val premiumPurchaseCache: Flow<PremiumPurchaseCache> = context.dataStore.data.map { prefs ->
        PremiumPurchaseCache(
            purchaseToken = prefs[PREMIUM_PURCHASE_TOKEN],
            productId = prefs[PREMIUM_PRODUCT_ID],
            lastCheckedAtMillis = prefs[PREMIUM_LAST_CHECKED_AT] ?: 0L,
        )
    }

    suspend fun getLifeScheduleSync(): LifeSchedule = lifeSchedule.first()

    suspend fun cachePremiumPurchase(purchaseToken: String, productId: String, checkedAtMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[PREMIUM_PURCHASE_TOKEN] = purchaseToken
            prefs[PREMIUM_PRODUCT_ID] = productId
            prefs[PREMIUM_LAST_CHECKED_AT] = checkedAtMillis
        }
    }

    suspend fun clearPremiumPurchaseCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(PREMIUM_PURCHASE_TOKEN)
            prefs.remove(PREMIUM_PRODUCT_ID)
            prefs.remove(PREMIUM_LAST_CHECKED_AT)
        }
    }

    suspend fun setQuickCaptureEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_QUICK_CAPTURE_ENABLED] = enabled
        }
    }

    suspend fun setAnonymousLogCollection(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ANONYMOUS_LOG_COLLECTION] = enabled
        }
    }

    suspend fun recordConsentPromptDeclined() {
        context.dataStore.edit { prefs ->
            val count = (prefs[KEY_CONSENT_PROMPT_DECLINE_COUNT] ?: 0) + 1
            prefs[KEY_CONSENT_PROMPT_DECLINE_COUNT] = count
            prefs[KEY_CONSENT_PROMPT_LAST_DECLINED_AT] = System.currentTimeMillis()
            if (count >= 2) {
                prefs[KEY_CONSENT_PROMPT_DISMISSED_PERMANENTLY] = true
            }
        }
    }

    suspend fun recordConsentPromptAccepted() {
        context.dataStore.edit { prefs ->
            prefs[KEY_ANONYMOUS_LOG_COLLECTION] = true
            prefs[KEY_CONSENT_PROMPT_DISMISSED_PERMANENTLY] = true
        }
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

    suspend fun setCalendarConnected(
        connected: Boolean,
        accountName: String? = null,
        accountSub: String? = null,
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CALENDAR_CONNECTED] = connected
            if (accountName != null) {
                prefs[KEY_CALENDAR_ACCOUNT] = accountName
            } else {
                prefs.remove(KEY_CALENDAR_ACCOUNT)
            }
            if (accountSub != null) {
                prefs[KEY_CALENDAR_ACCOUNT_SUB] = accountSub
            } else {
                prefs.remove(KEY_CALENDAR_ACCOUNT_SUB)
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
