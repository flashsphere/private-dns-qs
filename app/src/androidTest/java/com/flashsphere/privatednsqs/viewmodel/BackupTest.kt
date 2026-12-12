package com.flashsphere.privatednsqs.viewmodel

import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
import com.flashsphere.privatednsqs.room.DnsProvider
import com.flashsphere.privatednsqs.ui.BackupCompleted
import com.flashsphere.privatednsqs.util.iconsDir
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.skyscreamer.jsonassert.JSONAssert
import org.skyscreamer.jsonassert.JSONCompareMode
import java.io.File
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class BackupTest : BaseViewModelTest() {
    @Test
    fun backup() = runTest(timeout = 10.seconds) {
        val existingIconFile = File(context.iconsDir, "test-icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }

        val settingsRepository = createSettingsRepository(backgroundScope)
        settingsRepository.updateDnsOffToggle(false)
        settingsRepository.updateDnsAutoToggle(true)
        settingsRepository.updateRequireUnlock(true)
        settingsRepository.updateShowInTileTitle(true)
        settingsRepository.updateDnsAutoAsInactiveTile(true)
        appRepository.addDnsProviders(listOf(
            DnsProvider(
                hostname = "one.one.one.one",
                label = null,
                enabled = true,
                icon = existingIconFile.name,
            ),
            DnsProvider(
                hostname = "dns.google",
                label = "Google",
                enabled = false,
                icon = null,
            )
        ))
        advanceUntilIdle()

        val viewModel = createViewModel(settingsRepository)
        advanceUntilIdle()

        val deferred = async { viewModel.snackbarMessages.first() }

        val outputFile = File(tempDir, "backup.txt")
        viewModel.backup(outputFile.toUri())
        advanceUntilIdle()

        assertThat(deferred.getCompleted()).isEqualTo(BackupCompleted)

        val expectedJson = readFromAssets("backup/backup.txt")
        JSONAssert.assertEquals(
            expectedJson,
            outputFile.readText(),
            JSONCompareMode.STRICT,
        )

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(0)
    }
}
