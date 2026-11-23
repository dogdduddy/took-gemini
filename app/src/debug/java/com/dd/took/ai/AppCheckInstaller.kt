package com.dd.took.ai

import android.content.Context
import com.dd.took.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize

/**
 * Firebase AI Logic은 App Check가 강제된다. 디버그 빌드는 디버그 제공업체를 쓴다.
 *
 * - 보통은 설치마다 토큰이 새로 만들어지고, 그 토큰을 Firebase 콘솔에 등록해야 클라우드 호출이 통과한다.
 * - 빌드할 때 appCheckDebugToken을 지정하면(테스트 배포용) 모든 설치가 그 토큰을 쓴다.
 *   콘솔에 한 번만 등록하면 어느 기기에 설치해도 바로 동작한다.
 */
object AppCheckInstaller {
    fun install(context: Context) {
        Firebase.initialize(context)
        seedDebugToken(context)
        Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }

    /** 디버그 제공업체는 저장해 둔 토큰이 있으면 그것을 쓴다. 제공업체를 만들기 전에 빌드에 지정된 토큰을 넣어 둔다 */
    private fun seedDebugToken(context: Context) {
        val token = BuildConfig.APP_CHECK_DEBUG_TOKEN.trim()
        if (token.isEmpty()) return
        debugTokenStore(context).edit().putString(DEBUG_SECRET_KEY, token).commit()
    }

    private fun debugTokenStore(context: Context) = context.getSharedPreferences(
        "com.google.firebase.appcheck.debug.store.${FirebaseApp.getInstance().persistenceKey}",
        Context.MODE_PRIVATE,
    )

    private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

    /**
     * 이 설치의 App Check 디버그 토큰. 디버그 제공업체가 첫 실행 때 만들어 저장해 둔 값을 읽는다.
     * Logcat 없이도 설정 화면에서 복사해 Firebase 콘솔에 등록할 수 있게 하려는 것. 아직 없으면 null
     */
    fun debugToken(context: Context): String? = debugTokenStore(context).getString(DEBUG_SECRET_KEY, null)
}
