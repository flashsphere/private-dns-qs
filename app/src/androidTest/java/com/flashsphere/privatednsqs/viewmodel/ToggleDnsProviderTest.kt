package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
import com.flashsphere.privatednsqs.room.DnsProvider
import com.flashsphere.privatednsqs.util.iconsDir
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ToggleDnsProviderTest : BaseViewModelTest() {
    @Test
    fun toggleDnsProvider() = runTest(timeout = 10.seconds) {
        val currentIcon = File(context.iconsDir, "test-icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }

        val existingDnsProviders = appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "one.one.one.one",
                enabled = true,
                icon = currentIcon.name,
            ),
            DnsProvider(
                hostname = "dns.google",
                enabled = true,
                icon = null,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        viewModel.toggleDnsProvider(existingDnsProviders[0], false)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(2)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProviders[0].enabled).isEqualTo(false)
            assertThat(dnsProviders[0].icon).isNotNull()
            assertThat(dnsProviders[0].position).isEqualTo(1)

            assertThat(dnsProviders[1].id).isGreaterThan(0)
            assertThat(dnsProviders[1].hostname).isEqualTo("dns.google")
            assertThat(dnsProviders[1].enabled).isEqualTo(true)
            assertThat(dnsProviders[1].icon).isNull()
            assertThat(dnsProviders[1].position).isEqualTo(2)

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
    }
}
