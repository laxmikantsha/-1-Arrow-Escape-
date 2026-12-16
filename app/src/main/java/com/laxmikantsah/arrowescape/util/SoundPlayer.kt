package com.laxmikantsah.arrowescape.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Runtime PCM synthesizer for Arrow Escape's 4 feedback tones.
 * Uses [AudioTrack] with [AudioAttributes.USAGE_GAME] so system media volume is respected
 * without bundling any audio asset files.
 */
class SoundPlayer {

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    private val tapBuffer: ShortArray by lazy { synthesizeTone(freqHz = 660.0, durationMs = 60, amplitude = 0.25) }
    private val clearAllBuffer: ShortArray by lazy { synthesizeTone(freqHz = 880.0, durationMs = 120, amplitude = 0.28) }
    private val errorBuffer: ShortArray by lazy { synthesizeTone(freqHz = 180.0, durationMs = 120, amplitude = 0.30) }
    private val winBuffer: ShortArray by lazy { synthesizeArpeggio() }

    @Volatile
    private var released = false

    fun playTap(enabled: Boolean) {
        if (!enabled || released) return
        playBufferAsync(tapBuffer)
    }

    fun playClearAll(enabled: Boolean) {
        if (!enabled || released) return
        playBufferAsync(clearAllBuffer)
    }

    fun playError(enabled: Boolean) {
        if (!enabled || released) return
        playBufferAsync(errorBuffer)
    }

    fun playWin(enabled: Boolean) {
        if (!enabled || released) return
        playBufferAsync(winBuffer)
    }

    fun release() {
        released = true
        executor.shutdownNow()
    }

    private fun playBufferAsync(pcm: ShortArray) {
        if (executor.isShutdown) return
        executor.execute {
            if (released) return@execute
            try {
                val byteCount = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (pcm.size * 1000L / sampleRate) + 30L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Gracefully ignore audio hardware unavailability (e.g., unit tests or muted devices).
            }
        }
    }

    private fun synthesizeTone(freqHz: Double, durationMs: Int, amplitude: Double): ShortArray {
        val totalSamples = (sampleRate * durationMs) / 1000
        val fadeSamples = min((sampleRate * 6) / 1000, totalSamples / 3).coerceAtLeast(1)
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val env = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val sample = sin(2.0 * PI * freqHz * i / sampleRate) * amplitude * env
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(): ShortArray {
        val n1 = synthesizeTone(523.25, 85, 0.25) // C5
        val n2 = synthesizeTone(659.25, 85, 0.25) // E5
        val n3 = synthesizeTone(783.99, 130, 0.28) // G5
        return ShortArray(n1.size + n2.size + n3.size).apply {
            n1.copyInto(this, 0)
            n2.copyInto(this, n1.size)
            n3.copyInto(this, n1.size + n2.size)
        }
    }
}
