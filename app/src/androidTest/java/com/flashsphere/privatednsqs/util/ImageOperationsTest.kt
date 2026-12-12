package com.flashsphere.privatednsqs.util

import assertk.assertThat
import assertk.assertions.isSuccess
import com.flashsphere.privatednsqs.BaseTest
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.File

class ImageOperationsTest : BaseTest() {
    @Test
    fun process_icon_from_svg() = runTest {
        val inputIconFile = File(tempDir, "icon.svg").apply {
            copyFromAssets("icons/icon.svg", this)
        }

        val result = imageOperations.processIcon(inputIconFile)

        assertThat(result).isSuccess()
        assertBitmap(result.getOrThrow(), "icons/icon.png")
    }

    @Test
    fun process_icon_from_png() = runTest {
        val inputIconFile = File(tempDir, "icon.png").apply {
            copyFromAssets("icons/icon.png", this)
        }

        val result = imageOperations.processIcon(inputIconFile)

        assertThat(result).isSuccess()
        assertBitmap(result.getOrThrow(), "icons/icon.png")
    }
}
