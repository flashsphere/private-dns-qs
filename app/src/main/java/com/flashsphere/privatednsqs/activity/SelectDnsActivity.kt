package com.flashsphere.privatednsqs.activity

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.ui.NoPermissionMessage
import com.flashsphere.privatednsqs.ui.SelectDnsDialog
import com.flashsphere.privatednsqs.ui.SnackbarMessage
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.viewmodel.SelectDnsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SelectDnsActivity : BaseActivity() {
    private val viewModel: SelectDnsViewModel by viewModels()

    private lateinit var notificationManager: NotificationManagerCompat
    private lateinit var notificationsGrantedFlow: MutableState<Boolean>
    private lateinit var powerManager: PowerManager
    private lateinit var ignoreBatteryGrantedFlow: MutableState<Boolean>

    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.enableEdgeToEdge(window)
        super.onCreate(savedInstanceState)

        if (!viewModel.hasPermission()) {
            openApp(NoPermissionMessage)
            return
        }

        notificationManager = NotificationManagerCompat.from(this)
        notificationsGrantedFlow = mutableStateOf(notificationManager.areNotificationsEnabled())

        powerManager = getSystemService(PowerManager::class.java)
        ignoreBatteryGrantedFlow = mutableStateOf(powerManager.isIgnoringBatteryOptimizations(packageName))

        setContent {
            SelectDnsDialog(
                configsFlow = viewModel.dnsConfigsFlow,
                currentConfigFlow = viewModel.currentDnsConfigFlow,
                dnsConfigScheduleFlow = viewModel.dnsConfigScheduleFlow,
                onCancelSchedule = viewModel::cancelSchedule,
                onRunScheduleNow = viewModel::runScheduleNow,
                onSelect = this::selectDns,
                onSelectWithRevert = this::selectDnsWithRevert,
                notificationsGrantedState = notificationsGrantedFlow,
                ignoreBatteryGrantedState = ignoreBatteryGrantedFlow,
                openApp = this::openApp,
                onDismiss = this::finishAndRemoveTask,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        notificationsGrantedFlow.value = notificationManager.areNotificationsEnabled()
        ignoreBatteryGrantedFlow.value = powerManager.isIgnoringBatteryOptimizations(packageName)
    }

    private fun selectDns(dnsConfig: DnsConfiguration) {
        viewModel.selectDns(dnsConfig)
        finishAndRemoveTask()
    }

    private fun selectDnsWithRevert(newDnsConfig: DnsConfiguration, revertAtEpochMillis: Long) {
        lifecycleScope.launch {
            viewModel.selectDnsWithRevert(newDnsConfig, revertAtEpochMillis)
            finishAndRemoveTask()
        }
    }

    private fun openApp(message: SnackbarMessage? = null) {
        MainActivity.startActivity(this, message)
        finishAndRemoveTask()
    }

    companion object {
        fun getIntent(context: Context): Intent {
            return Intent(context, SelectDnsActivity::class.java)
                .addFlags(FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_CLEAR_TASK or FLAG_ACTIVITY_NEW_TASK)
        }
        fun getPendingIntent(context: Context): PendingIntent {
            return PendingIntent.getActivity(
                context,
                R.id.select_dns_activity_request_code,
                getIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
