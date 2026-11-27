package com.migimnasio.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Servicio en primer plano del temporizador. Esqueleto de la Fase 0;
 * la lógica real (notificación silenciosa, aviso y vibración) llega en la Fase 3.
 */
class TimerForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
