package pipi.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.util.concurrent.atomic.AtomicBoolean
import pipi.android.MainActivity
import pipi.android.PipiApplication
import pipi.android.R

/**
 * Long-lived foreground service for discovery presence and WebRTC P2P messaging.
 * Keeps the process eligible to stay alive when the UI is not in the foreground.
 */
class PipiCommunicationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running.set(true)
        ensureChannel()
        startInForeground()
        val container = (application as PipiApplication).container
        container.presenceSession.start()
        container.messagingService.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfAndCleanup()
            return START_NOT_STICKY
        }
        startInForeground()
        val container = (application as PipiApplication).container
        container.presenceSession.start()
        container.messagingService.start()
        return START_STICKY
    }

    override fun onDestroy() {
        val container = (application as PipiApplication).container
        container.messagingService.stop()
        container.presenceSession.stop()
        running.set(false)
        super.onDestroy()
    }

    private fun stopSelfAndCleanup() {
        running.set(false)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startInForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val launch = PendingIntent.getActivity(
            this,
            REQUEST_LAUNCH,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            REQUEST_STOP,
            Intent(this, PipiCommunicationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.communication_notification_title))
            .setContentText(getString(R.string.communication_notification_text))
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(launch)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.communication_notification_stop),
                stop,
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.communication_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.communication_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "pipi.communication"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_LAUNCH = 0
        private const val REQUEST_STOP = 1
        const val ACTION_STOP = "pipi.android.service.action.STOP"

        private val running = AtomicBoolean(false)

        fun isRunning(): Boolean = running.get()

        fun start(context: Context) {
            val intent = Intent(context, PipiCommunicationService::class.java)
            context.startForegroundService(intent)
        }

        /** Start only when the service is not already alive (e.g. after notification Stop). */
        fun ensureStarted(context: Context) {
            if (!isRunning()) {
                start(context)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, PipiCommunicationService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
