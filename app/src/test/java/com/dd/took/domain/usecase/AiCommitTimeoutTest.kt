package com.dd.took.domain.usecase

import com.dd.took.domain.usecase.CaptureTaskUseCase.Companion.AI_COMMIT_TIMEOUT_MS
import com.dd.took.domain.usecase.CaptureTaskUseCase.Companion.AI_COMMIT_TIMEOUT_UNREADABLE_MS
import com.dd.took.domain.usecase.CaptureTaskUseCase.Companion.AI_COMMIT_TIMEOUT_WHEN_PARSED_MS
import com.dd.took.domain.usecase.CaptureTaskUseCase.Companion.aiCommitTimeoutMs
import org.junit.Assert.assertEquals
import org.junit.Test

class AiCommitTimeoutTest {

    @Test
    fun `기본 파서가 일정을 만들었으면 짧게만 기다린다`() {
        val timeout = aiCommitTimeoutMs(
            scheduledByParser = true, severalTasks = false, input = "내일 3시 치과", inForeground = true,
        )
        assertEquals(AI_COMMIT_TIMEOUT_WHEN_PARSED_MS, timeout)
    }

    @Test
    fun `한글이 없는 입력은 AI가 유일한 해석기라 더 기다린다`() {
        val timeout = aiCommitTimeoutMs(
            scheduledByParser = false, severalTasks = false, input = "dentist tomorrow 3pm", inForeground = true,
        )
        assertEquals(AI_COMMIT_TIMEOUT_UNREADABLE_MS, timeout)
    }

    @Test
    fun `한글 입력은 기본 파서가 읽었으므로 기다리는 시간이 그대로다`() {
        val timeout = aiCommitTimeoutMs(
            scheduledByParser = false, severalTasks = false, input = "우유 사기", inForeground = true,
        )
        assertEquals(AI_COMMIT_TIMEOUT_MS, timeout)
    }

    @Test
    fun `한글과 영어가 섞인 입력은 늘리지 않는다`() {
        val timeout = aiCommitTimeoutMs(
            scheduledByParser = false, severalTasks = false, input = "dentist 예약", inForeground = true,
        )
        assertEquals(AI_COMMIT_TIMEOUT_MS, timeout)
    }

    @Test
    fun `상단 알림바 입력은 처리 시간 제한이 있어 늘리지 않는다`() {
        val timeout = aiCommitTimeoutMs(
            scheduledByParser = false, severalTasks = false, input = "dentist tomorrow 3pm", inForeground = false,
        )
        assertEquals(AI_COMMIT_TIMEOUT_MS, timeout)
    }

    @Test
    fun `여러 할 일로 보이면 기본 파서가 일정을 만들었어도 AI를 기다린다`() {
        val timeout = aiCommitTimeoutMs(
            scheduledByParser = true, severalTasks = true, input = "내일 3시 치과, 우유 사기", inForeground = true,
        )
        assertEquals(AI_COMMIT_TIMEOUT_MS, timeout)
    }
}
