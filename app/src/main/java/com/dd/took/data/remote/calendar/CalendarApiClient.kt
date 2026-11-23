package com.dd.took.data.remote.calendar

import android.content.Context
import android.content.Intent
import android.util.Base64
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.CalendarScopes
import com.google.api.services.calendar.model.Event
import com.google.api.services.calendar.model.EventDateTime
import com.dd.took.BuildConfig
import com.dd.took.util.tr
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

data class GoogleIdentity(
    val sub: String?,
    val email: String?,
    val emailVerified: Boolean?,
)

data class CalendarConnectionResult(
    val connected: Boolean,
    val accountName: String? = null,
    val accountSub: String? = null,
    val errorMessage: String? = null,
)

@Singleton
class CalendarApiClient @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun isConnected(): Boolean =
        GoogleSignIn.getLastSignedInAccount(context)
            ?.grantedScopes
            ?.any { it.scopeUri.isCalendarWriteScope() } == true

    fun getConnectedAccountName(): String? =
        GoogleSignIn.getLastSignedInAccount(context)?.email

    fun getConnectedGoogleIdentity(): GoogleIdentity? =
        GoogleSignIn.getLastSignedInAccount(context)?.toGoogleIdentity()

    fun getSignInIntent(): Intent {
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(
                com.google.android.gms.common.api.Scope(CalendarScopes.CALENDAR_EVENTS)
            )
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            builder.requestIdToken(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        }
        val options = builder.build()
        return GoogleSignIn.getClient(context, options).signInIntent
    }

    fun parseSignInResult(data: Intent?): CalendarConnectionResult {
        val account = try {
            GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
        } catch (e: ApiException) {
            return CalendarConnectionResult(
                connected = false,
                errorMessage = tr("캘린더 연결에 실패했어요. (${e.statusCode})", "Couldn't connect the calendar. (${e.statusCode})"),
            )
        } catch (e: RuntimeException) {
            return CalendarConnectionResult(
                connected = false,
                errorMessage = tr("캘린더 연결 결과를 확인하지 못했어요.", "Couldn't confirm the calendar connection result."),
            )
        }

        if (account == null) {
            return CalendarConnectionResult(
                connected = false,
                errorMessage = tr("선택된 Google 계정을 확인하지 못했어요.", "Couldn't confirm the selected Google account."),
            )
        }

        val hasCalendarScope = account.grantedScopes.any { it.scopeUri.isCalendarWriteScope() }
        if (!hasCalendarScope) {
            return CalendarConnectionResult(
                connected = false,
                accountName = account.email,
                errorMessage = tr("Google 캘린더 권한이 승인되지 않았어요.", "Google Calendar permission was not granted."),
            )
        }

        val identity = account.toGoogleIdentity()
        return CalendarConnectionResult(
            connected = true,
            accountName = identity.email ?: account.email,
            accountSub = identity.sub,
        )
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            builder.requestIdToken(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        }
        val options = builder.build()
        GoogleSignIn.getClient(context, options).signOut()
    }

    /**
     * Google Calendar에 이벤트 생성.
     * 뇌 버퍼가 자체 집요한 알림을 보내므로 캘린더 기본 알림은 비활성화한다.
     * @throws Exception 네트워크 오류 또는 API 오류 시 — 호출 측에서 catch해야 함
     */
    suspend fun createEvent(
        title: String,
        startTimeMs: Long,
        durationMinutes: Int? = null,
    ): String = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)
            ?: error("Google account not signed in")

        val cred = GoogleAccountCredential.usingOAuth2(
            context, listOf(CalendarScopes.CALENDAR_EVENTS)
        ).also { it.selectedAccount = account.account }

        val service = Calendar.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            cred,
        ).setApplicationName("Took").build()

        val event = Event()
            .setSummary(title)
            .setStart(eventStart(startTimeMs))
            .setEnd(eventEnd(startTimeMs, durationMinutes))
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
     * 이미 만든 캘린더 이벤트의 제목·시각을 고친다 (일정을 옮기거나 제목을 바꿨을 때).
     * @return 이벤트가 캘린더에서 이미 지워졌으면 false — 호출 측에서 새로 만들어야 한다
     * @throws Exception 그 밖의 네트워크·API 오류
     */
    suspend fun updateEvent(
        eventId: String,
        title: String,
        startTimeMs: Long,
        durationMinutes: Int? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)
            ?: error("Google account not signed in")

        val cred = GoogleAccountCredential.usingOAuth2(
            context, listOf(CalendarScopes.CALENDAR_EVENTS)
        ).also { it.selectedAccount = account.account }

        val service = Calendar.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            cred,
        ).setApplicationName("Took").build()

        val patch = Event()
            .setSummary(title)
            .setStart(eventStart(startTimeMs))
            .setEnd(eventEnd(startTimeMs, durationMinutes))

        try {
            service.events().patch("primary", eventId, patch).execute()
            true
        } catch (e: GoogleJsonResponseException) {
            // 404/410: 사용자가 캘린더에서 직접 지운 이벤트
            if (e.statusCode == 404 || e.statusCode == 410) false else throw e
        }
    }

    private fun eventStart(startTimeMs: Long): EventDateTime =
        EventDateTime()
            .setDateTime(DateTime(startTimeMs))
            .setTimeZone(TimeZone.getDefault().id)

    /** 소요 시간이 있으면 시작+소요 시간, 없으면 기본 30분 */
    private fun eventEnd(startTimeMs: Long, durationMinutes: Int?): EventDateTime {
        val eventMinutes = durationMinutes?.takeIf { it > 0 } ?: 30
        return EventDateTime()
            .setDateTime(DateTime(startTimeMs + eventMinutes * 60 * 1000L))
            .setTimeZone(TimeZone.getDefault().id)
    }

    /**
     * Google Calendar 이벤트 삭제.
     */
    suspend fun deleteEvent(eventId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val account = GoogleSignIn.getLastSignedInAccount(context) ?: return@withContext false
            val cred = GoogleAccountCredential.usingOAuth2(
                context, listOf(CalendarScopes.CALENDAR_EVENTS)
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

    /**
     * 캘린더 이벤트 쓰기 권한 보유 여부.
     * 앱은 calendar.events 스코프만 요청하지만, 과거 전체 calendar 스코프를
     * 이미 허용한 사용자/테스터도 "연결됨"으로 인식하도록 둘 다 허용한다.
     */
    private fun String?.isCalendarWriteScope(): Boolean =
        this == CalendarScopes.CALENDAR_EVENTS

    private fun GoogleSignInAccount.toGoogleIdentity(): GoogleIdentity {
        val claims = idToken?.decodeJwtPayload()
        return GoogleIdentity(
            sub = claims?.optString("sub")?.takeIf { it.isNotBlank() },
            email = claims?.optString("email")?.takeIf { it.isNotBlank() } ?: email,
            emailVerified = claims?.optBoolean("email_verified"),
        )
    }

    private fun String.decodeJwtPayload(): JSONObject? {
        val payload = split('.').getOrNull(1) ?: return null
        return runCatching {
            val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            JSONObject(json)
        }.getOrNull()
    }
}
