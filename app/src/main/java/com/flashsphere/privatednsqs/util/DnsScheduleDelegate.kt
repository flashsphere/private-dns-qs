package com.flashsphere.privatednsqs.util

import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.os.Bundle
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.flashsphere.privatednsqs.PrivateDnsConstants.DNS_SCHEDULE_CHANNEL_ID
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.activity.MainActivity
import com.flashsphere.privatednsqs.activity.SelectDnsActivity
import com.flashsphere.privatednsqs.receiver.DnsScheduleReceiver.Companion.createCancelSchedulePendingIntent
import com.flashsphere.privatednsqs.receiver.DnsScheduleReceiver.Companion.createExtend5MinPendingIntent
import com.flashsphere.privatednsqs.receiver.DnsScheduleReceiver.Companion.createRunNowPendingIntent
import com.flashsphere.privatednsqs.receiver.NotificationUpdateReceiver
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.ui.NoPermissionMessage
import timber.log.Timber
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class DnsScheduleDelegate(
    context: Context,
    private val privateDns: PrivateDns,
    private val settingsRepository: SettingsRepository,
) {
    private val applicationContext = context.applicationContext
    private val alarmManager = applicationContext.getSystemService(AlarmManager::class.java)
    private val notificationManager = NotificationManagerCompat.from(applicationContext)

    suspend fun ensureScheduled() {
        settingsRepository.getDnsConfigSchedule()?.let {
            if (it.applyAtEpochMillis <= System.currentTimeMillis()) {
                runNow(it)
            } else {
                schedule(it)
            }
        }
    }

    fun schedule(dnsConfigSchedule: DnsConfigSchedule) {
        val (config, applyAtEpochMillis) = dnsConfigSchedule
        Timber.d("Scheduled change to %s at %s", config, applyAtEpochMillis)

        val runNowPendingIntent = createRunNowPendingIntent(applicationContext)
        if (AlarmManagerCompat.canScheduleExactAlarms(alarmManager)) {
            AlarmManagerCompat.setExactAndAllowWhileIdle(alarmManager, AlarmManager.RTC_WAKEUP,
                applyAtEpochMillis, runNowPendingIntent)
        } else {
            AlarmManagerCompat.setAndAllowWhileIdle(alarmManager, AlarmManager.RTC_WAKEUP,
                applyAtEpochMillis, runNowPendingIntent)
        }

        postNotification(dnsConfigSchedule)
    }

    private fun postNotification(dnsConfigSchedule: DnsConfigSchedule) {
        if (!notificationManager.areNotificationsEnabled()) return
        notificationManager.notify(R.id.dns_schedule_notification_id, buildNotification(dnsConfigSchedule))
        NotificationUpdateReceiver.configure(applicationContext, true)
    }

    suspend fun updateNotification() {
        val isNotificationActive = notificationManager.activeNotifications.any {
            it.id == R.id.dns_schedule_notification_id
        }
        if (!isNotificationActive) {
            NotificationUpdateReceiver.configure(applicationContext, false)
            return
        }
        val dnsConfigSchedule = settingsRepository.getDnsConfigSchedule() ?: return
        postNotification(dnsConfigSchedule)
    }

    private fun buildNotification(dnsConfigSchedule: DnsConfigSchedule): Notification {
        val resources = applicationContext.resources

        val dnsConfigText = resources.getString(R.string.quoted_text, dnsConfigSchedule.config.toLabel(resources))
        val expiresInTimeText = dnsConfigSchedule.getFormattedApplyTime(applicationContext)

        val contentPendingIntent = SelectDnsActivity.getPendingIntent(applicationContext)
        val runNowPendingIntent = createRunNowPendingIntent(applicationContext)
        val extend5MinPendingIntent = createExtend5MinPendingIntent(applicationContext)
        val cancelPendingIntent = createCancelSchedulePendingIntent(applicationContext)

        return NotificationCompat.Builder(applicationContext, DNS_SCHEDULE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(resources.getString(R.string.reverting_to, dnsConfigText, expiresInTimeText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(dnsConfigSchedule.applyAtEpochMillis - System.currentTimeMillis())
            .setWhen(dnsConfigSchedule.applyAtEpochMillis)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(contentPendingIntent)
            .addAction(R.drawable.ic_check, resources.getString(R.string.revert_now), runNowPendingIntent)
            .addAction(R.drawable.ic_add, "+${format(5.minutes)}", extend5MinPendingIntent)
            .addAction(R.drawable.ic_delete, resources.getString(R.string.cancel), cancelPendingIntent)
            .addExtras(Bundle().apply {
                putBoolean(NotificationCompat.EXTRA_PREFER_SMALL_ICON, true)
            })
            .build()
    }

    suspend fun runNow() {
        notificationManager.cancel(R.id.dns_schedule_notification_id)
        settingsRepository.getDnsConfigSchedule()?.let {
            runNow(it)
        }
    }

    private suspend fun runNow(dnsConfigSchedule: DnsConfigSchedule) {
        Timber.d("setting dns to %s", dnsConfigSchedule.config)
        NotificationUpdateReceiver.configure(applicationContext, false)
        if (privateDns.hasPermission()) {
            privateDns.setDnsConfig(dnsConfigSchedule.config)
        } else if (notificationManager.areNotificationsEnabled()) {
            notificationManager.notify(R.id.dns_schedule_notification_id, buildNoPermissionNotification())
        }
        settingsRepository.updateDnsSchedule(null)
    }

    suspend fun extend(duration: Duration) {
        settingsRepository.getDnsConfigSchedule()?.let {
            Timber.d("extend schedule by %s", duration)
            alarmManager.cancel(createRunNowPendingIntent(applicationContext))

            val updatedSchedule = it.copy(applyAtEpochMillis = it.applyAtEpochMillis + duration.inWholeMilliseconds)
            settingsRepository.updateDnsSchedule(updatedSchedule)
            schedule(updatedSchedule)
        }
    }

    suspend fun cancel() {
        Timber.d("cancel schedule")
        alarmManager.cancel(createRunNowPendingIntent(applicationContext))
        NotificationUpdateReceiver.configure(applicationContext, false)
        notificationManager.cancel(R.id.dns_schedule_notification_id)
        settingsRepository.updateDnsSchedule(null)
    }

    private fun buildNoPermissionNotification(): Notification {
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            R.id.dns_schedule_no_permission_notification_id,
            MainActivity.getIntent(applicationContext),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(applicationContext, DNS_SCHEDULE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dns_auto)
            .setContentTitle(NoPermissionMessage.getMessage(applicationContext.resources))
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
    }

    private fun format(duration: Duration): String {
        val formatter = MeasureFormat.getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.SHORT)
        return duration.toComponents { days, hours, minutes, _, _ ->
            buildList {
                if (days > 0) add(formatter.format(Measure(days, MeasureUnit.DAY)))
                if (hours > 0) add(formatter.format(Measure(hours, MeasureUnit.HOUR)))
                if (minutes > 0 || (days == 0L && hours == 0)) {
                    add(formatter.format(Measure(minutes, MeasureUnit.MINUTE)))
                }
            }.joinToString(" ")
        }
    }
}
