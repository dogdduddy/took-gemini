package com.dd.took.domain.analytics

/**
 * Firebase Analytics 이벤트 / 파라미터 / 사용자 속성 이름 상수.
 *
 * 모든 이름은 snake_case. 이벤트/파라미터 이름은 40자, 문자열 파라미터 값은 100자,
 * 사용자 속성 이름은 24자 / 값은 36자 제한에 유의.
 *
 * 주의: raw 입력 텍스트, 일정 제목 등 PII는 절대 파라미터로 넣지 않는다.
 * 시간은 절대 timestamp 대신 hour_of_day(0-23) / day_of_week(1-7) 버킷으로 기록한다.
 */
object AnalyticsEvents {

    // === 이벤트 이름 ===
    // 온보딩 / 권한 퍼널
    const val ONBOARDING_START = "onboarding_start"
    const val ONBOARDING_CONSENT = "onboarding_consent"
    const val ONBOARDING_COMPLETE = "onboarding_complete"
    const val PERMISSION_RESULT = "permission_result"

    // 입력 / 파싱
    const val TASK_CAPTURED = "task_captured"
    const val PARSE_FAILED = "parse_failed"

    // 알림 반응
    const val NAG_SNOOZED = "nag_snoozed"
    const val NAG_DISMISSED = "nag_dismissed"
    const val NAG_COMPLETED = "nag_completed"
    const val NAG_MOVED_TO_BUFFER = "nag_moved_to_buffer"

    // Task 라이프사이클
    const val TASK_COMPLETED = "task_completed"
    const val TASK_DELETED = "task_deleted"
    const val TASK_SCHEDULED = "task_scheduled"
    const val BUFFER_REVIEWED = "buffer_reviewed"
    /** "나중에" 정리 제안을 준비함 / 적용함 / 거절함. 일정 내용은 들어가지 않는다 */
    const val LATER_PLAN_PREPARED = "later_plan_prepared"
    const val LATER_PLAN_APPLIED = "later_plan_applied"
    const val LATER_PLAN_DECLINED = "later_plan_declined"
    const val RECURRING_CREATED = "recurring_created"
    const val RECURRENCE_STOPPED = "recurrence_stopped"

    // 설정 변경
    const val SETTING_QUICK_CAPTURE = "setting_quick_capture"
    const val SETTING_NAG_INTERVAL = "setting_nag_interval"
    const val SETTING_NIGHT_REVIEW = "setting_night_review"
    const val SETTING_LIFE_PATTERN = "setting_life_pattern"
    const val SETTING_CALENDAR = "setting_calendar"
    const val SETTING_LOG_COLLECTION = "setting_log_collection"

    // FAQ
    const val FAQ_TOGGLED = "faq_toggled"
    const val FAQ_CONTACT_CLICKED = "faq_contact_clicked"

    // 후원
    const val DONATION_SHEET_OPENED = "donation_sheet_opened"
    const val DONATION_CLICKED = "donation_clicked"

    // 화면 조회 (Firebase 예약 이벤트 이름과 동일)
    const val SCREEN_VIEW = "screen_view"

    // === 파라미터 이름 ===
    object Param {
        const val HOUR_OF_DAY = "hour_of_day"
        const val DAY_OF_WEEK = "day_of_week"
        const val RESULT_TYPE = "result_type"
        const val HAS_TIME_INFO = "has_time_info"
        const val PARSER_USED = "parser_used"
        const val LIFE_SEGMENT = "life_segment"
        const val SCHEDULED_HOUR = "scheduled_hour"
        const val SCHEDULED_OFFSET = "scheduled_offset"
        const val SOURCE = "source"
        /** 입력 미리보기에서 날짜·시간·제목을 고친 뒤 저장했는지 ("true"/"false") */
        const val PREVIEW_EDITED = "preview_edited"
        /** 온디바이스 답이 검증에 실패해 클라우드에 다시 물었는지 ("true"/"false") */
        const val AI_ESCALATED = "ai_escalated"
        /** AI 해석에 걸린 시간 구간 */
        const val AI_LATENCY = "ai_latency"
        /** 기본 파서 결과 대비 변화 (rescued/same/changed/split/no_time) */
        const val AI_CHANGE = "ai_change"
        const val REASON = "reason"
        const val INPUT_LENGTH = "input_length"
        const val NAG_COUNT = "nag_count"
        const val SNOOZE_MINUTES = "snooze_minutes"
        const val WAS_SCHEDULED = "was_scheduled"
        const val BUFFER_COUNT = "buffer_count"
        const val COUNT = "count"
        const val RECURRENCE_TYPE = "recurrence_type"
        const val IS_AUTO = "is_auto"
        const val ENABLED = "enabled"
        const val MINUTES = "minutes"
        const val HOUR = "hour"
        const val MINUTE = "minute"
        const val FIELD = "field"
        const val CONNECTED = "connected"
        const val FAQ_ID = "faq_id"
        const val FAQ_TITLE = "faq_title"
        const val METHOD = "method"
        const val TYPE = "type"
        const val GRANTED = "granted"
        const val LOG_OPT_IN = "log_opt_in"
        const val SCREEN_NAME = "screen_name"
    }

    // === 사용자 속성 이름 (24자 제한) ===
    object UserProperty {
        const val CALENDAR_CONNECTED = "calendar_connected"
        const val QUICK_CAPTURE_ENABLED = "quick_capture_enabled"
        const val LOG_COLLECTION_ENABLED = "log_collection_enabled"
        const val NAG_INTERVAL_MIN = "nag_interval_min"
        const val NIGHT_REVIEW_HOUR = "night_review_hour"
        const val LIFE_PATTERN_SET = "life_pattern_set"
    }

    // === 자주 쓰는 파라미터 값 ===
    object Source {
        const val APP = "app"
        const val NOTIFICATION = "notification"
        const val WIDGET = "widget"
        const val MANUAL = "manual"
        const val NAG = "nag"
        const val BUFFER = "buffer"
        const val VOICE = "voice"
        const val SHARE = "share"
    }

    object PermissionType {
        const val NOTIFICATION = "notification"
        const val CALENDAR = "calendar"
        const val EXACT_ALARM = "exact_alarm"
    }

    object DonationMethod {
        const val TOSS = "toss"
        const val KAKAO_PAY = "kakao_pay"
    }
}
