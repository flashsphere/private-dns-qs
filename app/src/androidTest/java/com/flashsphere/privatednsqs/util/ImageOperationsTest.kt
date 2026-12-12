package com.flashsphere.privatednsqs.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isSuccess
import assertk.assertions.isTrue
import com.flashsphere.privatednsqs.BaseTest
import dagger.hilt.android.testing.HiltAndroidTest
import jakarta.inject.Inject
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Duration.Companion.seconds

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ImageOperationsTest : BaseTest() {
    @Inject lateinit var imageOperations: ImageOperations

    @Test
    fun process_icon_from_svg() = runTest(timeout = 15.seconds) {
        val inputIconFile = File(tempDir, "icon.svg").apply {
            copyFromAssets("icons/icon.svg", this)
        }

        val result = imageOperations.processIcon(inputIconFile)

        assertThat(result).isSuccess()
        assertBitmap(result.getOrThrow(), "icons/icon.png")
    }

    @Test
    fun process_icon_from_png() = runTest(timeout = 15.seconds) {
        val inputIconFile = File(tempDir, "icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }

        val result = imageOperations.processIcon(inputIconFile)

        assertThat(result).isSuccess()
        assertBitmap(result.getOrThrow(), "icons/icon.png")
    }

    private fun assertBitmap(actual: Bitmap, expected: String) {
        val expectedBitmap = testContext.assets.open(expected).use {
            val bitmapOptions = BitmapFactory.Options().apply { inPreferredConfig = actual.config }
            BitmapFactory.decodeStream(it, null, bitmapOptions)
        }

        assertThat(actual.sameAs(expectedBitmap)).isTrue()
    }
}
