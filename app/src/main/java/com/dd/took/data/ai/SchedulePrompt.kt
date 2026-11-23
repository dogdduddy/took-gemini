package com.dd.took.data.ai

/**
 * 일정 해석 프롬프트.
 * 모델에게 날짜 계산을 시키지 않는다. 문장을 "제목 + took-parser가 아는 시간 표현"으로 바꾸게만 한다.
 * 그래서 프롬프트에는 현재 시각도, 캘린더도, 생활 패턴도 들어가지 않는다.
 */
object SchedulePrompt {

    /** 프롬프트에 실은 예시. 단위 테스트가 이 표현들이 실제로 파싱되는지 확인한다 */
    val EXAMPLES: List<Triple<String, String, String>> = listOf(
        Triple("tmrw 3pm dentist", "dentist", "내일 오후 3시"),
        Triple("내일 퇴근하고 나서 장보기", "장보기", "내일 퇴근하고"),
        Triple("call mom after work", "call mom", "퇴근하고"),
        Triple("금욜 저녁쯤 엄마한테 전화", "엄마한테 전화", "이번주 금요일 저녁"),
        Triple("gym every mon wed fri at 7am", "gym", "매주 월,수,금 오전 7시"),
        Triple("회의 끝나면 회의록 정리해야 함", "회의록 정리", "회의 끝나고"),
        Triple("send the report before the standup", "send the report", "standup 전에"),
        Triple("in an hour and a half take out the laundry", "take out the laundry", "90분 뒤"),
        Triple("pay rent on the 25th every month", "pay rent", "매달 25일"),
        Triple("다음주 화요일 2시부터 4시까지 워크숍", "워크숍", "다음주 화요일 오후 2시부터 4시까지"),
        Triple("3 days from now renew passport", "renew passport", "3일 뒤"),
        Triple("자기 전에 약 먹기", "약 먹기", "자기 전에"),
        Triple("buy milk", "buy milk", ""),
        Triple("뚜띠 간식 사기", "뚜띠 간식 사기", ""),
    )

    private val INSTRUCTIONS = """
        You split a short to-do note into two fields. The note may be in Korean or English.

        title: the thing to do, copied from the note in its original language with the time words removed. Never translate it.
        timeExpression: when to do it, written as a Korean phrase built ONLY from the forms below. Use an empty string if the note does not say when.

        Allowed forms
        - Day: 오늘, 내일, 모레, 이번주 금요일, 다음주 월요일, 12월 5일, 3일 뒤, 2주 뒤
        - Clock time (always say 오전 or 오후): 오전 9시, 오후 3시 30분
        - Part of day: 아침, 점심, 저녁, 밤
        - From now: 30분 뒤, 2시간 뒤
        - Repeating: 매일, 매주 월요일, 매주 월,수,금, 매주 평일, 매주 주말, 격주 금요일, 매달 25일, 매달 말일
        - Daily routine: 일어나서, 출근 전, 출근하면, 점심 먹고, 퇴근하고, 집 가서, 저녁 먹고, 자기 전에
        - Around another event (keep the event name as written): 회의 끝나고, 회의 전에
        - Time range: 오후 2시부터 4시까지

        A Day or Repeating form may come before a Clock time, Part of day or Daily routine form, like 내일 오후 3시 or 매주 금요일 퇴근하고.
        Do not calculate calendar dates yourself. Do not add a time the note does not state.

        Examples
    """.trimIndent()

    fun build(note: String): String = buildString {
        appendInstructionsAndExamples()
        append("note: ").append(note.trim())
    }

    /** 음성 녹음과 함께 보내는 프롬프트. 받아쓴 문장(transcript)도 함께 돌려받는다 */
    fun buildForAudio(): String = buildString {
        appendInstructionsAndExamples()
        append(
            "The note is the attached voice recording. " +
                "transcript: write the words spoken, in the language they were spoken. " +
                "Then fill title and timeExpression from that note. " +
                "If the recording has no speech, return empty strings.",
        )
    }

    /** 스크린샷 같은 이미지와 함께 보내는 프롬프트. 한 줄 메모(note)도 함께 돌려받는다 */
    fun buildForImage(): String = buildString {
        appendInstructionsAndExamples()
        append(
            "The note is in the attached image, for example a screenshot of a chat message, an invitation, " +
                "a booking confirmation or a poster. Find the one main event or to-do it is about. " +
                "note: describe it in one short line, in the language of the image, the way a person would jot it down. " +
                "Then fill title and timeExpression from the image. A date printed in the image is written as a Day form " +
                "like 12월 5일, followed by the clock time if one is shown. " +
                "If the image contains no event or to-do, return empty strings.",
        )
    }

    private fun StringBuilder.appendInstructionsAndExamples() {
        append(INSTRUCTIONS)
        append('\n')
        EXAMPLES.forEach { (input, title, time) ->
            append("note: ").append(input).append('\n')
            append("title: ").append(title).append('\n')
            append("timeExpression: ").append(time).append("\n\n")
        }
    }
}
