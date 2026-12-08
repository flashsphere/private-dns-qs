package com.flashsphere.privatednsqs.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.flashsphere.privatednsqs.datastore.DnsProvider
import com.flashsphere.privatednsqs.datastore.DnsSchedule
import com.flashsphere.privatednsqs.datastore.IdGenerator
import com.flashsphere.privatednsqs.datastore.ImageIdGenerator
import com.flashsphere.privatednsqs.datastore.PreferenceKey
import com.flashsphere.privatednsqs.datastore.PreferenceKeys
import com.flashsphere.privatednsqs.datastore.get
import com.flashsphere.privatednsqs.datastore.update
import com.flashsphere.privatednsqs.hilt.ComputeDispatcher
import com.flashsphere.privatednsqs.util.DnsConfigSchedule
import com.flashsphere.privatednsqs.util.DnsConfiguration
import com.flashsphere.privatednsqs.util.DnsMode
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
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

    private fun getDnsScheduleFlow(): Flow<DnsSchedule?> {
        return getFlow(PreferenceKeys.DNS_SCHEDULE)
            .map {
                if (it.isNotBlank()) {
                    withContext(computeDispatcher) {
                        runCatching { json.decodeFromString<DnsSchedule>(it) }
                            .onFailure { e ->
                                Timber.e(e, "Failed to decode dns schedule json")
                            }
                            .getOrNull()
                    }
                } else {
                    null
                }
            }
    }

    fun getDnsConfigScheduleFlow(): Flow<DnsConfigSchedule?> {
        return combine(
            getDnsScheduleFlow(),
            getDnsProvidersFlow(),
        ) { schedule, dnsProviders ->
            if (schedule == null) return@combine null

            val dnsConfig = when (schedule.mode) {
                DnsMode.Off -> DnsConfiguration.Off
                DnsMode.Auto -> DnsConfiguration.Auto
                DnsMode.On -> {
                    val hostname = schedule.hostname?.takeIf { it.isNotBlank() } ?: return@combine null
                    val provider = dnsProviders.firstOrNull { it.hostname == hostname }
                    DnsConfiguration.On(
                        hostname = provider?.hostname ?: hostname,
                        label = provider?.label,
                        icon = provider?.icon,
                    )
                }
            }
            DnsConfigSchedule(
                config = dnsConfig,
                applyAtEpochMillis = schedule.applyAtEpochMillis,
            )
        }.distinctUntilChanged()
    }

    suspend fun getDnsConfigSchedule(): DnsConfigSchedule? {
        return getDnsConfigScheduleFlow().firstOrNull()
    }

    suspend fun updateDnsSchedule(dnsConfigSchedule: DnsConfigSchedule) {
        val (config, applyAtEpochMillis) = dnsConfigSchedule
        updateDnsSchedule(DnsSchedule(
            mode = config.mode,
            hostname = when (config) {
                is DnsConfiguration.On -> config.hostname
                else -> null
            },
            applyAtEpochMillis = applyAtEpochMillis,
        ))
    }

    suspend fun updateDnsSchedule(dnsSchedule: DnsSchedule?) {
        val json = if (dnsSchedule != null) {
            withContext(computeDispatcher) {
                json.encodeToString(dnsSchedule)
            }
        } else {
            ""
        }
        dataStore.update(PreferenceKeys.DNS_SCHEDULE, json)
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

    suspend fun updateDnsProviders(dnsProviders: List<DnsProvider>) {
        val json = withContext(computeDispatcher) {
            json.encodeToString(dnsProviders)
        }
        dataStore.update(PreferenceKeys.DNS_PROVIDERS, json)
    }
}
