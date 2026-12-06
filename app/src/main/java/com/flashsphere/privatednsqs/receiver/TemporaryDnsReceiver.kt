package com.flashsphere.privatednsqs.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.flashsphere.privatednsqs.util.PrivateDns
import dagger.hilt.android.AndroidEntryPoint
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TemporaryDnsReceiver : BroadcastReceiver() {
    @Inject
    lateinit var privateDns: PrivateDns

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                privateDns.forceRevertTemporaryDns()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
