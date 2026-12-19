package com.migimnasio.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.migimnasio.R
import com.migimnasio.ui.MainActivity

class TimerForegroundService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var endElapsedRealtime = 0L
    private var toneGenerator: ToneGenerator? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                endElapsedRealtime = intent.getLongExtra(EXTRA_END_ELAPSED_REALTIME, 0L)
                if (endElapsedRealtime <= SystemClock.elapsedRealtime()) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                val notification = buildNotification(remainingSeconds())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                handler.removeCallbacks(tickRunnable)
                handler.post(tickRunnable)
            }

            ACTION_STOP -> {
                handler.removeCallbacks(tickRunnable)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        toneGenerator?.release()
        toneGenerator = null
        super.onDestroy()
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            val remaining = endElapsedRealtime - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                finishCountdown()
                return
            }
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification(remainingSeconds()))
            handler.postDelayed(this, NOTIFICATION_UPDATE_MS)
        }
    }

    private fun remainingSeconds(): Int =
        ((endElapsedRealtime - SystemClock.elapsedRealtime() + 999L) / 1000L)
            .coerceAtLeast(0L)
            .toInt()

    private fun buildNotification(seconds: Int): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Cuenta atrás · ${formatRemaining(seconds)}")
            .setContentIntent(openAppIntent)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
    }

    private fun finishCountdown() {
        handler.removeCallbacks(tickRunnable)
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).notify(
            FINISHED_NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("¡Tiempo de descanso terminado!")
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .build()
        )
        playAlert()
        handler.postDelayed({ stopSelf() }, ALERT_RELEASE_DELAY_MS)
    }

    private fun playAlert() {
        val generator = ToneGenerator(AudioManager.STREAM_ALARM, 80)
        toneGenerator = generator
        val toneTimes = longArrayOf(0L, 300L, 600L)
        toneTimes.forEach { delay ->
            handler.postDelayed(
                { generator.startTone(ToneGenerator.TONE_PROP_BEEP, ALERT_TONE_DURATION_MS) },
                delay
            )
        }
        handler.postDelayed(
            {
                if (toneGenerator === generator) {
                    generator.release()
                    toneGenerator = null
                }
            },
            ALERT_RELEASE_DELAY_MS
        )

        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 200, 100, 200), -1)
            )
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Cuenta atrás",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Temporizador de descanso en curso"
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun formatRemaining(seconds: Int): String =
        "%02d:%02d".format(seconds / 60, seconds % 60)

    companion object {
        private const val CHANNEL_ID = "countdown_timer"
        private const val NOTIFICATION_ID = 1001
        private const val FINISHED_NOTIFICATION_ID = 1002
        private const val NOTIFICATION_UPDATE_MS = 1000L
        private const val ALERT_TONE_DURATION_MS = 180
        private const val ALERT_RELEASE_DELAY_MS = 1000L
        private const val ACTION_START = "com.migimnasio.timer.START"
        private const val ACTION_STOP = "com.migimnasio.timer.STOP"
        private const val EXTRA_END_ELAPSED_REALTIME = "end_elapsed_realtime"

        fun start(context: Context, endElapsedRealtime: Long) {
            val intent = Intent(context, TimerForegroundService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_END_ELAPSED_REALTIME, endElapsedRealtime)
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, TimerForegroundService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
