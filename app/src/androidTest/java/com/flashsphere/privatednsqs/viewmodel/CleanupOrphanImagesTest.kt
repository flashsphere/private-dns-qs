package com.flashsphere.privatednsqs.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.exists
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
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
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class CleanupOrphanImagesTest : BaseViewModelTest() {
    @Test
    fun cleanupOrphanImages() = runTest(timeout = 10.seconds) {
        val cutoff = System.currentTimeMillis() - 7.days.inWholeMilliseconds

        val assetIconFile = readFromAssetsAsBytes("icons/icon.png")
        val iconFile = File(context.iconsDir, "test-icon.png").apply {
            copy(assetIconFile, this)
            this.setLastModified(cutoff - 1.hours.inWholeMilliseconds)
        }
        val iconFile1 = File(context.cacheDir, "test-icon1.png").apply {
            copy(assetIconFile, this)
            this.setLastModified(cutoff - 1.hours.inWholeMilliseconds)
        }
        val iconFile2 = File(context.cacheDir, "test-icon2.png").apply {
            copy(assetIconFile, this)
            this.setLastModified(cutoff + 1.hours.inWholeMilliseconds)
        }
        val iconFile3 = File(context.cacheDir, "test-icon3.png").apply {
            copy(assetIconFile, this)
            this.setLastModified(cutoff + 1.hours.inWholeMilliseconds)
        }

        createViewModel(createSettingsRepository(backgroundScope))
        advanceUntilIdle()

        assertThat(iconFile).exists()
        assertThat(iconFile1.exists()).isFalse()
        assertThat(iconFile2).exists()
        assertThat(iconFile3).exists()

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(2)
    }
}
