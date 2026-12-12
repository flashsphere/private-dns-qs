package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.endsWith
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isGreaterThan
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
import com.flashsphere.privatednsqs.room.DnsProvider
import com.flashsphere.privatednsqs.ui.DnsProviderDeleted
import com.flashsphere.privatednsqs.util.iconsDir
import dagger.hilt.android.testing.HiltAndroidTest
import io.mockk.coVerify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class DeleteDnsProviderTest : BaseViewModelTest() {
    @Test
    fun deleteDnsProvider() = runTest(timeout = 10.seconds) {
        val currentIcon = File(context.iconsDir, "test-icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }

        val settingsRepository = createSettingsRepository(backgroundScope)
        val dnsProviders = appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "one.one.one.one",
                enabled = true,
                icon = currentIcon.name,
            ),
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(settingsRepository)
        advanceUntilIdle()

        val deferred = async {
            viewModel.snackbarMessages.first()
        }

        viewModel.deleteDnsProvider(dnsProviders[0])
        advanceUntilIdle()

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).isEmpty()
            assertThat(currentIcon.exists()).isFalse()

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)
        }

        val message = deferred.getCompleted()
        assertThat(message).isInstanceOf<DnsProviderDeleted>()

        message as DnsProviderDeleted
        message.dnsProvider.let { dnsProvider ->
            assertThat(dnsProvider.id).isGreaterThan(0)
            assertThat(dnsProvider.hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProvider.enabled).isEqualTo(true)
            assertThat(dnsProvider.icon).isNotNull().endsWith(".png")
            assertThat(File(dnsProvider.icon!!).readBytes())
                .isEqualTo(readFromAssetsAsBytes("icons/icon.png"))
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(0)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(1)

        coVerify(exactly = 1) {
            shortcutManager.disableShortcut(message.dnsProvider)
        }
    }
}
