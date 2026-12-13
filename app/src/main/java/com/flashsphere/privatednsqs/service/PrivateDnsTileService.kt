package com.flashsphere.privatednsqs.service

import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.flashsphere.privatednsqs.PrivateDnsApplication
import com.flashsphere.privatednsqs.R
import com.flashsphere.privatednsqs.activity.MainActivity
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.ui.NoPermissionMessage
import com.flashsphere.privatednsqs.ui.SnackbarMessage
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.PrivateDns
import com.jakewharton.processphoenix.ProcessPhoenix
import dagger.hilt.android.AndroidEntryPoint
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PrivateDnsTileService : TileService() {
    @Inject lateinit var privateDns: PrivateDns
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var tileInfoUpdater: TileInfoUpdater

    private val mainScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var currentDnsConfig: DnsConfiguration? = null
    private var listeningJob: Job? = null

    override fun onCreate() {
        if (application !is PrivateDnsApplication) {
            ProcessPhoenix.triggerServiceRebirth(this, javaClass)
            return
        }
        super.onCreate()
    }

    override fun onDestroy() {
        mainScope.cancel()
        super.onDestroy()
    }

    override fun onStartListening() {
        super.onStartListening()

        val tile = this.qsTile ?: return

        listeningJob?.cancel()
        listeningJob = mainScope.launch {
            privateDns.dnsChangedEventsFlow
                .onSubscription {
                    updateTile(tile, privateDns.getCurrentDnsConfig())
                }
                .collectLatest { dnsConfig ->
                    updateTile(tile, dnsConfig)
                }
        }
    }

    override fun onStopListening() {
        listeningJob?.cancel()
        listeningJob = null
        super.onStopListening()
    }

    override fun onClick() {
        val isLocked = this.isSecure && this.isLocked

        mainScope.launch {
            val requireUnlock = settingsRepository.getRequireUnlock()

            if (!isLocked || !requireUnlock) {
                toggle()
            } else {
                unlockAndRun {
                    mainScope.launch {
                        toggle()
                    }
                }
            }
        }
    }

    private suspend fun toggle() {
        if (!privateDns.hasPermission()) {
            showSnackbarMessage(NoPermissionMessage)
            return
        }

        val nextConfig = privateDns.getNextDnsConfig() ?: return
        privateDns.setDnsConfig(nextConfig)
    }

    private suspend fun updateTile(tile: Tile, dnsConfig: DnsConfiguration) {
        if (currentDnsConfig == dnsConfig) return

        currentDnsConfig = dnsConfig
        tileInfoUpdater.update(tile, dnsConfig)
    }

    private fun showSnackbarMessage(snackbarMessage: SnackbarMessage) {
        val intent = MainActivity.getIntent(this, snackbarMessage)
        val pendingIntent = PendingIntentActivityWrapper(this, R.id.start_main_activity_request_code,
            intent, FLAG_UPDATE_CURRENT, false)
        if (!isLocked) {
            TileServiceCompat.startActivityAndCollapse(this, pendingIntent)
        } else {
            unlockAndRun {
                TileServiceCompat.startActivityAndCollapse(this, pendingIntent)
            }
        }
    }
}