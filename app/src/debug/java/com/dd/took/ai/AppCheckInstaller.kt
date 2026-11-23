package com.dd.took.ai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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

    /**
     * 이 설치의 App Check 디버그 토큰. 디버그 제공업체가 첫 실행 때 만들어 저장해 둔 값을 읽는다.
     * Logcat 없이도 설정 화면에서 복사해 Firebase 콘솔에 등록할 수 있게 하려는 것. 아직 없으면 null
     */
    fun debugToken(context: Context): String? {
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        return context
            .getSharedPreferences("com.google.firebase.appcheck.debug.store.$persistenceKey", Context.MODE_PRIVATE)
            .getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
    }
}
