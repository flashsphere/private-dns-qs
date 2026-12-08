package com.flashsphere.privatednsqs.service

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
import androidx.core.content.ContextCompat
import com.flashsphere.privatednsqs.PrivateDnsApplication
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.activity.SelectDnsActivity
import com.flashsphere.privatednsqs.util.NotificationInfo
import com.flashsphere.privatednsqs.util.PrivateDns
import com.flashsphere.privatednsqs.util.formatRemainingTime
import com.jakewharton.processphoenix.ProcessPhoenix
import dagger.hilt.android.AndroidEntryPoint
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class TemporaryDnsService : Service() {
    @Inject lateinit var privateDns: PrivateDns

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var timerJob: Job? = null

    companion object {
        const val ACTION_START = "com.flashsphere.privatednsqs.action.START_TEMP_DNS"
        const val ACTION_REVERT = "com.flashsphere.privatednsqs.action.REVERT_TEMP_DNS"
        const val ACTION_CANCEL = "com.flashsphere.privatednsqs.action.CANCEL_TEMP_DNS"
        const val ACTION_EXTEND_5_MIN = "com.flashsphere.privatednsqs.action.EXTEND_5_MIN_TEMP_DNS"

        fun start(context: Context, durationMillis: Long) {
            try {
                val intent = Intent(context, TemporaryDnsService::class.java).apply {
                    action = ACTION_START
                    putExtra("duration_millis", durationMillis)
                }
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, TemporaryDnsService::class.java).apply {
                    action = ACTION_CANCEL
                }
                context.stopService(intent)
            } catch (_: Exception) {}
        }
    }

    override fun onCreate() {
        if (application !is PrivateDnsApplication) {
            ProcessPhoenix.triggerServiceRebirth(this, javaClass)
            return
        }
        super.onCreate()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_EXTEND_5_MIN -> {
                privateDns.extendTemporaryDns(5 * 60_000L)
            }
            ACTION_REVERT -> {
                serviceScope.launch {
                    privateDns.forceRevertTemporaryDns()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            ACTION_CANCEL -> {
                serviceScope.launch {
                    privateDns.cancelTimerOnly()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            else -> {
                startForegroundWithNotification()
                startTimer()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        createNotificationChannel()
        val notification = buildNotification(null, getString(R.string.temporary_dns))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1001, notification)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                val info = privateDns.getNotificationInfo()
                if (info == null || System.currentTimeMillis() >= info.endTimeMillis) {
                    privateDns.forceRevertTemporaryDns()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                val remainingMs = info.endTimeMillis - System.currentTimeMillis()
                val timeString = formatRemainingTime(remainingMs)
                updateNotification(info, timeString)

                val updateDelay = if (remainingMs <= 60_000L) {
                    1000L
                } else {
                    val millisToNextMinute = remainingMs % 60_000L
                    if (millisToNextMinute > 100L) millisToNextMinute else 60_000L
                }
                delay(updateDelay.milliseconds)
            }
        }
    }

    private fun updateNotification(info: NotificationInfo, timeString: String) {
        val notification = buildNotification(info, timeString)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(1001, notification)
    }

    private fun buildNotification(info: NotificationInfo?, timeString: String): Notification {
        val currentName = info?.currentName ?: getString(R.string.temporary_dns)
        val prevName = info?.prevName.orEmpty()

        val title = getString(R.string.temporary_dns_header, currentName)
        val contentText = if (prevName.isNotBlank()) {
            getString(R.string.notification_body, prevName, timeString)
        } else {
            timeString
        }

        val activityIntent = Intent(this, SelectDnsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val activityPendingIntent = PendingIntent.getActivity(
            this, 2, activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val extendIntent = Intent(this, TemporaryDnsService::class.java).apply {
            action = ACTION_EXTEND_5_MIN
        }
        val extendPendingIntent = PendingIntent.getService(
            this, 3, extendIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val revertIntent = Intent(this, TemporaryDnsService::class.java).apply {
            action = ACTION_REVERT
        }
        val revertPendingIntent = PendingIntent.getService(
            this, 0, revertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, TemporaryDnsService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPendingIntent = PendingIntent.getService(
            this, 1, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, "temporary_dns_channel")
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setSmallIcon(R.drawable.ic_dns_auto)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(activityPendingIntent)
            .addAction(0, getString(R.string.revert_now), revertPendingIntent)
            .addAction(0, getString(R.string.cancel_timer), cancelPendingIntent)
            .addAction(0, getString(R.string.extend_5_min), extendPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "temporary_dns_channel",
            "Temporary DNS",
            NotificationManager.IMPORTANCE_LOW
        )
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
