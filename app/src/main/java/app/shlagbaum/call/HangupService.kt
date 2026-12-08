package app.shlagbaum.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.shlagbaum.R

/**
 * Короткий foreground-сервис на время звонка.
 * Пока звонилка на экране, наше приложение в фоне, и Android «замораживает» его процесс:
 * обычный таймер не срабатывает и трубка не кладётся. Сервис держит процесс живым
 * и через заданное время завершает вызов.
 */
class HangupService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val hangup = Runnable {
        Caller.endCallNow(this)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val delayMs = intent?.getLongExtra(EXTRA_DELAY_MS, 8000L) ?: 8000L
        val name = intent?.getStringExtra(EXTRA_NAME).orEmpty()
        startInForeground(name)
        handler.removeCallbacks(hangup)
        handler.postDelayed(hangup, delayMs)
        return START_NOT_STICKY
    }

    private fun startInForeground(name: String) {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Звонок на шлагбаум", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Показывается несколько секунд, пока идёт звонок"
                    setShowBadge(false)
                },
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_barrier)
            .setContentTitle(if (name.isBlank()) "Открываю шлагбаум" else "Открываю «$name»")
            .setContentText("Звонок завершится автоматически")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    // Лимит shortService (3 мин) — сюда не дойдём, но обязаны обработать.
    override fun onTimeout(startId: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(hangup)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "hangup"
        private const val NOTIFICATION_ID = 42
        private const val EXTRA_DELAY_MS = "delay_ms"
        private const val EXTRA_NAME = "name"

        /** true — сервис запущен; false — система не дала его запустить. */
        fun start(context: Context, delayMs: Long, gateName: String): Boolean = runCatching {
            val intent = Intent(context, HangupService::class.java)
                .putExtra(EXTRA_DELAY_MS, delayMs)
                .putExtra(EXTRA_NAME, gateName)
            ContextCompat.startForegroundService(context, intent)
        }.isSuccess
    }
}
