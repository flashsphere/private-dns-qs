package com.flashsphere.privatednsqs.viewmodel

import assertk.assertThat
import assertk.assertions.exists
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import com.flashsphere.privatednsqs.BaseViewModelTest
import com.flashsphere.privatednsqs.countEntries
import com.flashsphere.privatednsqs.util.iconsDir
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.File
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
class CleanupOrphanImagesTest : BaseViewModelTest() {
    @Test
    fun cleanupOrphanImages() = runTest {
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

        createViewModel()
        advanceUntilIdle()

        assertThat(iconFile).exists()
        assertThat(iconFile1.exists()).isFalse()
        assertThat(iconFile2).exists()
        assertThat(iconFile3).exists()

        assertThat(context.iconsDir.countEntries()).isEqualTo(1)
        assertThat(context.cacheDir.countEntries(".png")).isEqualTo(2)
    }
}
