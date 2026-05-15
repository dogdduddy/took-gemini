package com.dd.took.util

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PiiMasker @Inject constructor() {

    fun mask(input: String): String {
        return input
            .replace(Regex("""01[0-9][-\s]?\d{3,4}[-\s]?\d{4}"""), "[전화번호]")
            .replace(Regex("""\b0\d{1,2}[-\s]?\d{3,4}[-\s]?\d{4}\b"""), "[전화번호]")
            .replace(Regex("""[\w._%+-]+@[\w.-]+\.[A-Za-z]{2,}"""), "[이메일]")
            .replace(Regex("""\b\d{4}[-\s]?\d{4}[-\s]?\d{4}[-\s]?\d{4}\b"""), "[카드번호]")
            .replace(Regex("""\b\d{6}[-\s]?[1-4]\d{6}\b"""), "[주민번호]")
            .replace(Regex("""\b\d{10,}\b"""), "[숫자열]")
    }
}
