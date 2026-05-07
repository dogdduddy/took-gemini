package com.dd.took.util

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionTracker @Inject constructor() {
    private var _sessionId: String = UUID.randomUUID().toString()
    val currentSessionId: String get() = _sessionId

    fun startNewSession() {
        _sessionId = UUID.randomUUID().toString()
    }
}
