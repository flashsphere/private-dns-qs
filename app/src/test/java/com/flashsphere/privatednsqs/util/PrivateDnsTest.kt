package com.flashsphere.privatednsqs.util

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.flashsphere.privatednsqs.BaseTest
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_MODE
import com.flashsphere.privatednsqs.PrivateDnsConstants.PRIVATE_DNS_SPECIFIER
import com.flashsphere.privatednsqs.repository.AppRepository
import com.flashsphere.privatednsqs.repository.SettingsRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class PrivateDnsTest : BaseTest() {
    lateinit var context: Context
    lateinit var contentResolver: ContentResolver
    lateinit var appRepository: AppRepository
    lateinit var settingsRepository: SettingsRepository

    @Before
    fun setup() {
        mockkStatic(Settings.Global::class)
        mockkStatic(ContextCompat::class)

        contentResolver = mockk()
        context = mockk<Context>().also {
            every { it.contentResolver } returns contentResolver
        }
        appRepository = mockk<AppRepository>().also {
            every { it.getDnsProvidersFlow() } returns emptyFlow()
        }
        settingsRepository = mockk<SettingsRepository>().also {
            every { it.getDnsOffToggleFlow() } returns emptyFlow()
            every { it.getDnsAutoToggleFlow() } returns emptyFlow()
        }
    }

    @Test
    fun hasPermission_granted() = runTest(timeout = 10.seconds) {
        every { ContextCompat.checkSelfPermission(any(), any()) } returns
                PackageManager.PERMISSION_GRANTED

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        assertThat(privateDns.hasPermission()).isTrue()
    }

    @Test
    fun hasPermission_denied() = runTest(timeout = 10.seconds) {
        every { ContextCompat.checkSelfPermission(any(), any()) } returns
                PackageManager.PERMISSION_DENIED
        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        assertThat(privateDns.hasPermission()).isFalse()
    }

    @Test
    fun getCurrentDnsConfig_on() = runTest(timeout = 10.seconds) {
        val configs = createDnsConfigs()

        // current dns in configs
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.On.value
        every { Settings.Global.getString(any(), PRIVATE_DNS_SPECIFIER) } returns "dns.google"

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        privateDns.getCurrentDnsConfig(configs).also { dnsConfig ->
            assertThat(dnsConfig).isEqualTo(configs[3])
        }

        // current dns not in configs
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.On.value
        every { Settings.Global.getString(any(), PRIVATE_DNS_SPECIFIER) } returns "test"

        privateDns.getCurrentDnsConfig(configs).also { dnsConfig ->
            assertThat(configs.contains(dnsConfig)).isFalse()
            assertThat(dnsConfig).isNotNull().isInstanceOf<DnsConfiguration.On>()
            dnsConfig as DnsConfiguration.On
            assertThat(dnsConfig.hostname).isEqualTo("test")
            assertThat(dnsConfig.icon).isNull()
        }
    }

    @Test
    fun getCurrentDnsConfig_off() = runTest(timeout = 10.seconds) {
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.Off.value

        val configs = createDnsConfigs()

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        val dnsConfig = privateDns.getCurrentDnsConfig(configs)
        assertThat(dnsConfig).isEqualTo(configs[0])
    }

    @Test
    fun getCurrentDnsConfig_auto() = runTest(timeout = 10.seconds) {
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.Auto.value

        val configs = createDnsConfigs()

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        val dnsConfig = privateDns.getCurrentDnsConfig(configs)
        assertThat(dnsConfig).isEqualTo(configs[1])
    }

    @Test
    fun getNextDnsConfig() = runTest(timeout = 10.seconds) {
        val configs = createDnsConfigs()

        // from last to first
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.On.value
        every { Settings.Global.getString(any(), PRIVATE_DNS_SPECIFIER) } returns "dns.google"

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        privateDns.getNextDnsConfig(configs).also { dnsConfig ->
            assertThat(dnsConfig).isEqualTo(configs[0])
        }

        // from auto to on
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.Auto.value

        privateDns.getNextDnsConfig(configs).also { dnsConfig ->
            assertThat(dnsConfig).isEqualTo(configs[2])
        }

        // current dns not in configs
        every { Settings.Global.getString(any(), PRIVATE_DNS_MODE) } returns DnsMode.On.value
        every { Settings.Global.getString(any(), PRIVATE_DNS_SPECIFIER) } returns "test"

        privateDns.getNextDnsConfig(configs).also { dnsConfig ->
            assertThat(dnsConfig).isEqualTo(configs[0])
        }
    }

    @Test
    fun setDnsConfig_on_with_hostname() = runTest(timeout = 10.seconds) {
        every { Settings.Global.putString(any(), any(), any()) } returns true

        val dnsConfiguration = DnsConfiguration.On("one.one.one.one", null, null)

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        privateDns.setDnsConfig(dnsConfiguration)

        verify {
            Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, DnsMode.On.value)
            Settings.Global.putString(contentResolver, PRIVATE_DNS_SPECIFIER, dnsConfiguration.hostname)
        }
    }

    @Test
    fun setDnsConfig_off() = runTest(timeout = 10.seconds) {
        every { Settings.Global.putString(any(), any(), any()) } returns true

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        privateDns.setDnsConfig(DnsConfiguration.Off)

        verify {
            Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, DnsMode.Off.value)
        }
    }

    @Test
    fun setDnsConfig_auto() = runTest(timeout = 10.seconds) {
        every { Settings.Global.putString(any(), any(), any()) } returns true

        val privateDns = PrivateDns(context, appRepository, settingsRepository, mainDispatcherRule.testDispatcher)
        privateDns.setDnsConfig(DnsConfiguration.Auto)

        verify {
            Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, DnsMode.Auto.value)
        }
    }

    private fun createDnsConfigs(): List<DnsConfiguration> {
        return listOf(
            DnsConfiguration.Off,
            DnsConfiguration.Auto,
            DnsConfiguration.On("one.one.one.one", null, "1.png"),
            DnsConfiguration.On("dns.google", null, "2.png"),
        )
    }
}