package com.aftabkhan.akcompanion.core.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Decodes Gemini Studio base64 24kHz 16-bit mono PCM (respecting mimeType rate=)
 * and streams via AudioTrack (USAGE_ASSISTANT, CONTENT_TYPE_SPEECH) with instant Barge-In stop.
 */
class GeminiStudioTtsPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var activeTrack: AudioTrack? = null
    @Volatile private var playJob: Job? = null
    @Volatile private var stopped = false

    fun playPcmBase64(
        base64Data: String,
        mimeType: String,
        onLevel: (Float) -> Unit,
        onComplete: () -> Unit
    ) {
        stop()
        stopped = false
        val sampleRate = parseSampleRate(mimeType)
        playJob = scope.launch {
            var completed = false
            try {
                val pcmBytes = Base64.decode(base64Data, Base64.DEFAULT)
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeTrack = track
                track.play()

                val chunkSize = 2048
                var offset = 0
                while (offset < pcmBytes.size && isActive && !stopped) {
                    val count = minOf(chunkSize, pcmBytes.size - offset)
                    val written = track.write(pcmBytes, offset, count)
                    if (written <= 0) break

                    // Real peak amplitude for live avatar/orb pulse sync
                    var peak = 0
                    var i = offset
                    while (i + 1 < offset + count) {
                        val lo = pcmBytes[i].toInt() and 0xFF
                        val hi = pcmBytes[i + 1].toInt()
                        val sample = (hi shl 8) or lo
                        val a = abs(sample)
                        if (a > peak) peak = a
                        i += 4
                    }
                    val level = (peak / 18000f).coerceIn(0.08f, 1f)
                    mainHandler.post { if (!stopped) onLevel(level) }

                    offset += count
                }
                if (!stopped) {
                    delay(180L)
                    completed = true
                }
            } catch (_: Exception) {
                completed = !stopped
            } finally {
                runCatching {
                    activeTrack?.pause()
                    activeTrack?.flush()
                    activeTrack?.stop()
                    activeTrack?.release()
                }
                activeTrack = null
                mainHandler.post {
                    onLevel(0f)
                    if (completed && !stopped) onComplete()
                }
            }
        }
    }

    fun stop() {
        stopped = true
        playJob?.cancel()
        playJob = null
        val t = activeTrack
        activeTrack = null
        if (t != null) {
            runCatching {
                t.pause()
                t.flush()
                t.stop()
                t.release()
            }
        }
    }

    fun release() = stop()

    private fun parseSampleRate(mimeType: String): Int {
        val m = Regex("rate=(\\d{4,6})", RegexOption.IGNORE_CASE).find(mimeType)
        return m?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(8000, 48000) ?: 24000
    }
}
