package com.dd.took.domain.model

enum class CalendarSyncStatus {
    /** 아직 동기화 시도 전 또는 진행 중 */
    PENDING,
    /** 캘린더에 성공적으로 등록됨 */
    SYNCED,
    /** 동기화 실패, 재시도 대상 */
    FAILED,
    /** 캘린더 연동 안 됨 또는 비활성 (재시도 불필요) */
    DISABLED,
}
