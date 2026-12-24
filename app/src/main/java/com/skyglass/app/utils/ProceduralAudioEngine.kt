package com.skyglass.app.utils

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.*
import kotlin.random.Random

class ProceduralAudioEngine {
    private var audioTrack: AudioTrack? = null
    private var job: Job? = null

    fun start(scope: CoroutineScope, sleepMinutes: Int = 30) {
        stop()
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(minBuf)
            .build().apply { play() }

        job = scope.launch(Dispatchers.Default) {
            val buffer = ShortArray(minBuf / 2)
            var b0 = 0.0
            val totalMs = sleepMinutes * 60_000L
            val startMs = System.currentTimeMillis()
            while (isActive) {
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed >= totalMs) break
                val fade = ((totalMs - elapsed).toDouble() / 10_000.0).coerceIn(0.0, 1.0)
                for (i in buffer.indices) {
                    val white = Random.nextDouble(-1.0, 1.0)
                    b0 = 0.997 * b0 + white * 0.055
                    buffer[i] = (b0 * fade * 12000).toInt().coerceIn(-32768, 32767).toShort()
                }
                audioTrack?.write(buffer, 0, buffer.size)
            }
            stop()
        }
    }

    fun stop() {
        job?.cancel()
        audioTrack?.run { stop(); release() }
        audioTrack = null
    }
}
