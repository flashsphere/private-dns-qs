package com.flashsphere.privatednsqs.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.flashsphere.privatednsqs.repository.AppRepository
import com.flashsphere.privatednsqs.room.DnsProvider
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
            mutablePrefs.remove(PreferenceKeys.ID_SEQUENCE)
        }

        if (mutablePrefs.contains(PreferenceKeys.DNS_PROVIDERS)) {
            val existingList = mutablePrefs[PreferenceKeys.DNS_PROVIDERS]?.let {
                runCatching {
                    json.decodeFromString<List<DnsProvider>>(it)
                }.getOrElse { emptyList() }
            } ?: emptyList()

            Timber.d("Migrating existing %d dns providers", existingList.size)
            appRepository.addDnsProviders(existingList)
            mutablePrefs.remove(PreferenceKeys.DNS_PROVIDERS)
        } else {
            PrivateDns.getHostname(context.contentResolver)
                ?.takeIf { it.isNotBlank() }
                ?.let { hostname ->
                    val dnsProvider = DnsProvider(
                        hostname = hostname,
                    )
                    appRepository.addDnsProvider(dnsProvider)
                }
        }

        mutablePrefs[PreferenceKeys.VERSION.key] = PreferenceKeys.VERSION.defaultValue
        return mutablePrefs.toPreferences()
    }
}