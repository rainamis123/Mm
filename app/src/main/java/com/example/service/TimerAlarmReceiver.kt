package com.example.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ToolboxApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates and loops an unmistakable electronic "Beep Beep Beep" alarm sound
 * on Android's ALARM audio stream until explicitly stopped by the user.
 */
object TimerBeepAlarmPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var alarmJob: Job? = null
    @Volatile private var activeTrack: AudioTrack? = null

    fun start(context: Context, playSound: Boolean, vibrate: Boolean, volumeFraction: Float) {
        stop(context)
        CaptureBridge.setTimerAlarmRinging(true)
        val appCtx = context.applicationContext

        if (vibrate) {
            runCatching {
                val pattern = longArrayOf(0, 180, 120, 180, 120, 180, 650)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(VibratorManager::class.java).defaultVibrator
                        .vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    val v = appCtx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createWaveform(pattern, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        v.vibrate(pattern, 0)
                    }
                }
            }
        }

        if (playSound) {
            val safeVolume = volumeFraction.coerceIn(0.05f, 1.0f)
            alarmJob = scope.launch {
                val sampleRate = 24000
                // Pre-build one "Beep Beep Beep" cycle (3 crisp 130ms beeps + 100ms gaps + 550ms pause)
                val pcm = buildBeepBeepBeepPcm(sampleRate, safeVolume)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val fmt = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                while (isActive && CaptureBridge.timerAlarmRinging.value) {
                    val track = runCatching {
                        AudioTrack.Builder()
                            .setAudioAttributes(attrs)
                            .setAudioFormat(fmt)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .setBufferSizeInBytes(pcm.size * 2)
                            .build()
                    }.getOrNull()

                    if (track != null) {
                        activeTrack = track
                        runCatching {
                            track.write(pcm, 0, pcm.size)
                            track.setVolume(safeVolume)
                            track.play()
                            val cycleMs = (pcm.size * 1000L) / sampleRate
                            delay(cycleMs)
                        }
                        runCatching {
                            track.stop()
                            track.release()
                        }
                        activeTrack = null
                    } else {
                        delay(500L)
                    }
                }
            }
        }
    }

    fun stop(context: Context) {
        CaptureBridge.setTimerAlarmRinging(false)
        alarmJob?.cancel()
        alarmJob = null
        activeTrack?.let { t ->
            runCatching {
                t.stop()
                t.release()
            }
        }
        activeTrack = null

        val appCtx = context.applicationContext
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appCtx.getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                (appCtx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).cancel()
            }
        }
        runCatching {
            appCtx.getSystemService(NotificationManager::class.java)
                .cancel(TimerAlarmReceiver.NOTIF_ID_TIMER)
        }
    }

    /**
     * Synthesizes a clean electronic "Beep Beep Beep" triplet (2100 Hz sine with soft attack/release).
     */
    private fun buildBeepBeepBeepPcm(sampleRate: Int, amplitude: Float): ShortArray {
        val beepSamples = (sampleRate * 0.13).toInt()
        val gapSamples = (sampleRate * 0.09).toInt()
        val pauseSamples = (sampleRate * 0.52).toInt()
        val total = beepSamples * 3 + gapSamples * 2 + pauseSamples
        val pcm = ShortArray(total)
        val freq = 2100.0
        val fadeSamples = (sampleRate * 0.012).toInt().coerceAtLeast(1)
        val peak = (Short.MAX_VALUE * 0.92 * amplitude).toDouble()

        var cursor = 0
        repeat(3) {
            for (i in 0 until beepSamples) {
                val env = when {
                    i < fadeSamples -> i.toDouble() / fadeSamples
                    i > beepSamples - fadeSamples -> (beepSamples - i).toDouble() / fadeSamples
                    else -> 1.0
                }
                val s = sin(2.0 * PI * freq * i / sampleRate) * peak * env
                pcm[cursor + i] = min(Short.MAX_VALUE.toDouble(), s).toInt().toShort()
            }
            cursor += beepSamples + gapSamples
        }
        return pcm
    }

    fun getAlarmStreamPercent(context: Context): Int {
        val am = context.getSystemService(AudioManager::class.java) ?: return 80
        val cur = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
        return (cur * 100) / max
    }
}

class TimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP_ALARM) {
            TimerBeepAlarmPlayer.stop(context)
            CaptureBridge.postToast("Timer alarm stopped")
            return
        }

        val playSound = intent.getBooleanExtra(EXTRA_SOUND, true)
        val vibrate = intent.getBooleanExtra(EXTRA_VIBRATE, true)
        val volume = intent.getFloatExtra(EXTRA_VOLUME, 0.9f)

        CaptureBridge.updateTimerState(running = false, endElapsedMs = 0L, remainingMs = 0L, paused = false)
        CaptureBridge.postToast("Time's up! Tap Stop to dismiss alarm.")

        // Start repeating audible "Beep Beep Beep" alarm + vibration loop
        TimerBeepAlarmPlayer.start(context, playSound, vibrate, volume)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPi = PendingIntent.getBroadcast(
            context,
            2004,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, ToolboxApp.CHANNEL_TIMER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Timer Finished — Beep Beep!")
            .setContentText("Tap Stop to silence the repeating alarm.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setDeleteIntent(stopPi)
            .setContentIntent(openPi)
            .addAction(0, "STOP ALARM", stopPi)
            .build()

        runCatching {
            context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID_TIMER, notif)
        }
    }

    companion object {
        const val ACTION_STOP_ALARM = "com.example.action.STOP_TIMER_ALARM"
        const val EXTRA_SOUND = "extra_sound"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_VOLUME = "extra_volume"
        const val NOTIF_ID_TIMER = 2002
        private const val REQUEST_CODE = 2003

        fun schedule(
            context: Context,
            durationMs: Long,
            sound: Boolean,
            vibrate: Boolean,
            volume: Float
        ) {
            TimerBeepAlarmPlayer.stop(context)
            val am = context.getSystemService(AlarmManager::class.java)
            val intent = Intent(context, TimerAlarmReceiver::class.java).apply {
                putExtra(EXTRA_SOUND, sound)
                putExtra(EXTRA_VIBRATE, vibrate)
                putExtra(EXTRA_VOLUME, volume)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + durationMs
            CaptureBridge.updateTimerState(running = true, endElapsedMs = triggerAt, remainingMs = durationMs, paused = false)

            // setAlarmClock reliably fires even when screen is off or in Doze mode
            val wallTrigger = System.currentTimeMillis() + durationMs
            val showIntent = Intent(context, MainActivity::class.java)
            val showPi = PendingIntent.getActivity(
                context, 2005, showIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(wallTrigger, showPi), pi)
            }.onFailure {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        }

        fun cancel(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java)
            val intent = Intent(context, TimerAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        }
    }
}
