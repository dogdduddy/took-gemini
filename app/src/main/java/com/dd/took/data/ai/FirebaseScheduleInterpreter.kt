package com.dd.took.data.ai

import android.util.Log
import com.dd.took.data.local.UserPreferences
import com.dd.took.di.ApplicationScope
import com.dd.took.domain.ai.AiSource
import com.dd.took.domain.ai.AiStatus
import com.dd.took.domain.ai.InferenceRoute
import com.dd.took.domain.ai.InterpretedItem
import com.dd.took.domain.ai.Interpretation
import com.dd.took.domain.ai.OnDeviceState
import com.dd.took.domain.ai.ScheduleInterpreter
import com.dd.took.domain.later.LaterPlanItem
import com.dd.took.domain.later.LaterPlanRequest
import com.dd.took.domain.ai.MediaInterpretation
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.InferenceSource
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.OnDeviceModelOption
import com.google.firebase.ai.OnDeviceModelStatus
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase AI Logic 하이브리드 추론으로 일정 문장을 해석한다.
 *
 * - 온디바이스 모델(Gemini Nano)이 있으면 기기에서 해석한다. 문장이 기기를 떠나지 않는다.
 * - 없으면 클라우드 Gemini로 넘어간다 (설정에서 끌 수 있다).
 * - 둘 다 안 되면 null을 돌려주고, 호출한 쪽이 기존 took-parser 결과를 쓴다.
 */
@OptIn(PublicPreviewAPI::class)
@Singleton
class FirebaseScheduleInterpreter @Inject constructor(
    private val userPreferences: UserPreferences,
    @ApplicationScope private val appScope: CoroutineScope,
) : ScheduleInterpreter {

    private data class OnDeviceChoice(
        val option: OnDeviceModelOption?,
        val state: OnDeviceState,
        val modelName: String?,
        val checkedAt: Long,
    )

    private val mutex = Mutex()
    private var choice: OnDeviceChoice? = null
    private val models = ConcurrentHashMap<Pair<OnDeviceModelOption?, InferenceMode>, GenerativeModel>()
    @Volatile private var downloadStarted = false

    private val _status = MutableStateFlow(AiStatus())
    val status: StateFlow<AiStatus> = _status

    /** 앱 시작 때 호출: 온디바이스 모델을 확인하고, 받을 수 있으면 받기 시작하고, 있으면 메모리에 올려 둔다 */
    fun prepare() {
        appScope.launch {
            runCatching {
                val current = mutex.withLock { chooseOnDevice(force = true) }
                if (current.state == OnDeviceState.AVAILABLE) {
                    current.option?.let { onDeviceModel(it).onDeviceExtension?.warmUp() }
                }
            }.onFailure { Log.w(TAG, "prepare failed", it) }
        }
    }

    override suspend fun interpret(input: String, route: InferenceRoute): Interpretation? {
        val cloudAllowed = userPreferences.settings.first().cloudAiEnabled
        val generativeModel: GenerativeModel
        val modelLabel: String
        when (route) {
            InferenceRoute.CLOUD_ONLY -> {
                if (!cloudAllowed) return null
                generativeModel = cloudModel()
                modelLabel = "cloud only"
            }
            InferenceRoute.HYBRID -> {
                val current = mutex.withLock { chooseOnDevice(force = false) }
                val onDeviceReady = current.state == OnDeviceState.AVAILABLE
                if (!onDeviceReady && !cloudAllowed) return null
                generativeModel = hybridModel(current.option, cloudAllowed)
                modelLabel = current.modelName ?: "cloud"
            }
        }

        return try {
            val response = generativeModel
                .generateObject(ScheduleIntentList.firebaseAISchema(), SchedulePrompt.build(input))
            val intents = response.getObject()?.items ?: return null
            val source = if (response.response.inferenceSource == InferenceSource.ON_DEVICE) {
                AiSource.ON_DEVICE
            } else {
                AiSource.CLOUD
            }
            Log.i(TAG, "interpreted by $source ($modelLabel): ${intents.size} item(s)")
            Interpretation(items = intents.map { it.toItem() }, source = source)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "interpret failed: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    private fun ScheduleIntent.toItem() = InterpretedItem(title = title, timeExpression = timeExpression)

    override suspend fun interpretAudio(audio: ByteArray, mimeType: String): MediaInterpretation? {
        if (!userPreferences.settings.first().cloudAiEnabled) return null
        return try {
            val request = content {
                inlineData(audio, mimeType)
                text(SchedulePrompt.buildForAudio())
            }
            // 온디바이스 모델은 음성 입력을 받지 못한다. 음성은 항상 클라우드 모델이 처리한다.
            val intent = cloudModel()
                .generateObject(VoiceScheduleIntent.firebaseAISchema(), request)
                .getObject() ?: return null
            if (intent.transcript.isBlank() && intent.items.isEmpty()) return null
            MediaInterpretation(
                text = intent.transcript,
                interpretation = Interpretation(intent.items.map { it.toItem() }, AiSource.CLOUD),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "interpretAudio failed: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    override suspend fun interpretImage(image: ByteArray, mimeType: String): MediaInterpretation? {
        if (!userPreferences.settings.first().cloudAiEnabled) return null
        return try {
            val request = content {
                inlineData(image, mimeType)
                text(SchedulePrompt.buildForImage())
            }
            val intent = cloudModel()
                .generateObject(ImageScheduleIntent.firebaseAISchema(), request)
                .getObject() ?: return null
            if (intent.items.isEmpty()) return null
            MediaInterpretation(
                text = intent.note,
                interpretation = Interpretation(intent.items.map { it.toItem() }, AiSource.CLOUD),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "interpretImage failed: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    override suspend fun planLater(request: LaterPlanRequest, inForeground: Boolean): List<LaterPlanItem>? {
        val cloudAllowed = userPreferences.settings.first().cloudAiEnabled
        // 온디바이스 추론은 포그라운드에서만 된다. 백그라운드(밤에 미리 준비)에서는 클라우드만 쓴다.
        val onDevice = if (inForeground) {
            mutex.withLock { chooseOnDevice(force = false) }.takeIf { it.state == OnDeviceState.AVAILABLE }
        } else {
            null
        }
        val generativeModel = when {
            // 여러 일정과 과거 기록을 함께 봐야 해서 클라우드를 먼저 쓰고, 오프라인이면 온디바이스로 넘어간다
            cloudAllowed && onDevice != null -> model(onDevice.option, InferenceMode.PREFER_IN_CLOUD)
            cloudAllowed -> model(option = null, mode = InferenceMode.ONLY_IN_CLOUD)
            onDevice != null -> model(onDevice.option, InferenceMode.ONLY_ON_DEVICE)
            else -> return null
        }
        return try {
            val response = generativeModel
                .generateObject(LaterPlanIntent.firebaseAISchema(), LaterPlanPrompt.build(request))
            Log.i(TAG, "later plan by ${response.response.inferenceSource}")
            response.getObject()?.suggestions?.map { LaterPlanItem(it.taskNumber, it.timeExpression, it.reason) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "planLater failed: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    /** [option]이 null이면 온디바이스 모델 범주를 지정하지 않는다 (클라우드 전용 호출) */
    private fun model(option: OnDeviceModelOption?, mode: InferenceMode): GenerativeModel =
        models.getOrPut(option to mode) {
            Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = HybridAiConfig.CLOUD_TEXT_MODEL,
                onDeviceConfig = if (option != null) {
                    OnDeviceConfig(mode = mode, modelOption = option)
                } else {
                    OnDeviceConfig(mode = mode)
                },
            )
        }

    /** 일정 해석용: 온디바이스 우선. 온디바이스 모델이 없으면 클라우드만, 클라우드가 꺼져 있으면 온디바이스만 */
    private fun hybridModel(option: OnDeviceModelOption?, cloudAllowed: Boolean): GenerativeModel = model(
        option,
        when {
            option == null -> InferenceMode.ONLY_IN_CLOUD
            cloudAllowed -> InferenceMode.PREFER_ON_DEVICE
            else -> InferenceMode.ONLY_ON_DEVICE
        },
    )

    private fun cloudModel(): GenerativeModel = model(option = null, mode = InferenceMode.ONLY_IN_CLOUD)

    private fun onDeviceModel(option: OnDeviceModelOption): GenerativeModel = model(option, InferenceMode.ONLY_ON_DEVICE)

    /**
     * 쓸 온디바이스 모델 범주를 고른다. 빠른 미리보기 모델(Nano 4 Fast) → 미리보기 모델(Nano 4) → 정식 모델 순.
     * 준비된 모델이 없으면 1분마다 다시 확인한다 (다운로드가 끝났을 수 있다).
     */
    private suspend fun chooseOnDevice(force: Boolean): OnDeviceChoice {
        val cached = choice
        val now = System.currentTimeMillis()
        if (cached != null && !force &&
            (cached.state == OnDeviceState.AVAILABLE || now - cached.checkedAt < RECHECK_INTERVAL_MS)
        ) {
            return cached
        }

        var downloadable: OnDeviceModelOption? = null
        var downloading: OnDeviceModelOption? = null
        var available: OnDeviceChoice? = null
        for (option in ON_DEVICE_PREFERENCE) {
            val extension = runCatching { onDeviceModel(option).onDeviceExtension }.getOrNull() ?: continue
            when (runCatching { extension.checkStatus() }.getOrNull()) {
                OnDeviceModelStatus.AVAILABLE -> {
                    val name = runCatching { extension.getModelName() }.getOrNull()
                    available = OnDeviceChoice(option, OnDeviceState.AVAILABLE, name, now)
                }
                OnDeviceModelStatus.DOWNLOADABLE -> if (downloadable == null) downloadable = option
                OnDeviceModelStatus.DOWNLOADING -> if (downloading == null) downloading = option
                else -> Unit
            }
            if (available != null) break
        }

        val result = available ?: when {
            downloading != null -> OnDeviceChoice(downloading, OnDeviceState.DOWNLOADING, null, now)
            downloadable != null -> {
                startDownload(downloadable)
                OnDeviceChoice(downloadable, OnDeviceState.DOWNLOADING, null, now)
            }
            else -> OnDeviceChoice(null, OnDeviceState.UNAVAILABLE, null, now)
        }
        choice = result
        _status.value = AiStatus(onDeviceModel = result.modelName, onDeviceState = result.state)
        Log.i(TAG, "on-device: state=${result.state} option=${result.option} model=${result.modelName}")
        return result
    }

    private fun startDownload(option: OnDeviceModelOption) {
        if (downloadStarted) return
        downloadStarted = true
        appScope.launch {
            runCatching {
                onDeviceModel(option).onDeviceExtension?.download()?.collect { }
            }.onFailure { Log.w(TAG, "on-device model download failed", it) }
            downloadStarted = false
        }
    }

    private companion object {
        const val TAG = "TookAI"
        const val RECHECK_INTERVAL_MS = 60_000L
        val ON_DEVICE_PREFERENCE = listOf(
            OnDeviceModelOption.PREVIEW_FAST,
            OnDeviceModelOption.PREVIEW,
            OnDeviceModelOption.STABLE,
        )
    }
}
