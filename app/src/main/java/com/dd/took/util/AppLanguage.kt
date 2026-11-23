package com.dd.took.util

import java.util.Locale

/** 화면 문구 언어. 기기 언어가 한국어면 한국어, 그 밖에는 영어 */
object AppLanguage {
    val isKorean: Boolean get() = Locale.getDefault().language == "ko"
}

/** 기기 언어에 맞는 문구를 고른다 */
fun tr(ko: String, en: String): String = if (AppLanguage.isKorean) ko else en
