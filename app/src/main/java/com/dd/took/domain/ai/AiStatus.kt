package com.dd.took.domain.ai

/** 설정 화면에 보여 줄 AI 상태 */
data class AiStatus(
    /** 이 기기에서 쓰는 온디바이스 모델 이름 (예: nano-v4-fast). 없으면 null */
    val onDeviceModel: String? = null,
    val onDeviceState: OnDeviceState = OnDeviceState.CHECKING,
)

enum class OnDeviceState { CHECKING, AVAILABLE, DOWNLOADING, UNAVAILABLE }
