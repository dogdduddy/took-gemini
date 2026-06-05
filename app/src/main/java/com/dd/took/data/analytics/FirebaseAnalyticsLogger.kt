package com.dd.took.data.analytics

import android.os.Bundle
import com.dd.took.domain.analytics.AnalyticsLogger
import com.google.firebase.analytics.FirebaseAnalytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAnalyticsLogger @Inject constructor(
    private val firebaseAnalytics: FirebaseAnalytics,
) : AnalyticsLogger {

    override fun logEvent(name: String, params: Map<String, String>) {
        // Firebase 탐색(Explore) 탭에서 값으로 분류·필터링하려면 맞춤 측정기준(custom
        // dimension)으로 등록해야 하고, 측정기준은 문자열 값만 받는다. 숫자로 보내면
        // 맞춤 측정항목(합계/평균)으로만 잡혀 breakdown 차원으로 쓸 수 없으므로,
        // 파라미터 값 타입을 String으로 강제한다. (시간/요일 버킷, 카운트 등 전부 범주형)
        val bundle = Bundle().apply {
            params.forEach { (key, value) -> putString(key, value) }
        }
        firebaseAnalytics.logEvent(name, bundle)
    }

    override fun setUserProperty(name: String, value: String?) {
        firebaseAnalytics.setUserProperty(name, value)
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        firebaseAnalytics.setAnalyticsCollectionEnabled(enabled)
    }
}
