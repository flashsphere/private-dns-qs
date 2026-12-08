package com.flashsphere.privatednsqs.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.util.DnsConfigSchedule
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.DnsScheduleDelegate
import com.flashsphere.privatednsqs.util.PrivateDns
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SelectDnsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val privateDns: PrivateDns,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val dnsScheduleDelegate = DnsScheduleDelegate(context, privateDns, settingsRepository)

    val dnsConfigsFlow = privateDns.enabledDnsConfigsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )
    val currentDnsConfigFlow = privateDns.dnsChangedEventsFlow
        .onSubscription { emit(privateDns.getCurrentDnsConfig()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = privateDns.getCurrentDnsConfig(emptyList()),
        )
    val dnsConfigScheduleFlow = settingsRepository.getDnsConfigScheduleFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    fun hasPermission(): Boolean {
        return privateDns.hasPermission()
    }

    fun selectDns(dnsConfig: DnsConfiguration) {
        privateDns.setDnsConfig(dnsConfig)
    }

    suspend fun selectDnsWithRevert(newDnsConfig: DnsConfiguration, revertAtEpochMillis: Long) {
        val currentDnsConfig = privateDns.getCurrentDnsConfig()
        privateDns.setDnsConfig(newDnsConfig)

        val dnsConfigSchedule = DnsConfigSchedule(currentDnsConfig, revertAtEpochMillis)
        settingsRepository.updateDnsSchedule(dnsConfigSchedule)
        dnsScheduleDelegate.schedule(dnsConfigSchedule)
    }

    fun cancelSchedule() {
        viewModelScope.launch { dnsScheduleDelegate.cancel() }
    }

    fun runScheduleNow() {
        viewModelScope.launch { dnsScheduleDelegate.runNow() }
    }
}
