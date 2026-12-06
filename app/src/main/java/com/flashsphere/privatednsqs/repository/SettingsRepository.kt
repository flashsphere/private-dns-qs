package com.flashsphere.privatednsqs.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.flashsphere.privatednsqs.datastore.DnsProvider
import com.flashsphere.privatednsqs.datastore.IdGenerator
import com.flashsphere.privatednsqs.datastore.ImageIdGenerator
import com.flashsphere.privatednsqs.datastore.PreferenceKey
import com.flashsphere.privatednsqs.datastore.PreferenceKeys
import com.flashsphere.privatednsqs.datastore.get
import com.flashsphere.privatednsqs.datastore.update
import com.flashsphere.privatednsqs.hilt.ComputeDispatcher
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.TemporaryDnsState
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEmpty
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber

@Singleton
class SettingsRepository @Inject constructor(
    val dataStore: DataStore<Preferences>,
    private val json: Json,
    @ComputeDispatcher private val computeDispatcher: CoroutineDispatcher,
) {
    suspend fun getNextId(): Long {
        return IdGenerator.getNextId(dataStore)
    }

    suspend fun getNextImageId(): Long {
        return ImageIdGenerator.getNextId(dataStore)
    }

    private fun <T> getFlow(pref: PreferenceKey<T>): Flow<T> {
        return dataStore.data
            .map { it.get(pref) }
            .distinctUntilChanged()
    }

    fun <T> getStateFlow(
        coroutineScope: CoroutineScope,
        pref: PreferenceKey<T>,
        started: SharingStarted = SharingStarted.Eagerly,
    ): StateFlow<T> {
        return getFlow(pref)
            .stateIn(
                scope = coroutineScope,
                started = started,
                initialValue = pref.defaultValue,
            )
    }

    private suspend fun <T> update(pref: PreferenceKey<T>, value: T) {
        dataStore.update(pref, value)
    }

    fun getDnsOffToggleFlow(): Flow<Boolean> {
        return getFlow(PreferenceKeys.DNS_OFF_TOGGLE)
    }

    suspend fun getDnsOffToggle(): Boolean {
        return dataStore.get(PreferenceKeys.DNS_OFF_TOGGLE)
    }

    suspend fun updateDnsOffToggle(value: Boolean) {
        return update(PreferenceKeys.DNS_OFF_TOGGLE, value)
    }

    fun getDnsAutoToggleFlow(): Flow<Boolean> {
        return getFlow(PreferenceKeys.DNS_AUTO_TOGGLE)
    }

    suspend fun getDnsAutoToggle(): Boolean {
        return dataStore.get(PreferenceKeys.DNS_AUTO_TOGGLE)
    }

    suspend fun updateDnsAutoToggle(value: Boolean) {
        return update(PreferenceKeys.DNS_AUTO_TOGGLE, value)
    }

    suspend fun getRequireUnlock(): Boolean {
        return dataStore.get(PreferenceKeys.REQUIRE_UNLOCK)
    }

    suspend fun updateRequireUnlock(value: Boolean) {
        return update(PreferenceKeys.REQUIRE_UNLOCK, value)
    }

    suspend fun getShowInTileTitle(): Boolean {
        return dataStore.get(PreferenceKeys.SHOW_IN_TILE_TITLE)
    }

    suspend fun updateShowInTileTitle(value: Boolean) {
        return update(PreferenceKeys.SHOW_IN_TILE_TITLE, value)
    }

    suspend fun getDnsAutoAsInactiveTile(): Boolean {
        return dataStore.get(PreferenceKeys.DNS_AUTO_AS_INACTIVE_TILE)
    }

    suspend fun updateDnsAutoAsInactiveTile(value: Boolean) {
        return update(PreferenceKeys.DNS_AUTO_AS_INACTIVE_TILE, value)
    }

    suspend fun getShowTemporaryDns(): Boolean {
        return dataStore.get(PreferenceKeys.SHOW_TEMPORARY_DNS)
    }

    suspend fun updateShowTemporaryDns(value: Boolean) {
        return update(PreferenceKeys.SHOW_TEMPORARY_DNS, value)
    }

    suspend fun updateTempDnsEndTime(endTime: Long) {
        update(PreferenceKeys.TEMP_DNS_END_TIME, endTime)
    }

    suspend fun updateTempDnsPrevConfig(config: DnsConfiguration) {
        val value = when (config) {
            is DnsConfiguration.Off -> "off"
            is DnsConfiguration.Auto -> "auto"
            is DnsConfiguration.On -> "on:${config.hostname}"
        }
        update(PreferenceKeys.TEMP_DNS_PREV, value)
    }

    fun getTemporaryDnsStateFlow(coroutineScope: CoroutineScope): StateFlow<TemporaryDnsState?> {
        return combine(
            dataStore.data,
            getEnabledDnsConfigurationsFlow()
        ) { prefs, configs ->
            val endTime = prefs.get(PreferenceKeys.TEMP_DNS_END_TIME)
            if (System.currentTimeMillis() >= endTime) return@combine null

            val serialized = prefs.get(PreferenceKeys.TEMP_DNS_PREV)
            val previousConfig = resolveDnsConfiguration(serialized, configs)
            TemporaryDnsState(previousConfig, endTime)
        }.distinctUntilChanged().stateIn(
            scope = coroutineScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )
    }

    fun getDnsOffShortcutFlow(): Flow<Boolean> {
        return getFlow(PreferenceKeys.DNS_OFF_SHORTCUT)
    }

    suspend fun getDnsOffShortcut(): Boolean {
        return dataStore.get(PreferenceKeys.DNS_OFF_SHORTCUT)
    }

    suspend fun updateDnsOffShortcut(value: Boolean) {
        return update(PreferenceKeys.DNS_OFF_SHORTCUT, value)
    }

    fun getDnsAutoShortcutFlow(): Flow<Boolean> {
        return getFlow(PreferenceKeys.DNS_AUTO_SHORTCUT)
    }

    suspend fun getDnsAutoShortcut(): Boolean {
        return dataStore.get(PreferenceKeys.DNS_AUTO_SHORTCUT)
    }

    suspend fun updateDnsAutoShortcut(value: Boolean) {
        return update(PreferenceKeys.DNS_AUTO_SHORTCUT, value)
    }

    fun getDnsToggleShortcutFlow(): Flow<Boolean> {
        return getFlow(PreferenceKeys.DNS_TOGGLE_SHORTCUT)
    }

    suspend fun getDnsToggleShortcut(): Boolean {
        return dataStore.get(PreferenceKeys.DNS_TOGGLE_SHORTCUT)
    }

    suspend fun updateDnsToggleShortcut(value: Boolean) {
        return update(PreferenceKeys.DNS_TOGGLE_SHORTCUT, value)
    }

    fun getDnsProvidersFlow(): Flow<List<DnsProvider>> {
        return getFlow(PreferenceKeys.DNS_PROVIDERS)
            .map {
                withContext(computeDispatcher) {
                    runCatching { json.decodeFromString<List<DnsProvider>>(it) }
                        .getOrElse { e ->
                            Timber.e(e, "Failed to decode json")
                            emptyList()
                        }
                }
            }
    }

    suspend fun getDnsProviders(): List<DnsProvider> {
        return getDnsProvidersFlow().first()
    }

    fun getEnabledDnsProvidersFlow(): Flow<Sequence<DnsProvider>> {
        return getDnsProvidersFlow().map { list ->
            list.asSequence().filter { it.enabled }
        }
    }

    suspend fun updateDnsProviders(dnsProviders: List<DnsProvider>) {
        val json = withContext(computeDispatcher) {
            json.encodeToString(dnsProviders)
        }
        dataStore.update(PreferenceKeys.DNS_PROVIDERS, json)
    }

    fun getEnabledDnsConfigurationsFlow(): Flow<List<DnsConfiguration>> {
        return combine(
            getDnsOffToggleFlow(),
            getDnsAutoToggleFlow(),
            getEnabledDnsProvidersFlow(),
        ) { dnsOffToggle, dnsAutoToggle, dnsProviders ->
            buildList {
                if (dnsOffToggle) {
                    add(DnsConfiguration.Off)
                }
                if (dnsAutoToggle) {
                    add(DnsConfiguration.Auto)
                }
                dnsProviders.forEach {
                    add(DnsConfiguration.On(it.hostname, it.label, it.icon))
                }
            }
        }.onEmpty { emit(emptyList()) }
    }
}

fun resolveDnsConfiguration(serialized: String, availableConfigs: List<DnsConfiguration>): DnsConfiguration {
    if (serialized == "off") return DnsConfiguration.Off
    if (serialized == "auto") return DnsConfiguration.Auto
    if (serialized.startsWith("on:")) {
        val hostname = serialized.substringAfter("on:")
        return availableConfigs.asSequence()
            .filterIsInstance<DnsConfiguration.On>()
            .firstOrNull { it.hostname.equals(hostname, ignoreCase = true) }
            ?: DnsConfiguration.On(hostname = hostname, label = null, icon = null)
    }
    return DnsConfiguration.Auto
}
