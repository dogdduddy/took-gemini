package com.dd.took.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize

/**
 * Firebase AI Logic은 App Check가 강제된다. 디버그 빌드는 디버그 제공업체를 쓴다.
 * 첫 실행 때 Logcat(DebugAppCheckProvider)에 찍히는 토큰을 Firebase 콘솔에 등록해야 클라우드 호출이 통과한다.
 */
object AppCheckInstaller {
    fun install(context: Context) {
        Firebase.initialize(context)
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
