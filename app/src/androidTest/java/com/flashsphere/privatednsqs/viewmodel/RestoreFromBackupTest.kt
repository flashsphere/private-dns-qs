package com.flashsphere.privatednsqs.viewmodel

import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.endsWith
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
import com.flashsphere.privatednsqs.ui.RestoreCompleted
import com.flashsphere.privatednsqs.util.iconsDir
import dagger.hilt.android.testing.HiltAndroidTest
import io.mockk.coVerify
import io.mockk.verify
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
class RestoreFromBackupTest : BaseViewModelTest() {
    @Test
    fun restore() = runTest(timeout = 10.seconds) {
        val settingsRepository = createSettingsRepository(backgroundScope)
        val viewModel = createViewModel(settingsRepository)
        advanceUntilIdle()

        val deferred = async { viewModel.snackbarMessages.first() }

        val inputFile = File(tempDir, "backup.txt").also {
            copyFromAssets("backup/backup.txt", it)
        }

        viewModel.restore(inputFile.toUri())
        advanceUntilIdle()

        assertThat(deferred.await()).isEqualTo(RestoreCompleted)

        assertThat(settingsRepository.getDnsOffToggle()).isEqualTo(false)
        assertThat(settingsRepository.getDnsAutoToggle()).isEqualTo(true)
        assertThat(settingsRepository.getRequireUnlock()).isEqualTo(true)
        assertThat(settingsRepository.getShowInTileTitle()).isEqualTo(true)
        assertThat(settingsRepository.getDnsAutoAsInactiveTile()).isEqualTo(true)
        assertThat(settingsRepository.getDnsOffShortcut()).isEqualTo(true)
        assertThat(settingsRepository.getDnsAutoShortcut()).isEqualTo(true)
        assertThat(settingsRepository.getDnsToggleShortcut()).isEqualTo(true)

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).hasSize(2)

            assertThat(dnsProviders[0].id).isGreaterThan(0)
            assertThat(dnsProviders[0].hostname).isEqualTo("one.one.one.one")
            assertThat(dnsProviders[0].enabled).isEqualTo(true)
            assertThat(dnsProviders[0].shortcutEnabled).isEqualTo(false)
            assertThat(dnsProviders[0].icon).isNotNull().endsWith(".png")
            assertThat(dnsProviders[0].position).isEqualTo(1)

            assertThat(File(context.iconsDir, dnsProviders[0].icon!!).readBytes())
                .isEqualTo(readFromAssetsAsBytes("icons/icon.png"))

            assertThat(dnsProviders[1].id).isGreaterThan(0)
            assertThat(dnsProviders[1].hostname).isEqualTo("dns.google")
            assertThat(dnsProviders[1].enabled).isEqualTo(false)
            assertThat(dnsProviders[0].shortcutEnabled).isEqualTo(false)
            assertThat(dnsProviders[1].icon).isNull()
            assertThat(dnsProviders[1].position).isEqualTo(2)

            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)

        coVerify(exactly = 1) { imageOperations.processIcon(any()) }
        coVerify(exactly = 2) { shortcutManager.updateShortcuts() }
        verify(exactly = 1) {
            shortcutManager.disableShortcuts(withArg { list -> assertThat(list).isEmpty() })
        }
    }

    @Test
    fun restore_without_new_fields() = runTest(timeout = 10.seconds) {
        val settingsRepository = createSettingsRepository(backgroundScope)
        val viewModel = createViewModel(settingsRepository)
        advanceUntilIdle()

        val deferred = async { viewModel.snackbarMessages.first() }

        val inputFile = File(context.cacheDir, "backup.txt").also {
            it.writeText(
                """
                    {"version":"1","dnsOffToggle":false,"dnsAutoToggle":true,"requireUnlock":true,"dnsProviders":[]}
                """.trimIndent()
            )
        }

        viewModel.restore(inputFile.toUri())
        advanceUntilIdle()

        assertThat(deferred.await()).isEqualTo(RestoreCompleted)

        assertThat(settingsRepository.getDnsOffToggle()).isEqualTo(false)
        assertThat(settingsRepository.getDnsAutoToggle()).isEqualTo(true)
        assertThat(settingsRepository.getRequireUnlock()).isEqualTo(true)
        assertThat(settingsRepository.getShowInTileTitle()).isEqualTo(false)
        assertThat(settingsRepository.getDnsAutoAsInactiveTile()).isEqualTo(false)

        appRepository.getDnsProviders().let { dnsProviders ->
            assertThat(dnsProviders).isEmpty()
            assertThat(viewModel.dnsProviders.toList()).isEqualTo(dnsProviders)
        }

        assertThat(context.iconsDir.countEntries()).isEqualTo(0)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)

        coVerify(exactly = 0) { imageOperations.processIcon(any()) }
        coVerify(exactly = 2) { shortcutManager.updateShortcuts() }
        verify(exactly = 1) {
            shortcutManager.disableShortcuts(withArg { list -> assertThat(list).isEmpty() })
        }
    }
}
