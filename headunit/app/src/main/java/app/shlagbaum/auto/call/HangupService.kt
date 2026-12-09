package app.shlagbaum.auto.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.shlagbaum.auto.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Короткий foreground-сервис на время звонка. Окно телефона магнитолы перекрывает приложение,
 * и система может приостановить его таймеры; сервис держит процесс живым и кладёт трубку вовремя.
 */
class HangupService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val delayMs = intent?.getLongExtra(EXTRA_DELAY_MS, 8000L) ?: 8000L
        val name = intent?.getStringExtra(EXTRA_NAME).orEmpty()
        val method = intent?.getStringExtra(EXTRA_METHOD)
            ?.let { m -> DialMethod.entries.firstOrNull { it.name == m } }
        startInForeground(name)
        job?.cancel()
        job = scope.launch {
            delay(delayMs)
            if (method != null) Dialer.hangup(this@HangupService, method)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startInForeground(name: String) {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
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

    // Лимит shortService (3 минуты) — сюда не дойдём, но обязаны обработать.
    override fun onTimeout(startId: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "hangup"
        private const val NOTIFICATION_ID = 42
        private const val EXTRA_DELAY_MS = "delay_ms"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_METHOD = "method"

        /** true — сервис запущен; false — система не дала его запустить. */
        fun start(context: Context, delayMs: Long, gateName: String, method: DialMethod): Boolean = runCatching {
            val intent = Intent(context, HangupService::class.java)
                .putExtra(EXTRA_DELAY_MS, delayMs)
                .putExtra(EXTRA_NAME, gateName)
                .putExtra(EXTRA_METHOD, method.name)
            ContextCompat.startForegroundService(context, intent)
        }.isSuccess

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, HangupService::class.java)) }
        }
    }
}
