package com.flashsphere.privatednsqs.util

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_MODE
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_SPECIFIER
import com.flashsphere.privatednsqs.datastore.PreferenceKeys
import com.flashsphere.privatednsqs.datastore.get
import com.flashsphere.privatednsqs.receiver.TemporaryDnsReceiver
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.repository.resolveDnsConfiguration
import com.flashsphere.privatednsqs.service.TemporaryDnsService
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.time.Duration.Companion.milliseconds

data class TemporaryDnsState(
    val previousConfig: DnsConfiguration,
    val endTimeMillis: Long,
)

data class NotificationInfo(
    val currentName: String,
    val prevName: String,
    val endTimeMillis: Long,
)

fun getDnsConfigName(config: DnsConfiguration, context: Context): String {
    return when (config) {
        is DnsConfiguration.Off -> context.getString(config.mode.labelResId)
        is DnsConfiguration.Auto -> context.getString(config.mode.labelResId)
        is DnsConfiguration.On -> {
            if (!config.label.isNullOrBlank()) config.label else config.hostname
        }
    }
}

fun formatRemainingTime(millis: Long): String {
    if (millis <= 0) return "0 s"
    val seconds = millis / 1000
    if (seconds < 60) return "$seconds s"
    val minutes = seconds / 60
    if (minutes < 60) return "$minutes min"
    val hours = minutes / 60
    val remMinutes = minutes % 60
    return if (remMinutes > 0) {
        "$hours h $remMinutes min"
    } else {
        "$hours h"
    }
}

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

    private val _dnsChangeEvent = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1).apply {
        tryEmit(Unit)
    }
    val dnsChangeEvent: SharedFlow<Unit> = _dnsChangeEvent.asSharedFlow()

    private val _temporaryDnsState = MutableStateFlow<TemporaryDnsState?>(null)
    val temporaryDnsState: StateFlow<TemporaryDnsState?> = settingsRepository?.getTemporaryDnsStateFlow(applicationScope) ?: _temporaryDnsState.asStateFlow()

    init {
        if (settingsRepository != null) {
            applicationScope.launch {
                settingsRepository.dataStore.data.collect { prefs ->
                    val endTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
                    val remaining = endTime - System.currentTimeMillis()
                    if (remaining > 0) {
                        scheduleRevert(remaining, endTime)
                    } else if (endTime > 0L) {
                        revertTemporaryDnsInternal(force = true)
                    } else {
                        temporaryDnsJob?.cancel()
                        scheduledEndTime = 0L
                    }
                }
            }
        }
    }

    fun notifyDnsChanged() {
        _dnsChangeEvent.tryEmit(Unit)
    }

    suspend fun getNotificationInfo(): NotificationInfo? {
        val prefs = settingsRepository?.dataStore?.data?.first() ?: return null
        val endTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
        if (endTime <= System.currentTimeMillis()) return null

        val serializedPrev = prefs.get(PreferenceKeys.TEMP_DNS_PREV)
        val configs = settingsRepository.getEnabledDnsConfigurationsFlow().first()
        val prevConfig = resolveDnsConfiguration(serializedPrev, configs)
        val currentConfig = getCurrentDnsConfig(configs)

        return NotificationInfo(
            currentName = getDnsConfigName(currentConfig, context),
            prevName = getDnsConfigName(prevConfig, context),
            endTimeMillis = endTime
        )
    }

    private fun scheduleRevert(delayMillis: Long, endTime: Long) {
        if (temporaryDnsJob?.isActive == true && scheduledEndTime == endTime) return
        temporaryDnsJob?.cancel()
        scheduledEndTime = endTime
        temporaryDnsJob = applicationScope.launch {
            delay(delayMillis.milliseconds)
            revertTemporaryDnsInternal(force = true)
        }
        scheduleAlarm(endTime)
    }

    private fun scheduleAlarm(endTime: Long) {
        val alarmManager = runCatching { context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager }.getOrNull() ?: return
        val intent = Intent(context, TemporaryDnsReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1002, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTime, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTime, pendingIntent)
            }
        } catch (_: Exception) {}
    }

    private fun cancelAlarm() {
        val alarmManager = runCatching { context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager }.getOrNull() ?: return
        val intent = Intent(context, TemporaryDnsReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1002, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            try {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            } catch (_: Exception) {}
        }
    }

    private suspend fun revertTemporaryDnsInternal(force: Boolean = false) {
        val prefs = settingsRepository?.dataStore?.data?.first() ?: return
        val endTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
        if (!force && (endTime <= 0L || System.currentTimeMillis() < endTime)) return

        val serialized = prefs.get(PreferenceKeys.TEMP_DNS_PREV)
        val configs = settingsRepository.getEnabledDnsConfigurationsFlow().first()
        val previousConfig = resolveDnsConfiguration(serialized, configs)

        isRevertingTemporary = true
        try {
            setDnsConfig(previousConfig)
            clearTemporaryDnsData()
        } finally {
            isRevertingTemporary = false
        }
    }

    suspend fun forceRevertTemporaryDns() {
        revertTemporaryDnsInternal(force = true)
    }

    fun extendTemporaryDns(extendMillis: Long = 5 * 60_000L) {
        applicationScope.launch {
            val prefs = settingsRepository?.dataStore?.data?.first() ?: return@launch
            val currentEndTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
            val baseTime = maxOf(System.currentTimeMillis(), currentEndTime)
            val newEndTime = baseTime + extendMillis
            val newRemaining = newEndTime - System.currentTimeMillis()

            settingsRepository.updateTempDnsEndTime(newEndTime)
            _temporaryDnsState.value = _temporaryDnsState.value?.copy(endTimeMillis = newEndTime)

            scheduleRevert(newRemaining, newEndTime)
            TemporaryDnsService.start(context, newRemaining)
        }
    }

    suspend fun cancelTimerOnly() {
        scheduledEndTime = 0L
        temporaryDnsJob?.cancel()
        temporaryDnsJob = null
        _temporaryDnsState.value = null
        clearTemporaryDnsData()
    }

    private suspend fun clearTemporaryDnsData() {
        scheduledEndTime = 0L
        _temporaryDnsState.value = null
        settingsRepository?.updateTempDnsEndTime(0L)
        TemporaryDnsService.stop(context)
        cancelAlarm()
        notifyDnsChanged()
    }

    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }

    fun setTemporaryDnsConfig(dnsConfig: DnsConfiguration, durationMillis: Long, configs: List<DnsConfiguration>) {
        val endTime = System.currentTimeMillis() + durationMillis

        val repo = settingsRepository
        val actualConfigs = if (configs.isEmpty() && repo != null) {
            runCatching {
                runBlocking { repo.getEnabledDnsConfigurationsFlow().first() }
            }.getOrDefault(configs)
        } else {
            configs
        }

        val currentSystemConfig = getCurrentDnsConfig(actualConfigs)
        val isAlreadyActive = scheduledEndTime > System.currentTimeMillis() || _temporaryDnsState.value != null
        val existingPrevConfig = _temporaryDnsState.value?.previousConfig

        applicationScope.launch {
            val prefs = settingsRepository?.dataStore?.data?.first()
            val storedEndTime = prefs?.get(PreferenceKeys.TEMP_DNS_END_TIME) ?: 0L
            val isStoredActive = storedEndTime > System.currentTimeMillis()

            val previousConfig = if (isAlreadyActive && existingPrevConfig != null) {
                existingPrevConfig
            } else if (isStoredActive && prefs != null) {
                val serialized = prefs.get(PreferenceKeys.TEMP_DNS_PREV)
                val enabledConfigs = settingsRepository.getEnabledDnsConfigurationsFlow().first()
                resolveDnsConfiguration(serialized, enabledConfigs)
            } else {
                currentSystemConfig
            }

            settingsRepository?.updateTempDnsPrevConfig(previousConfig)
            settingsRepository?.updateTempDnsEndTime(endTime)

            _temporaryDnsState.value = TemporaryDnsState(previousConfig, endTime)
        }

        isSettingTemporary = true
        try {
            temporaryDnsJob?.cancel()
            setDnsConfig(dnsConfig)
            scheduleRevert(durationMillis, endTime)
            TemporaryDnsService.start(context, durationMillis)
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
            scheduledEndTime = 0L
            _temporaryDnsState.value = null
            applicationScope.launch {
                clearTemporaryDnsData()
            }
        }
        if (dnsConfig is DnsConfiguration.On) {
            Settings.Global.putString(contentResolver, PRIVATE_DNS_SPECIFIER,
                dnsConfig.hostname)
        }
        Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, dnsConfig.mode.value)
        notifyDnsChanged()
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
