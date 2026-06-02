package com.dd.took.data.analytics

import com.dd.took.data.local.UserSettings
import com.dd.took.domain.analytics.AnalyticsEvents.UserProperty
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.tookparser.LifeSchedule

/** 현재 설정 상태를 Firebase 사용자 속성으로 한 번에 동기화. */
fun AnalyticsLogger.syncUserProperties(settings: UserSettings, lifeSchedule: LifeSchedule) {
    setUserProperty(UserProperty.CALENDAR_CONNECTED, settings.isCalendarConnected.toString())
    setUserProperty(UserProperty.QUICK_CAPTURE_ENABLED, settings.quickCaptureEnabled.toString())
    setUserProperty(UserProperty.LOG_COLLECTION_ENABLED, settings.anonymousLogCollectionEnabled.toString())
    setUserProperty(UserProperty.NAG_INTERVAL_MIN, settings.nagIntervalMinutes.toString())
    setUserProperty(UserProperty.NIGHT_REVIEW_HOUR, settings.nightReviewHour.toString())
    setUserProperty(UserProperty.LIFE_PATTERN_SET, lifeSchedule.isConfigured.toString())
}
