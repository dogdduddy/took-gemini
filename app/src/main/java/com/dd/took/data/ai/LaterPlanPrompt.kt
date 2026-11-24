package com.dd.took.data.ai

import com.dd.took.domain.later.LaterPlanRequest

/**
 * "나중에" 정리 제안 프롬프트.
 * 일정 입력과 같은 시간 표현 문법으로 답하게 해서, 실제 시각은 기기 안의 파서가 계산한다.
 * 캘린더와 생활 패턴 설정은 들어가지 않는다. 들어가는 것은 일정 제목, 비슷한 과거 일정 몇 줄, 오늘 요일뿐이다.
 */
object LaterPlanPrompt {

    private val INSTRUCTIONS = """
        A person who forgets and postpones tasks keeps a "Later" list of things with no time set. Suggest when to do each one.

        For each task give:
        taskNumber: its number in the list.
        timeExpression: one realistic time in the next 7 days, written as a Korean phrase built ONLY from the forms below.
        reason: one short sentence that says why this time. If the history shows when they did something similar, say so.

        Allowed forms
        - Day: 내일, 모레, 이번주 토요일, 다음주 월요일
        - Clock time (always say 오전 or 오후): 오전 10시, 오후 7시 30분
        - Part of day: 아침, 점심, 저녁, 밤
        - Daily routine: 출근 전, 점심 먹고, 퇴근하고, 저녁 먹고, 자기 전에
        Start with a Day form and follow it with a Clock time, Part of day or Daily routine form, like 이번주 토요일 오전 10시 or 내일 퇴근하고.

        How to choose
        - The history lists similar tasks this person actually finished: the day and time they finished them, and how many times they postponed first. Prefer days and times that worked. Many postponements mean the time they first picked was a bad fit.
        - Errands and chores fit weekends or after work. Quick calls and messages fit lunch or early evening.
        - Spread the tasks out. Do not give several tasks the same time.
        - Do not suggest a time earlier than tomorrow.
    """.trimIndent()

    fun build(request: LaterPlanRequest): String = buildString {
        append(INSTRUCTIONS)
        append("\n\n")
        append("Write each reason in ").append(request.reasonLanguage).append(".\n")
        append("Today is ").append(request.today).append(".\n\n")
        append("History (title | when it was finished | times postponed)\n")
        if (request.history.isEmpty()) {
            append("(none yet)\n")
        } else {
            request.history.forEach { append("- ").append(it).append('\n') }
        }
        append("\nLater list\n")
        request.tasks.forEachIndexed { index, title ->
            append(index + 1).append(". ").append(title).append('\n')
        }
    }
}
