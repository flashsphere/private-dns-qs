package com.flashsphere.privatednsqs.util

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_MODE
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_SPECIFIER
import com.flashsphere.privatednsqs.datastore.PreferenceKeys
import com.flashsphere.privatednsqs.datastore.get
import com.flashsphere.privatednsqs.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class TemporaryDnsState(
    val previousConfig: DnsConfiguration,
    val endTimeMillis: Long,
)

@Singleton
class PrivateDns @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository? = null,
) {
    private val contentResolver = context.contentResolver
    private val applicationScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var temporaryDnsJob: Job? = null
    private var isRevertingTemporary = false
    private var isSettingTemporary = false
    private var scheduledEndTime = 0L

    private val _temporaryDnsState = MutableStateFlow<TemporaryDnsState?>(null)
    val temporaryDnsState: StateFlow<TemporaryDnsState?> = settingsRepository?.getTemporaryDnsStateFlow(applicationScope) ?: _temporaryDnsState.asStateFlow()

    init {
        if (settingsRepository != null) {
            applicationScope.launch {
                settingsRepository.dataStore.data.collect { prefs ->
                    val active = prefs.get(PreferenceKeys.TEMP_DNS_ACTIVE)
                    if (active) {
                        val endTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
                        val remaining = endTime - System.currentTimeMillis()
                        if (remaining <= 0) {
                            revertTemporaryDnsInternal()
                        } else {
                            scheduleRevert(remaining, endTime)
                        }
                    } else {
                        temporaryDnsJob?.cancel()
                        scheduledEndTime = 0L
                    }
                }
            }
        }
    }

    private fun scheduleRevert(delayMillis: Long, endTime: Long) {
        if (temporaryDnsJob?.isActive == true && scheduledEndTime == endTime) return
        temporaryDnsJob?.cancel()
        scheduledEndTime = endTime
        temporaryDnsJob = applicationScope.launch {
            delay(delayMillis)
            revertTemporaryDnsInternal()
        }
    }

    private suspend fun revertTemporaryDnsInternal() {
        val prefs = settingsRepository?.dataStore?.data?.first() ?: return
        val active = prefs.get(PreferenceKeys.TEMP_DNS_ACTIVE)
        if (!active) return

        val mode = prefs.get(PreferenceKeys.TEMP_DNS_PREV_MODE)
        val hostname = prefs.get(PreferenceKeys.TEMP_DNS_PREV_HOSTNAME)
        val label = prefs.get(PreferenceKeys.TEMP_DNS_PREV_LABEL).takeIf { it.isNotBlank() }
        val icon = prefs.get(PreferenceKeys.TEMP_DNS_PREV_ICON).takeIf { it.isNotBlank() }

        val previousConfig = when (mode) {
            DnsMode.On.value -> DnsConfiguration.On(hostname, label, icon)
            DnsMode.Auto.value -> DnsConfiguration.Auto
            DnsMode.Off.value -> DnsConfiguration.Off
            else -> DnsConfiguration.Auto
        }

        isRevertingTemporary = true
        try {
            setDnsConfig(previousConfig)
            clearTemporaryDnsData()
        } finally {
            isRevertingTemporary = false
        }
    }

    private suspend fun clearTemporaryDnsData() {
        settingsRepository?.updateTempDnsActive(false)
        settingsRepository?.updateTempDnsEndTime(0L)
        if (settingsRepository == null) {
            _temporaryDnsState.value = null
        }
    }

    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }

    fun setTemporaryDnsConfig(dnsConfig: DnsConfiguration, durationMillis: Long, configs: List<DnsConfiguration>) {
        val endTime = System.currentTimeMillis() + durationMillis

        applicationScope.launch {
            val prefs = settingsRepository?.dataStore?.data?.first()
            val active = prefs?.get(PreferenceKeys.TEMP_DNS_ACTIVE) ?: false

            val previousConfig = if (active) {
                val mode = prefs.get(PreferenceKeys.TEMP_DNS_PREV_MODE)
                val hostname = prefs.get(PreferenceKeys.TEMP_DNS_PREV_HOSTNAME)
                val label = prefs.get(PreferenceKeys.TEMP_DNS_PREV_LABEL).takeIf { it.isNotBlank() }
                val icon = prefs.get(PreferenceKeys.TEMP_DNS_PREV_ICON).takeIf { it.isNotBlank() }
                when (mode) {
                    DnsMode.On.value -> DnsConfiguration.On(hostname, label, icon)
                    DnsMode.Auto.value -> DnsConfiguration.Auto
                    DnsMode.Off.value -> DnsConfiguration.Off
                    else -> DnsConfiguration.Auto
                }
            } else {
                val config = getCurrentDnsConfig(configs)
                settingsRepository?.updateTempDnsPrevConfig(config)
                config
            }

            settingsRepository?.updateTempDnsEndTime(endTime)
            settingsRepository?.updateTempDnsActive(true)

            if (settingsRepository == null) {
                if (_temporaryDnsState.value == null) {
                    _temporaryDnsState.value = TemporaryDnsState(previousConfig, endTime)
                } else {
                    _temporaryDnsState.value = _temporaryDnsState.value?.copy(endTimeMillis = endTime)
                }
            }
        }

        isSettingTemporary = true
        try {
            temporaryDnsJob?.cancel()
            setDnsConfig(dnsConfig)
            scheduleRevert(durationMillis, endTime)
        } finally {
            isSettingTemporary = false
        }
    }

    fun getCurrentDnsConfig(configs: List<DnsConfiguration>): DnsConfiguration {
        return when (getMode(contentResolver)) {
            DnsMode.On.value -> {
                val hostname = getHostname(contentResolver).orEmpty()
                configs.asSequence()
                    .filterIsInstance<DnsConfiguration.On>()
                    .firstOrNull {
                        it.hostname.equals(hostname, ignoreCase = true)
                    } ?: DnsConfiguration.On(hostname = hostname, label = null, icon = null)
            }
            DnsMode.Auto.value -> DnsConfiguration.Auto
            DnsMode.Off.value -> DnsConfiguration.Off
            else -> DnsConfiguration.Auto
        }
    }

    fun getNextDnsConfig(configs: List<DnsConfiguration>): DnsConfiguration? {
        if (configs.isEmpty()) return null

        val index = when (getMode(contentResolver)) {
            DnsMode.On.value -> {
                val hostname = getHostname(contentResolver).orEmpty()
                configs.indexOfFirst {
                    it is DnsConfiguration.On && it.hostname.equals(hostname, ignoreCase = true)
                }
            }
            DnsMode.Auto.value -> configs.indexOf(DnsConfiguration.Auto)
            DnsMode.Off.value -> configs.indexOf(DnsConfiguration.Off)
            else -> -1
        }

        val nextIndex = if (index == -1) 0 else (index + 1) % configs.size
        return configs[nextIndex]
    }

    fun setDnsConfig(dnsConfig: DnsConfiguration) {
        if (!isRevertingTemporary && !isSettingTemporary) {
            temporaryDnsJob?.cancel()
            temporaryDnsJob = null
            applicationScope.launch {
                clearTemporaryDnsData()
            }
        }
        if (dnsConfig is DnsConfiguration.On) {
            Settings.Global.putString(contentResolver, PRIVATE_DNS_SPECIFIER,
                dnsConfig.hostname)
        }
        Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, dnsConfig.mode.value)
    }

    companion object {
        fun getMode(contentResolver: ContentResolver): String? {
            return Settings.Global.getString(contentResolver, PRIVATE_DNS_MODE)?.lowercase()
        }
        fun getHostname(contentResolver: ContentResolver): String? {
            return Settings.Global.getString(contentResolver, PRIVATE_DNS_SPECIFIER)
        }
    }
}
