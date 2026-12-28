package com.flashsphere.privatednsqs.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.flashsphere.privatednsqs.repository.AppRepository
import com.flashsphere.privatednsqs.room.DnsProvider
import com.flashsphere.privatednsqs.room.DnsSchedule
import com.flashsphere.privatednsqs.util.PrivateDns
import kotlinx.serialization.json.Json
import timber.log.Timber

class SettingsMigration(
    private val context: Context,
    private val json: Json,
    private val appRepository: AppRepository,
) : DataMigration<Preferences> {
    override suspend fun cleanUp() {
    }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val version = currentData[PreferenceKeys.VERSION.key]
        return version == null || version < PreferenceKeys.VERSION.defaultValue
    }

    @Suppress("DEPRECATION")
    override suspend fun migrate(currentData: Preferences): Preferences {
        val mutablePrefs = currentData.toMutablePreferences()

        if (mutablePrefs.contains(PreferenceKeys.FIRST_RUN)) {
            mutablePrefs.remove(PreferenceKeys.FIRST_RUN)
        }

        if (mutablePrefs.contains(PreferenceKeys.DNS_ON_TOGGLE)) {
            mutablePrefs.remove(PreferenceKeys.DNS_ON_TOGGLE)
        }

        if (mutablePrefs.contains(PreferenceKeys.ID_SEQUENCE)) {
            migrateIdSequence(mutablePrefs)
        }

        if (mutablePrefs.contains(PreferenceKeys.DNS_PROVIDERS)) {
            migrateDnsProviders(mutablePrefs)
        }

        if (mutablePrefs.contains(PreferenceKeys.DNS_SCHEDULE)) {
            migrateDnsSchedule(mutablePrefs)
        }

        if (mutablePrefs[PreferenceKeys.VERSION.key] == null) {
            populateCurrentDnsProvider()
        }

        mutablePrefs[PreferenceKeys.VERSION.key] = PreferenceKeys.VERSION.defaultValue
        return mutablePrefs.toPreferences()
    }

    @Suppress("DEPRECATION")
    private suspend fun migrateIdSequence(mutablePrefs: MutablePreferences) {
        val id = (mutablePrefs.asMap()[PreferenceKeys.ID_SEQUENCE] as? Number)?.toLong() ?: return
        appRepository.migrateDnsProviderSequence(id)
        mutablePrefs.remove(PreferenceKeys.ID_SEQUENCE)
    }

    @Suppress("DEPRECATION")
    private suspend fun migrateDnsProviders(mutablePrefs: MutablePreferences) {
        val existingList = mutablePrefs[PreferenceKeys.DNS_PROVIDERS]?.let {
            runCatching {
                json.decodeFromString<List<DnsProvider>>(it)
            }.getOrNull()
        } ?: return

        Timber.d("Migrating existing %d dns providers", existingList.size)
        appRepository.replaceAllDnsProviders(existingList)
        mutablePrefs.remove(PreferenceKeys.DNS_PROVIDERS)
    }

    private suspend fun populateCurrentDnsProvider() {
        PrivateDns.getHostname(context.contentResolver)
            ?.takeIf { it.isNotBlank() }
            ?.let { hostname ->
                val dnsProvider = DnsProvider(
                    hostname = hostname,
                )
                Timber.d("Populating current dns providers")
                appRepository.addDnsProvider(dnsProvider)
            }
    }

    @Suppress("DEPRECATION")
    private suspend fun migrateDnsSchedule(mutablePrefs: MutablePreferences) {
        val existingDnsSchedule = mutablePrefs[PreferenceKeys.DNS_SCHEDULE]?.let {
            runCatching {
                json.decodeFromString<DnsSchedule>(it)
            }.getOrNull()
        } ?: return

        Timber.d("Migrating existing dns schedule")
        appRepository.updateDnsSchedule(existingDnsSchedule)

        mutablePrefs.remove(PreferenceKeys.DNS_SCHEDULE)
    }
}
