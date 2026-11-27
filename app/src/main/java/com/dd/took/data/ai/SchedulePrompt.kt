package com.dd.took.data.ai

/**
 * 일정 해석 프롬프트.
 * 모델에게 날짜 계산을 시키지 않는다. 문장을 "제목 + took-parser가 아는 시간 표현"으로 바꾸게만 한다.
 * 그래서 프롬프트에는 현재 시각도, 캘린더도, 생활 패턴도 들어가지 않는다.
 */
object SchedulePrompt {

    /** 프롬프트 예시 하나: 메모와, 거기서 나와야 하는 할 일들(제목, 시간 표현) */
    data class Example(val note: String, val items: List<Pair<String, String>>) {
        constructor(note: String, title: String, timeExpression: String) : this(note, listOf(title to timeExpression))
    }

    /** 프롬프트에 실은 예시. 단위 테스트가 이 시간 표현들이 실제로 파싱되는지 확인한다 */
    val EXAMPLES: List<Example> = listOf(
        Example("tmrw 3pm dentist", "dentist", "내일 오후 3시"),
        Example("내일 퇴근하고 나서 장보기", "장보기", "내일 퇴근하고"),
        Example("call mom after work", "call mom", "퇴근하고"),
        Example("금욜 저녁쯤 엄마한테 전화", "엄마한테 전화", "이번주 금요일 저녁"),
        Example("team sync monday 9am", "team sync", "이번주 월요일 오전 9시"),
        Example("review the draft next tuesday", "review the draft", "다음주 화요일"),
        Example("gym every mon wed fri at 7am", "gym", "매주 월,수,금 오전 7시"),
        Example("회의 끝나면 회의록 정리해야 함", "회의록 정리", "회의 끝나고"),
        Example("send the report before the standup", "send the report", "standup 전에"),
        Example("in an hour and a half take out the laundry", "take out the laundry", "90분 뒤"),
        Example("pay rent on the 25th every month", "pay rent", "매달 25일"),
        Example("다음주 화요일 2시부터 4시까지 워크숍", "워크숍", "다음주 화요일 오후 2시부터 4시까지"),
        Example("3 days from now renew passport", "renew passport", "3일 뒤"),
        Example("자기 전에 약 먹기", "약 먹기", "자기 전에"),
        Example("buy milk", "buy milk", ""),
        Example("뚜띠 간식 사기", "뚜띠 간식 사기", ""),
        // 한 번에 여러 할 일을 쏟아낸 메모: 따로따로 나눈다. 앞에서 말한 날짜가 이어지면 각 항목에 다시 적는다
        Example(
            "내일 3시 치과 가고 퇴근하고 장보기, 그리고 엄마한테 전화도 해야 함",
            listOf("치과" to "내일 오후 3시", "장보기" to "내일 퇴근하고", "엄마한테 전화" to ""),
        ),
        Example(
            "friday 10am dentist, pick up the dry cleaning after work, and book flights sometime",
            listOf("dentist" to "이번주 금요일 오전 10시", "pick up the dry cleaning" to "이번주 금요일 퇴근하고", "book flights" to ""),
        ),
        // 할 일 하나에 단계가 여러 개인 것은 나누지 않는다
        Example("내일 오전에 보고서 고쳐서 팀장님께 보내기", "보고서 고쳐서 팀장님께 보내기", "내일 오전"),
    )

    private val INSTRUCTIONS = """
        You turn a short note into a list of to-dos. The note may be in Korean or English.

        Most notes are one to-do: return one item. Return several items only when the note clearly lists separate things to do. Do not split one to-do that has several steps, or a time range.

        For each item:
        title: the thing to do, copied from the note in its original language with the time words removed. Never translate it.
        timeExpression: when to do it, written as a Korean phrase built ONLY from the forms below. Use an empty string if the note does not say when for that item. If a day mentioned earlier in the note still applies to a later item, repeat the day in that item.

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
        A weekday on its own (monday, on friday, 금요일) is 이번주 and that weekday. Write 다음주 only when the note says next or 다음주.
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
                "Then list the to-dos in that note as items. People often say several things in one recording. " +
                "If the recording has no speech, return an empty transcript and no items.",
        )
    }

    /** 스크린샷 같은 이미지와 함께 보내는 프롬프트. 한 줄 메모(note)도 함께 돌려받는다 */
    fun buildForImage(): String = buildString {
        appendInstructionsAndExamples()
        append(
            "The note is in the attached image, for example a screenshot of a chat message, an invitation, " +
                "a booking confirmation, a timetable or a poster. " +
                "note: describe what it is about in one short line, in the language of the image, the way a person would jot it down. " +
                "Then list the events or to-dos shown in the image as items. A chat or a ticket usually has one; a timetable can have several. " +
                "A date printed in the image is written as a Day form like 12월 5일, followed by the clock time if one is shown. " +
                "If the image contains no event or to-do, return an empty note and no items.",
        )
    }

    private fun StringBuilder.appendInstructionsAndExamples() {
        append(INSTRUCTIONS)
        append('\n')
        EXAMPLES.forEach { example ->
            append("note: ").append(example.note).append('\n')
            example.items.forEachIndexed { index, (title, time) ->
                append(index + 1).append(". title: ").append(title)
                    .append(" | timeExpression: ").append(time).append('\n')
            }
            append('\n')
        }
    }
}
