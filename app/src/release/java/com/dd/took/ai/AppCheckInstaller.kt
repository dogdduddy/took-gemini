package com.dd.took.ai

import android.content.Context

/** 릴리스 빌드에는 디버그 제공업체를 넣지 않는다. 출시 전에 Play Integrity 제공업체를 여기에 연결한다. */
object AppCheckInstaller {
    fun install(context: Context) = Unit

    /** 릴리스 빌드에는 디버그 토큰이 없다 */
    fun debugToken(context: Context): String? = null
}
