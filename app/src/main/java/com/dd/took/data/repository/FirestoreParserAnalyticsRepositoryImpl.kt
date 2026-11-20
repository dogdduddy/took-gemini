package com.dd.took.data.repository

import com.dd.took.BuildConfig
import com.dd.took.data.local.UserPreferences
import com.dd.took.di.ApplicationScope
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.repository.ParserAnalyticsRepository
import com.dd.took.util.PiiMasker
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class FirestoreParserAnalyticsRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val userPreferences: UserPreferences,
    private val piiMasker: PiiMasker,
    @ApplicationScope private val externalScope: CoroutineScope,
) : ParserAnalyticsRepository {

    companion object {
        private const val SAMPLE_RATE_SUCCESS = 1.0
        private const val COLLECTION_PARSE_FAILURES = "parse_failures"
        private const val COLLECTION_PARSE_SUCCESS = "parse_success"
        private const val COLLECTION_CALENDAR_CONTEXT = "calendar_context"
        private const val COLLECTION_SUSPICIOUS_COMPLETIONS = "suspicious_completions"
        private const val COLLECTION_PARSER_UNMATCHED = "parser_unmatched"

        /** 개인정보 처리방침의 보관 기간(3개월). Firestore TTL 정책이 FIELD_EXPIRE_AT을 보고 지운다 */
        private const val RETENTION_MONTHS = 3
        private const val FIELD_EXPIRE_AT = "expire_at"
    }

    private suspend fun shouldLog(): Boolean {
        return try {
            userPreferences.settings.first().anonymousLogCollectionEnabled
        } catch (_: Exception) {
            false
        }
    }

    private fun baseDocument(): Map<String, Any> = mapOf(
        "parser_version" to BuildConfig.PARSER_VERSION,
        "app_version" to BuildConfig.VERSION_NAME,
        "locale" to "ko_KR",
        "timestamp" to FieldValue.serverTimestamp(),
        "hour_of_day" to Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        // 만료 시각: 저장 시점 + 3개월. 이 시각이 지나면 TTL 정책이 문서를 삭제한다
        FIELD_EXPIRE_AT to Calendar.getInstance().apply { add(Calendar.MONTH, RETENTION_MONTHS) }.time,
    )

    override suspend fun logParseFailure(
        rawInput: String,
        failureReason: String,
        matchedHint: String?,
    ) = silentSend {
        if (!shouldLog()) return@silentSend
        val doc = baseDocument() + mapOf(
            "raw_input" to piiMasker.mask(rawInput),
            "failure_reason" to failureReason,
            "matched_hint" to (matchedHint ?: ""),
            "input_length" to rawInput.length,
        )
        firestore.collection(COLLECTION_PARSE_FAILURES).add(doc)
    }

    override suspend fun logParseSuccess(
        rawInput: String,
        parsedTitle: String,
        matchedSegment: String?,
        matchedPattern: String?,
        scheduledAt: Long?,
        hasRecurrence: Boolean,
    ) = silentSend {
        if (!shouldLog()) return@silentSend
        if (Random.nextDouble() >= SAMPLE_RATE_SUCCESS) return@silentSend
        val doc = baseDocument() + mapOf(
            "raw_input" to piiMasker.mask(rawInput),
            "parsed_title" to piiMasker.mask(parsedTitle),
            "matched_segment" to (matchedSegment ?: ""),
            "matched_pattern" to (matchedPattern ?: ""),
            "has_scheduled_at" to (scheduledAt != null),
            "has_recurrence" to hasRecurrence,
        )
        firestore.collection(COLLECTION_PARSE_SUCCESS).add(doc)
    }

    override suspend fun logCalendarContext(
        rawInput: String,
        matchedPattern: String,
        success: Boolean,
        failReason: String?,
    ) = silentSend {
        if (!shouldLog()) return@silentSend
        val doc = baseDocument() + mapOf(
            "raw_input" to piiMasker.mask(rawInput),
            "matched_pattern" to matchedPattern,
            "success" to success,
            "fail_reason" to (failReason ?: ""),
        )
        firestore.collection(COLLECTION_CALENDAR_CONTEXT).add(doc)
    }

    override suspend fun logSuspiciousQuickComplete(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long?,
        parserUsed: ParserType,
        completionLatencyMs: Long,
        nagCount: Int,
    ) = silentSend {
        if (!shouldLog()) return@silentSend
        val doc = baseDocument() + mapOf(
            "raw_input" to piiMasker.mask(rawInput),
            "parsed_title" to piiMasker.mask(parsedTitle),
            "had_scheduled_at" to (scheduledAt != null),
            "scheduled_in_future" to (scheduledAt != null && scheduledAt > System.currentTimeMillis() + 60_000),
            "parser_used" to parserUsed.name,
            "completion_latency_ms" to completionLatencyMs,
            "nag_count" to nagCount,
        )
        firestore.collection(COLLECTION_SUSPICIOUS_COMPLETIONS).add(doc)
    }

    override suspend fun logParserUnmatched(
        rawInput: String,
    ) = silentSend {
        if (!shouldLog()) return@silentSend
        val doc = baseDocument() + mapOf(
            "raw_input" to piiMasker.mask(rawInput),
            "input_length" to rawInput.length,
        )
        firestore.collection(COLLECTION_PARSER_UNMATCHED).add(doc)
    }

    /**
     * 로그 전송은 일정 등록과 완전히 분리한다: 앱 수명 주기 스코프에서 따로 실행하고
     * 호출한 쪽은 기다리지 않는다. Firestore 쓰기는 서버에 반영될 때까지 끝나지 않으므로
     * (오프라인이면 무기한) 결과도 기다리지 않는다. 오프라인 쓰기는 SDK가 보관했다가 보낸다.
     */
    private fun silentSend(block: suspend () -> Unit) {
        externalScope.launch {
            try {
                block()
            } catch (_: Exception) {
                // 로그 실패는 앱 동작에 영향 없음
            }
        }
    }
}
