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

/**
 * Servicio en primer plano: mantiene la cuenta atrás aunque salgas de la app.
 * Android exige mostrar una notificación mientras está activo.
 */
class TimerForegroundService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var endElapsedRealtime = 0L
    private var toneGenerator: ToneGenerator? = null

    // Se llama una vez al crear el servicio.
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    // Se ejecuta cada vez que alguien envía una orden al servicio (iniciar o parar).
    // START_NOT_STICKY: si el sistema lo cierra, no lo reinicia solo.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                // Si quedaba un aviso anterior sonando, se corta antes de empezar otra cuenta atrás.
                stopAlert()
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
                stopAlert()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    // null: nadie se "enlaza" a este servicio, solo se le envían órdenes.
    override fun onBind(intent: Intent?): IBinder? = null

    // Cancela las tareas pendientes y libera el sonido.
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        toneGenerator?.release()
        toneGenerator = null
        super.onDestroy()
    }

    // Tarea que se vuelve a programar cada segundo con Handler para actualizar la notificación.
    // Calcula el tiempo restante a partir del instante final, así no acumula retrasos.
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

    // Sumar 999 ms antes de dividir redondea hacia arriba.
    private fun remainingSeconds(): Int =
        ((endElapsedRealtime - SystemClock.elapsedRealtime() + 999L) / 1000L)
            .coerceAtLeast(0L)
            .toInt()

    // Notificación fija y silenciosa. El PendingIntent abre la app al tocarla.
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

    // Al llegar a cero: cambia la notificación, avisa y detiene el servicio.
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

    // Serie larga de pitidos (unos 5 segundos) y vibración a juego (en milisegundos).
    private fun playAlert() {
        val generator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        toneGenerator = generator
        repeat(ALERT_BEEP_COUNT) { index ->
            handler.postDelayed(
                { generator.startTone(ToneGenerator.TONE_PROP_BEEP, ALERT_TONE_DURATION_MS) },
                index * ALERT_BEEP_INTERVAL_MS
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

        val vibrator = getVibrator()
        if (vibrator.hasVibrator()) {
            // Posición 0: espera inicial; impares: vibra 300 ms; pares: pausa 200 ms.
            val pattern = LongArray(ALERT_BEEP_COUNT * 2 + 1) { i ->
                when {
                    i == 0 -> 0L
                    i % 2 == 1 -> 300L
                    else -> 200L
                }
            }
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    private fun getVibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

    // Corta al instante los pitidos y la vibración pendientes, y quita el aviso de "terminado".
    // removeCallbacksAndMessages(null) también cancela el stopSelf programado y la actualización
    // de la notificación, así que solo se llama al parar o al empezar una cuenta atrás nueva.
    private fun stopAlert() {
        handler.removeCallbacksAndMessages(null)
        toneGenerator?.release()
        toneGenerator = null
        getVibrator().cancel()
        getSystemService(NotificationManager::class.java).cancel(FINISHED_NOTIFICATION_ID)
    }

    // Desde Android 8 toda notificación necesita un canal.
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

    // Segundos en formato mm:ss.
    private fun formatRemaining(seconds: Int): String =
        "%02d:%02d".format(seconds / 60, seconds % 60)

    companion object {
        private const val CHANNEL_ID = "countdown_timer"
        private const val NOTIFICATION_ID = 1001
        private const val FINISHED_NOTIFICATION_ID = 1002
        private const val NOTIFICATION_UPDATE_MS = 1000L
        private const val ALERT_TONE_DURATION_MS = 250
        private const val ALERT_BEEP_COUNT = 10
        private const val ALERT_BEEP_INTERVAL_MS = 500L
        private const val ALERT_RELEASE_DELAY_MS = ALERT_BEEP_COUNT * ALERT_BEEP_INTERVAL_MS + 500L
        private const val ACTION_START = "com.migimnasio.timer.START"
        private const val ACTION_STOP = "com.migimnasio.timer.STOP"
        private const val EXTRA_END_ELAPSED_REALTIME = "end_elapsed_realtime"

        // Un `Intent` es el mensaje que lleva la orden y sus datos (extras) al servicio.
        // elapsedRealtime cuenta desde el arranque del móvil y no cambia si se ajusta la hora.
        fun start(context: Context, endElapsedRealtime: Long) {
            val intent = Intent(context, TimerForegroundService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_END_ELAPSED_REALTIME, endElapsedRealtime)
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        // Envía la orden de parar.
        fun stop(context: Context) {
            context.startService(
                Intent(context, TimerForegroundService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
