package com.flashsphere.privatednsqs.datastore

import android.provider.Settings
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import com.flashsphere.privatednsqs.BaseTest
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_SPECIFIER
import com.flashsphere.privatednsqs.room.DnsProvider
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

class SettingsMigrationTest : BaseTest() {
    @Before
    fun setUp() {
        mockkStatic(Settings.Global::class)
    }

    @After
    fun tearDown() {
        unmockkStatic(Settings.Global::class)
    }

    @Test
    fun current_private_dns_populated_when_new() = runTest {
        every { Settings.Global.getString(any(), PRIVATE_DNS_SPECIFIER) } returns "one.one.one.one"

        val migration = SettingsMigration(context, json, appRepository)

        dataStoreScope.coroutineContext.job.cancelAndJoin()
        dataStoreScope = createDataStoreScope()
        dataStore = createDataStore(migrations = listOf(migration))

        val prefs = dataStore.data.first()
        assertThat(prefs[PreferenceKeys.VERSION.key]).isEqualTo(PreferenceKeys.VERSION.defaultValue)

        val dnsProviders = appRepository.getDnsProviders()
        assertThat(dnsProviders).hasSize(1)

        with(dnsProviders[0]) {
            assertThat(id).isEqualTo(1)
            assertThat(hostname).isEqualTo("one.one.one.one")
            assertThat(position).isEqualTo(1)
        }
    }

    @Test
    fun current_private_dns_not_populated_when_not_new() = runTest {
        every { Settings.Global.getString(any(), PRIVATE_DNS_SPECIFIER) } returns "one.one.one.one"

        val migration = SettingsMigration(context, json, appRepository)

        settingsRepository.dataStore.edit {
            it[PreferenceKeys.VERSION.key] = PreferenceKeys.VERSION.defaultValue - 1
        }

        dataStoreScope.coroutineContext.job.cancelAndJoin()
        dataStoreScope = createDataStoreScope()
        dataStore = createDataStore(migrations = listOf(migration))

        val prefs = dataStore.data.first()
        assertThat(prefs[PreferenceKeys.VERSION.key]).isEqualTo(PreferenceKeys.VERSION.defaultValue)

        val dnsProviders = appRepository.getDnsProviders()
        assertThat(dnsProviders).isEmpty()
    }

    @Test
    fun migrate_existing_int_id_seq() = runTest {
        val migration = SettingsMigration(context, json, appRepository)

        val legacyKey = intPreferencesKey(@Suppress("DEPRECATION") PreferenceKeys.ID_SEQUENCE.name)
        val existingIdSeq = 10

        settingsRepository.dataStore.edit {
            it[PreferenceKeys.VERSION.key] = 2
            it[legacyKey] = existingIdSeq
        }

        dataStoreScope.coroutineContext.job.cancelAndJoin()

        dataStoreScope = createDataStoreScope()
        dataStore = createDataStore(migrations = listOf(migration))

        val prefs = dataStore.data.first()
        assertThat(prefs[PreferenceKeys.VERSION.key]).isEqualTo(PreferenceKeys.VERSION.defaultValue)

        appRepository.addDnsProvider(DnsProvider(hostname = "dns.google"))
        val dnsProviders = appRepository.getDnsProviders()
        assertThat(dnsProviders).hasSize(1)
        with(dnsProviders[0]) {
            assertThat(id).isEqualTo(existingIdSeq.toLong() + 1)
            assertThat(hostname).isEqualTo("dns.google")
            assertThat(position).isEqualTo(1)
        }
    }

    @Test
    fun migrate_existing_dns_providers_and_id_seq() = runTest {
        val migration = SettingsMigration(context, json, appRepository)

        val existingIdSeq = 10L
        val existingJson = """
            [{
                "id": "3",
                "hostname": "one.one.one.one",
                "label": "Cloudflare",
                "shortcutEnabled": false,
                "enabled": true,
                "icon": "icon1.png"
            },
            {
                "id": "5",
                "hostname": "dns.google",
                "label": "Google",
                "shortcutEnabled": true,
                "enabled": true,
                "icon": "icon2.png"
            },
            {
                "id": "6",
                "hostname": "dns.quad9.net",
                "label": null,
                "shortcutEnabled": false,
                "enabled": false,
                "icon": null
            }]
        """.trimIndent()

        settingsRepository.dataStore.edit {
            it[PreferenceKeys.VERSION.key] = 2
            it[@Suppress("DEPRECATION") PreferenceKeys.ID_SEQUENCE] = existingIdSeq
            it[@Suppress("DEPRECATION") PreferenceKeys.DNS_PROVIDERS] = existingJson
        }

        dataStoreScope.coroutineContext.job.cancelAndJoin()

        dataStoreScope = createDataStoreScope()
        dataStore = createDataStore(migrations = listOf(migration))

        val prefs = dataStore.data.first()
        assertThat(prefs[PreferenceKeys.VERSION.key]).isEqualTo(PreferenceKeys.VERSION.defaultValue)

        assertThat(@Suppress("DEPRECATION") prefs.contains(PreferenceKeys.ID_SEQUENCE)).isFalse()
        assertThat(@Suppress("DEPRECATION") prefs.contains(PreferenceKeys.DNS_PROVIDERS)).isFalse()

        val dnsProviders = appRepository.getDnsProviders()
        assertThat(dnsProviders).hasSize(3)

        with(dnsProviders[0]) {
            assertThat(id).isEqualTo(3)
            assertThat(hostname).isEqualTo("one.one.one.one")
            assertThat(label).isEqualTo("Cloudflare")
            assertThat(shortcutEnabled).isEqualTo(false)
            assertThat(enabled).isEqualTo(true)
            assertThat(icon).isEqualTo("icon1.png")
            assertThat(position).isEqualTo(1)
        }
        with(dnsProviders[1]) {
            assertThat(id).isEqualTo(5)
            assertThat(hostname).isEqualTo("dns.google")
            assertThat(label).isEqualTo("Google")
            assertThat(shortcutEnabled).isEqualTo(true)
            assertThat(enabled).isEqualTo(true)
            assertThat(icon).isEqualTo("icon2.png")
            assertThat(position).isEqualTo(2)
        }
        with(dnsProviders[2]) {
            assertThat(id).isEqualTo(6)
            assertThat(hostname).isEqualTo("dns.quad9.net")
            assertThat(label).isNull()
            assertThat(shortcutEnabled).isEqualTo(false)
            assertThat(enabled).isEqualTo(false)
            assertThat(icon).isNull()
            assertThat(position).isEqualTo(3)
        }

        appRepository.addDnsProvider(DnsProvider(hostname = "dns.mullvad.net"))
        val updatedDnsProviders = appRepository.getDnsProviders()
        assertThat(updatedDnsProviders).hasSize(4)
        with(updatedDnsProviders[3]) {
            assertThat(id).isEqualTo(existingIdSeq + 1)
            assertThat(hostname).isEqualTo("dns.mullvad.net")
            assertThat(position).isEqualTo(4)
        }
    }
}
