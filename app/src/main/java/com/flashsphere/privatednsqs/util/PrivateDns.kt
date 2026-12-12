package com.flashsphere.privatednsqs.util

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_MODE
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_SPECIFIER
import com.flashsphere.privatednsqs.hilt.ComputeDispatcher
import com.flashsphere.privatednsqs.repository.AppRepository
import com.flashsphere.privatednsqs.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@Singleton
class PrivateDns @Inject constructor(
    @ApplicationContext private val context: Context,
    appRepository: AppRepository,
    settingsRepository: SettingsRepository,
    @ComputeDispatcher private val computeDispatcher: CoroutineDispatcher,
) {
    private val contentResolver = context.contentResolver
    private val coroutineScope = CoroutineScope(computeDispatcher + SupervisorJob())

    val allDnsConfigsFlow: SharedFlow<List<DnsConfiguration>>
        field = MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val enabledDnsConfigsFlow: SharedFlow<List<DnsConfiguration>>
        field = MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val dnsChangedEventsFlow: SharedFlow<DnsConfiguration>
        field = MutableSharedFlow(
            replay = 0,
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    init {
        combine(
            settingsRepository.getDnsOffToggleFlow(),
            settingsRepository.getDnsAutoToggleFlow(),
            appRepository.getDnsProvidersFlow(),
        ) { dnsOffToggle, dnsAutoToggle, dnsProviders ->
            val all = mutableListOf<DnsConfiguration>()
            val enabled = mutableListOf<DnsConfiguration>()

            all += DnsConfiguration.Off
            if (dnsOffToggle) {
                enabled += DnsConfiguration.Off
            }

            all += DnsConfiguration.Auto
            if (dnsAutoToggle) {
                enabled += DnsConfiguration.Auto
            }

            dnsProviders.forEach {
                val config = DnsConfiguration.On(it.hostname, it.label, it.icon)
                all += config
                if (it.enabled) {
                    enabled += config
                }
            }
            all to enabled
        }
        .onEach { [all, enabled] ->
            allDnsConfigsFlow.emit(all)
            enabledDnsConfigsFlow.emit(enabled)
        }
        .launchIn(coroutineScope)
    }

    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getCurrentDnsConfig(): DnsConfiguration {
        return getCurrentDnsConfig(allDnsConfigsFlow.first())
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

    suspend fun getNextDnsConfig(): DnsConfiguration? {
        return getNextDnsConfig(enabledDnsConfigsFlow.first())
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
        if (dnsConfig is DnsConfiguration.On) {
            Settings.Global.putString(contentResolver, PRIVATE_DNS_SPECIFIER,
                dnsConfig.hostname)
        }
        Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, dnsConfig.mode.value)
        dnsChangedEventsFlow.tryEmit(dnsConfig)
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
