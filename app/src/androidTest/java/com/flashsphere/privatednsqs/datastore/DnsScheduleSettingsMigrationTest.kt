package com.flashsphere.privatednsqs.datastore

import androidx.datastore.preferences.core.edit
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import com.flashsphere.privatednsqs.BaseTest
import com.flashsphere.privatednsqs.room.DnsSchedule
import com.flashsphere.privatednsqs.util.DnsMode
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class DnsScheduleSettingsMigrationTest(
    private val dnsModeJson: String,
    private val hostname: String?,
    private val expectedDnsMode: DnsMode,
    private val expectedHostName: String?,
) : BaseTest() {
    @Test
    fun migrate_dns_schedule() = runTest {
        val migration = SettingsMigration(context, json, appRepository)

        val existingJson = """
            {
                "mode": "$dnsModeJson",
                "hostname": ${hostname?.let { "\"$it\"" }},
                "applyAtEpochMillis": "1234567"
            }
        """.trimIndent()

        @Suppress("DEPRECATION")
        settingsRepository.dataStore.edit {
            it[PreferenceKeys.VERSION.key] = 2
            it[PreferenceKeys.DNS_SCHEDULE] = existingJson
        }

        dataStoreScope.coroutineContext.job.cancelAndJoin()

        dataStoreScope = createDataStoreScope()
        dataStore = createDataStore(migrations = listOf(migration))

        val prefs = dataStore.data.first()
        assertThat(prefs[PreferenceKeys.VERSION.key]).isEqualTo(PreferenceKeys.VERSION.defaultValue)

        @Suppress("DEPRECATION")
        assertThat(prefs.contains(PreferenceKeys.DNS_SCHEDULE)).isFalse()

        val dnsSchedule = appDatabase.dnsScheduleDao().get()
        assertThat(dnsSchedule).isNotNull().given {
            assertThat(it.id).isEqualTo(DnsSchedule.SINGLE_ROW_ID)
            assertThat(it.mode).isEqualTo(expectedDnsMode)
            assertThat(it.hostname).isEqualTo(expectedHostName)
            assertThat(it.applyAtEpochMillis).isEqualTo(1234567L)
        }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "mode = {0}, hostname = {1}")
        fun data(): Collection<Array<Any?>> = listOf(
            arrayOf("off", null, DnsMode.Off, null),
            arrayOf("auto", null, DnsMode.Auto, null),
            arrayOf("on", "one.one.one.one", DnsMode.On, "one.one.one.one"),
        )
    }
}
