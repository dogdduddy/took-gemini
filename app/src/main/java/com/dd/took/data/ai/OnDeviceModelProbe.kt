package com.dd.took.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.OnDeviceModelOption
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI

/**
 * 이 기기에서 쓸 수 있는 온디바이스 모델(Gemini Nano)을 범주별로 확인한다.
 * STABLE은 정식 모델(예: nano-v3), PREVIEW/PREVIEW_FAST는 미리보기 모델(예: nano-v4-full/fast)이다.
 */
@OptIn(PublicPreviewAPI::class)
object OnDeviceModelProbe {
    const val TAG = "TookAI"

    data class Result(val option: String, val status: String, val modelName: String?)

    suspend fun probe(): List<Result> = listOf(
        "STABLE" to OnDeviceModelOption.STABLE,
        "PREVIEW" to OnDeviceModelOption.PREVIEW,
        "PREVIEW_FAST" to OnDeviceModelOption.PREVIEW_FAST,
    ).map { (label, option) ->
        try {
            val extension = Firebase.ai(backend = GenerativeBackend.googleAI())
                .generativeModel(
                    modelName = HybridAiConfig.CLOUD_TEXT_MODEL,
                    onDeviceConfig = OnDeviceConfig(
                        mode = InferenceMode.ONLY_ON_DEVICE,
                        modelOption = option,
                    ),
                )
                .onDeviceExtension
            if (extension == null) {
                Result(label, "NO_EXTENSION", null)
            } else {
                val status = extension.checkStatus().toString()
                val name = runCatching { extension.getModelName() }.getOrNull()
                Result(label, status, name)
            }
        } catch (e: Exception) {
            Result(label, "ERROR: ${e.javaClass.simpleName}: ${e.message}", null)
        }
    }

    suspend fun logProbe() {
        probe().forEach {
            Log.i(TAG, "on-device ${it.option}: status=${it.status} model=${it.modelName}")
        }
    }
}
