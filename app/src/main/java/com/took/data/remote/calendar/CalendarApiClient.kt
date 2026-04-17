package com.took.data.remote.calendar

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.CalendarScopes
import com.google.api.services.calendar.model.Event
import com.google.api.services.calendar.model.EventDateTime
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarApiClient @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun isConnected(): Boolean =
        GoogleSignIn.getLastSignedInAccount(context)
            ?.grantedScopes
            ?.any { it.scopeUri == CalendarScopes.CALENDAR } == true

    fun getConnectedAccountName(): String? =
        GoogleSignIn.getLastSignedInAccount(context)?.email

    fun getSignInIntent(): Intent {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(
                com.google.android.gms.common.api.Scope(CalendarScopes.CALENDAR)
            )
            .build()
        return GoogleSignIn.getClient(context, options).signInIntent
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, options).signOut()
    }

    /**
     * Google Calendar에 이벤트 생성.
     * 뇌 버퍼가 자체 집요한 알림을 보내므로 캘린더 기본 알림은 비활성화한다.
     * @throws Exception 네트워크 오류 또는 API 오류 시 — 호출 측에서 catch해야 함
     */
    suspend fun createEvent(title: String, startTimeMs: Long): String = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)
            ?: error("Google account not signed in")

        val cred = GoogleAccountCredential.usingOAuth2(
            context, listOf(CalendarScopes.CALENDAR)
        ).also { it.selectedAccount = account.account }

        val service = Calendar.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            cred,
        ).setApplicationName("Took").build()

        val start = EventDateTime()
            .setDateTime(DateTime(startTimeMs))
            .setTimeZone("Asia/Seoul")
        val end = EventDateTime()
            .setDateTime(DateTime(startTimeMs + 30 * 60 * 1000L)) // +30분
            .setTimeZone("Asia/Seoul")

        val event = Event()
            .setSummary(title)
            .setStart(start)
            .setEnd(end)
            .setReminders(
                // ★ 캘린더 기본 알림 완전히 비활성화
                // 뇌 버퍼 집요한 알림과 중복되지 않도록
                Event.Reminders()
                    .setUseDefault(false)
                    .setOverrides(emptyList())
            )

        val created = service.events()
            .insert("primary", event)
            .execute()

        created.id
    }

    /**
     * Google Calendar 이벤트 삭제.
     */
    suspend fun deleteEvent(eventId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val account = GoogleSignIn.getLastSignedInAccount(context) ?: return@withContext false
            val cred = GoogleAccountCredential.usingOAuth2(
                context, listOf(CalendarScopes.CALENDAR)
            ).also { it.selectedAccount = account.account }

            val service = Calendar.Builder(
                NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                cred,
            ).setApplicationName("Took").build()

            service.events().delete("primary", eventId).execute()
            true
        } catch (e: Exception) {
            false
        }
    }
}
