package com.dd.took.presentation.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** 음성 메모를 AAC 파일로 녹음한다. 파일은 앱 캐시에 두고 보낸 뒤 바로 지운다 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var file: File? = null

    fun start() {
        val output = File.createTempFile("voice_", ".aac", context.cacheDir)
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioChannels(1)
            setAudioSamplingRate(16_000)
            setAudioEncodingBitRate(32_000)
            setOutputFile(output.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        file = output
    }

    /** 녹음을 끝내고 녹음된 바이트를 돌려준다. 녹음이 너무 짧아 실패하면 null */
    fun stop(): ByteArray? {
        val output = file
        val stopped = runCatching { recorder?.stop() }.isSuccess
        release()
        val bytes = if (stopped) output?.takeIf { it.length() > 0 }?.readBytes() else null
        output?.delete()
        return bytes
    }

    /** 녹음을 버린다 */
    fun cancel() {
        runCatching { recorder?.stop() }
        release()
        file?.delete()
    }

    private fun release() {
        runCatching { recorder?.release() }
        recorder = null
        file = null
    }

    companion object {
        const val MIME_TYPE = "audio/aac"
    }
}
