package com.flashsphere.privatednsqs.receiver

import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.util.DnsScheduleDelegate
import com.flashsphere.privatednsqs.util.PrivateDns
import dagger.hilt.android.AndroidEntryPoint
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import kotlin.time.Duration.Companion.minutes

@AndroidEntryPoint
class DnsScheduleReceiver : BroadcastReceiver() {
    @Inject lateinit var privateDns: PrivateDns
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        Timber.d("intent = %s", intent.action)
        val delegate = DnsScheduleDelegate(context, privateDns, settingsRepository)

        val work: suspend () -> Unit = when (intent.action) {
            ACTION_RUN_NOW -> delegate::runNow
            ACTION_EXTEND_5_MIN -> {{ delegate.extend(5.minutes) }}
            ACTION_CANCEL -> delegate::cancel
            else -> return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()).launch {
            try {
                work()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_RUN_NOW = "com.flashsphere.privatednsqs.ACTION_RUN_NOW"
        const val ACTION_EXTEND_5_MIN = "com.flashsphere.privatednsqs.ACTION_EXTEND_5_MIN"
        const val ACTION_CANCEL = "com.flashsphere.privatednsqs.ACTION_CANCEL"

        fun createRunNowPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, DnsScheduleReceiver::class.java).apply {
                action = ACTION_RUN_NOW
            }
            return PendingIntent.getBroadcast(
                context,
                R.id.dns_schedule_run_now_request_code,
                intent,
                FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
            )
        }
        fun createExtend5MinPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, DnsScheduleReceiver::class.java).apply {
                action = ACTION_EXTEND_5_MIN
            }
            return PendingIntent.getBroadcast(
                context,
                R.id.dns_schedule_extend_request_code,
                intent,
                FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
            )
        }
        fun createCancelSchedulePendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, DnsScheduleReceiver::class.java).apply {
                action = ACTION_CANCEL
            }
            return PendingIntent.getBroadcast(
                context,
                R.id.dns_schedule_cancel_request_code,
                intent,
                FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
            )
        }
    }
}
