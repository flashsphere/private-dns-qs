package com.flashsphere.privatednsqs.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.flashsphere.privatednsqs.datastore.PreferenceKeys
import com.flashsphere.privatednsqs.datastore.get
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.service.TemporaryDnsService
import com.flashsphere.privatednsqs.util.PrivateDns
import dagger.hilt.android.AndroidEntryPoint
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TemporaryDnsRestoreReceiver : BroadcastReceiver() {
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var privateDns: PrivateDns

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_MY_PACKAGE_REPLACED && action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val prefs = settingsRepository.dataStore.data.first()
                val endTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
                val remaining = endTime - System.currentTimeMillis()
                if (remaining > 0) {
                    TemporaryDnsService.start(context, remaining)
                } else if (endTime > 0L) {
                    privateDns.forceRevertTemporaryDns()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}