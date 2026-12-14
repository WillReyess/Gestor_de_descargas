package com.example.gestor_de_descargas.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.gestor_de_descargas.MainActivity
import com.example.gestor_de_descargas.R

class DownloadService : Service() {

    companion object {
        const val CHANNEL_ID = "descargas_channel_id"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "ACTION_START"
        const val ACTION_UPDATE = "ACTION_UPDATE"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_COMPLETE = "ACTION_COMPLETE"

        const val EXTRA_TITULO = "EXTRA_TITULO"
        const val EXTRA_PROGRESO = "EXTRA_PROGRESO"
        const val EXTRA_VELOCIDAD = "EXTRA_VELOCIDAD"
        const val EXTRA_URI = "EXTRA_URI"
        const val EXTRA_ES_AUDIO = "EXTRA_ES_AUDIO"

        fun iniciar(context: Context, titulo: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITULO, titulo)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun actualizarProgreso(context: Context, titulo: String, progreso: Float, velocidad: String?) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITULO, titulo)
                putExtra(EXTRA_PROGRESO, progreso)
                putExtra(EXTRA_VELOCIDAD, velocidad)
            }
            context.startService(intent)
        }

        fun notificarCompletado(context: Context, titulo: String, uri: String? = null, esAudio: Boolean = false) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_COMPLETE
                putExtra(EXTRA_TITULO, titulo)
                putExtra(EXTRA_URI, uri)
                putExtra(EXTRA_ES_AUDIO, esAudio)
            }
            context.startService(intent)
        }

        fun detener(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        crearCanalNotificaciones()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val titulo = intent.getStringExtra(EXTRA_TITULO) ?: "Descargando..."
                val notif = construirNotificacion(titulo, 0, "Iniciando descarga...")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notif,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notif)
                }
            }

            ACTION_UPDATE -> {
                val titulo = intent.getStringExtra(EXTRA_TITULO) ?: "Descargando..."
                val progreso = intent.getFloatExtra(EXTRA_PROGRESO, 0f).toInt()
                val velocidad = intent.getStringExtra(EXTRA_VELOCIDAD) ?: ""
                val detalle = "$progreso% ${if (velocidad.isNotBlank()) "• $velocidad" else ""}"
                val notif = construirNotificacion(titulo, progreso, detalle)

                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, notif)
            }

            ACTION_COMPLETE -> {
                val titulo = intent.getStringExtra(EXTRA_TITULO) ?: "Descarga completada"
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val notifCompletado = NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Descarga completada")
                    .setContentText(titulo)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(obtenerPendingIntent())
                    .build()

                manager.notify(System.currentTimeMillis().toInt(), notifCompletado)
                Toast.makeText(applicationContext, "Descarga completada: $titulo", Toast.LENGTH_LONG).show()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun construirNotificacion(titulo: String, progreso: Int, detalle: String): android.app.Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(detalle)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(100, progreso, false)
            .setContentIntent(obtenerPendingIntent())
            .build()
    }

    private fun obtenerPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun crearCanalNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CHANNEL_ID,
                "Descargas en curso",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el progreso de las descargas en segundo plano"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(canal)
        }
    }
}
