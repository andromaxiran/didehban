package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.AlarmTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin

class AlarmPlayer(private val context: Context) {

    private val isPlaying = AtomicBoolean(false)

    suspend fun playAlert(tone: AlarmTone, vibrate: Boolean) {
        if (vibrate) {
            triggerVibration()
        }
        if (!isPlaying.compareAndSet(false, true)) return
        withContext(Dispatchers.Default) {
            try {
                val sampleRate = 22050
                val durationSec = 1.6f
                val totalSamples = (sampleRate * durationSec).toInt()
                val buffer = ShortArray(totalSamples)

                var phase = 0.0
                for (i in 0 until totalSamples) {
                    val t = i.toFloat() / sampleRate
                    val sample = when (tone) {
                        AlarmTone.SIREN -> {
                            val freq = 720.0 + 480.0 * sin(2.0 * PI * 3.0 * t)
                            phase += 2.0 * PI * freq / sampleRate
                            sin(phase) * 0.85
                        }
                        AlarmTone.BEEP -> {
                            val cycle = (t * 5.0) % 1.0
                            val envelope = if (cycle < 0.55) 1.0 else 0.0
                            phase += 2.0 * PI * 1480.0 / sampleRate
                            sin(phase) * envelope * 0.85
                        }
                        AlarmTone.BELL -> {
                            val hit = (t * 2.5) % 1.0
                            val decay = kotlin.math.exp(-hit * 6.0)
                            val f1 = sin(2.0 * PI * 1050.0 * t)
                            val f2 = 0.45 * sin(2.0 * PI * 2100.0 * t)
                            (f1 + f2) * decay * 0.65
                        }
                    }
                    // Smooth fade in/out to avoid speaker pops
                    val edgeFade = when {
                        i < 400 -> i / 400f
                        i > totalSamples - 400 -> (totalSamples - i) / 400f
                        else -> 1f
                    }
                    buffer[i] = (sample * edgeFade * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }

                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep((durationSec * 1000L).toLong() + 100L)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore audio hardware failures gracefully
            } finally {
                isPlaying.set(false)
            }
        }
    }

    private fun triggerVibration() {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val timings = longArrayOf(0, 260, 120, 260, 120, 420)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, -1)
                }
            }
        }
    }
}
