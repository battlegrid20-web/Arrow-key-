package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile private var mutedForAd: Boolean = false

    private val tapPcm by lazy { synthTone(520.0, 0.06, 0.25, decay = 38.0) }
    private val slidePcm by lazy { synthSweep(380.0, 880.0, 0.19, 0.28) }
    private val errorPcm by lazy { synthBuzz(145.0, 0.16, 0.35) }
    private val starPopPcm by lazy { synthTone(784.0, 0.14, 0.32, decay = 18.0) }
    private val clickPcm by lazy { synthTone(640.0, 0.04, 0.2, decay = 48.0) }
    private val winPcm by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), 0.11, 0.32) }
    private val sunPcm by lazy { synthArpeggio(listOf(440.0, 554.37, 659.25, 880.0), 0.13, 0.34) }

    fun playTap() = playClip(tapPcm)
    fun playSlideOut() = playClip(slidePcm)
    fun playError() = playClip(errorPcm)
    fun playStarPop() = playClip(starPopPcm)
    fun playClick() = playClip(clickPcm)
    fun playLevelComplete() = playClip(winPcm)
    fun playStreakSun() = playClip(sunPcm)

    fun setAdMuted(muted: Boolean) {
        mutedForAd = muted
        if (muted) stopAmbientMusic()
    }

    fun startAmbientMusic() {
        if (!musicEnabled || mutedForAd || musicJob?.isActive == true) return
        val notes = listOf(261.63, 293.66, 329.63, 392.00, 440.00, 392.00, 329.63, 293.66)
        musicJob = scope.launch {
            var idx = 0
            while (isActive) {
                if (musicEnabled && !mutedForAd) {
                    val pcm = synthTone(notes[idx % notes.size], 0.65, 0.08, decay = 4.2)
                    playRawSync(pcm)
                    idx++
                }
                delay(750L)
            }
        }
    }

    fun stopAmbientMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        stopAmbientMusic()
    }

    private fun playClip(pcm: ShortArray) {
        if (!soundEnabled || mutedForAd) return
        scope.launch {
            playRawSync(pcm)
        }
    }

    private fun playRawSync(pcm: ShortArray) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val byteLen = pcm.size * 2
            val bufSize = maxOf(minBuf, byteLen)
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufSize)
                .build()

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L / sampleRate) + 40L
                Thread.sleep(durationMs)
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    private fun synthTone(freq: Double, seconds: Double, gain: Double, decay: Double): ShortArray {
        val count = (sampleRate * seconds).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-decay * t) * (1.0 - exp(-220.0 * t))
            val sample = sin(2.0 * PI * freq * t) * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthSweep(startFreq: Double, endFreq: Double, seconds: Double, gain: Double): ShortArray {
        val count = (sampleRate * seconds).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * progress)
            val sample = sin(phase) * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthBuzz(freq: Double, seconds: Double, gain: Double): ShortArray {
        val count = (sampleRate * seconds).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-14.0 * t)
            val wave = sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * freq * 1.5 * t)
            val sample = wave * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthArpeggio(freqs: List<Double>, noteSec: Double, gain: Double): ShortArray {
        val noteLen = (sampleRate * noteSec).toInt()
        val out = ShortArray(noteLen * freqs.size)
        freqs.forEachIndexed { nIdx, freq ->
            val clip = synthTone(freq, noteSec, gain, decay = 11.0)
            clip.copyInto(out, destinationOffset = nIdx * noteLen)
        }
        return out
    }
}

class HapticController(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile var enabled: Boolean = true

    fun pulseLight() = vibrate(18L, 80)
    fun pulseError() = vibrate(55L, 180)
    fun pulseSuccess() = vibrate(35L, 140)

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }
}
