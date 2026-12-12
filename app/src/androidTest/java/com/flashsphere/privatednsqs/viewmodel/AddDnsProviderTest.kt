package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNull
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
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
class AddDnsProviderTest : BaseViewModelTest() {
    @Test
    fun addDnsProvider() = runTest(timeout = 10.seconds) {
        val viewModel = createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        val assetIconFile = readFromAssetsAsBytes("icons/icon.png")
        val inputIconFile = File(tempDir, "test-icon.png").apply {
            copy(assetIconFile, this)
        }

        viewModel.addDnsProvider(hostname = "one.one.one.one", label = "Cloudflare", iconFile = inputIconFile)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(1)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProviders[0].label).isEqualTo("Cloudflare")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].icon).isEqualTo(inputIconFile.name)
            assertThat(dnsProviders[0].position).isEqualTo(1)

            assertThat(File(context.iconsDir, dnsProviders[0].icon!!).readBytes())
                .isEqualTo(assetIconFile)

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)
        }

        viewModel.addDnsProvider(hostname = "dns.google", label = null)
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(2)

            assertThat(dnsProviders[1].id).isGreaterThan(0)
            assertThat(dnsProviders[1].hostname).isEqualTo("dns.google")
            assertThat(dnsProviders[1].label).isNull()
            assertThat(dnsProviders[1].enabled).isEqualTo(true)
            assertThat(dnsProviders[1].icon).isNull()
            assertThat(dnsProviders[1].position).isEqualTo(2)

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
        assertThat(tempDir.countEntries()).isEqualTo(0)
    }
}
