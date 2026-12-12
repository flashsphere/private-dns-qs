package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isGreaterThan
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
class UpdateDnsProviderTest : BaseViewModelTest() {

    @Test
    fun updateDnsProvider_with_different_hostname_and_no_icon() = runTest(timeout = 10.seconds) {
        val currentIcon = File(context.iconsDir, "test-icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }

        val existingDnsProviders = appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "one.one.one.one",
                enabled = true,
                icon = currentIcon.name,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        viewModel.updateDnsProvider(existingDnsProviders[0], "dns.google", null)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(1)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].hostname).isEqualTo("dns.google")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].icon).isNull()
            assertThat(dnsProviders[0].position).isEqualTo(1)
            assertThat(currentIcon.exists()).isFalse()

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)

            coVerify(exactly = 1) {
                shortcutManager.updateShortcut(dnsProviders[0])
            }
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(0)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
    }

    @Test
    fun updateDnsProvider_with_different_hostname_and_same_icon() = runTest(timeout = 10.seconds) {
        val assetIconFile = readFromAssetsAsBytes("icons/icon.png")
        val currentIcon = File(context.iconsDir, "test-icon.png").apply {
            copy(assetIconFile, this)
        }

        val existingDnsProviders = appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "one.one.one.one",
                enabled = true,
                icon = currentIcon.name,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        viewModel.updateDnsProvider(dnsProvider = existingDnsProviders[0], hostname = "dns.google", label = null, iconFile = currentIcon)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(1)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].hostname).isEqualTo("dns.google")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].icon).isEqualTo(currentIcon.name)
            assertThat(dnsProviders[0].position).isEqualTo(1)

            assertThat(File(context.iconsDir, dnsProviders[0].icon!!).readBytes())
                .isEqualTo(assetIconFile)

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)

            coVerify(exactly = 1) {
                shortcutManager.updateShortcut(dnsProviders[0])
            }
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
    }

    @Test
    fun updateDnsProvider_with_different_icon() = runTest(timeout = 10.seconds) {
        val currentIcon = File(context.iconsDir, "test-icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }
        val assetNewIcon = readFromAssetsAsBytes("icons/icon2.png")
        val newIcon = File(context.cacheDir, "new-icon.png").apply {
            copy(assetNewIcon, this)
        }

        val existingDnsProviders = appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "one.one.one.one",
                enabled = true,
                icon = currentIcon.name,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel( createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        viewModel.updateDnsProvider(dnsProvider = existingDnsProviders[0], hostname = "one.one.one.one", label = null, iconFile = newIcon)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(1)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].icon).isEqualTo(newIcon.name)

            assertThat(File(context.iconsDir, dnsProviders[0].icon!!).readBytes())
                .isEqualTo(assetNewIcon)
            assertThat(currentIcon.exists()).isFalse()

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)

            coVerify(exactly = 1) {
                shortcutManager.updateShortcut(dnsProviders[0])
            }
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
    }
}
