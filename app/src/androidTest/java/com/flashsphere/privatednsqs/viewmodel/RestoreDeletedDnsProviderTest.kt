package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
import com.flashsphere.privatednsqs.room.DnsProvider
import com.flashsphere.privatednsqs.util.iconsDir
import dagger.hilt.android.testing.HiltAndroidTest
import io.mockk.coVerify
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
class RestoreDeletedDnsProviderTest : BaseViewModelTest() {
    @Test
    fun restoreDnsProvider() = runTest(timeout = 10.seconds) {
        val assetIconFile = readFromAssetsAsBytes("icons/icon.png")
        val iconFile = File(context.cacheDir, "test-icon.png").apply {
            copy(assetIconFile, this)
        }

        val settingsRepository = createSettingsRepository(backgroundScope)

        val deletedDnsProvider = DnsProvider(
            hostname = "one.one.one.one",
            enabled = true,
            icon = iconFile.absolutePath,
            position = 1,
        )
        val existingDnsProvider = appRepository.addDnsProvider(
            DnsProvider(
                hostname = "dns.google",
                enabled = true,
                icon = null,
                position = 1,
            )
        )
        advanceUntilIdle()

        val viewModel = createViewModel(settingsRepository)
        advanceUntilIdle()

        viewModel.restoreDnsProvider(deletedDnsProvider)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(2)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].id).isNotEqualTo(deletedDnsProvider.id)
            assertThat(dnsProviders[0].hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].icon).isEqualTo("test-icon.png")
            assertThat(dnsProviders[0].position).isEqualTo(1)
            assertThat(File(context.iconsDir, dnsProviders[0].icon!!).readBytes())
                .isEqualTo(assetIconFile)

            assertThat(dnsProviders[1].id).isEqualTo(existingDnsProvider.id)
            assertThat(dnsProviders[1].hostname).isEqualTo(existingDnsProvider.hostname)
            assertThat(dnsProviders[1].enabled).isEqualTo(existingDnsProvider.enabled)
            assertThat(dnsProviders[1].icon).isEqualTo(existingDnsProvider.icon)
            assertThat(dnsProviders[1].position).isEqualTo(2)
            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)

            coVerify(exactly = 1) {
                shortcutManager.updateShortcut(dnsProviders[0])
            }
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
    }

    @Test
    fun restoreDnsProvider_does_not_restore_if_hostname_is_in_list() = runTest(timeout = 10.seconds) {
        val assetIconFile = readFromAssetsAsBytes("icons/icon.png")
        val iconFile = File(context.cacheDir, "test-icon.png").apply {
            copy(assetIconFile, this)
        }

        val settingsRepository = createSettingsRepository(backgroundScope)

        val deletedDnsProvider = DnsProvider(
            hostname = "one.one.one.one",
            enabled = true,
            icon = iconFile.absolutePath,
            position = 1,
        )
        appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "dns.google",
                enabled = true,
                icon = null,
                position = 1,
            ),
            DnsProvider(
                hostname = "one.one.one.one",
                enabled = true,
                icon = null,
                position = 2,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(settingsRepository)
        advanceUntilIdle()

        viewModel.restoreDnsProvider(deletedDnsProvider)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(2)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].id).isNotEqualTo(deletedDnsProvider.id)
            assertThat(dnsProviders[0].hostname).isEqualTo("dns.google")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].icon).isNull()
            assertThat(dnsProviders[0].position).isEqualTo(1)

            assertThat(dnsProviders[1].id).isGreaterThan(0)
            assertThat(dnsProviders[1].id).isNotEqualTo(deletedDnsProvider.id)
            assertThat(dnsProviders[1].hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProviders[1].enabled).isEqualTo(true)
            assertThat(dnsProviders[1].icon).isNull()
            assertThat(dnsProviders[1].position).isEqualTo(2)

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)

            coVerify(exactly = 0) {
                shortcutManager.updateShortcut(any())
            }
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(0)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(1)
    }
}
