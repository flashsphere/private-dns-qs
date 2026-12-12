package com.flashsphere.privatednsqs

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.flashsphere.privatednsqs.hilt.ComputeDispatcher
import com.flashsphere.privatednsqs.hilt.IoDispatcher
import com.flashsphere.privatednsqs.repository.AppRepository
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.room.AppDatabase
import com.flashsphere.privatednsqs.util.FileOperations
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.io.File

abstract class BaseTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val mainDispatcherRule = HiltMainDispatcherRule()

    @Inject @ApplicationContext lateinit var context: Context
    @Inject lateinit var appDatabase: AppDatabase
    @Inject lateinit var appRepository: AppRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var json: Json
    @Inject lateinit var fileOperations: FileOperations
    @Inject @IoDispatcher lateinit var ioDispatcher: CoroutineDispatcher
    @Inject @ComputeDispatcher lateinit var computeDispatcher: CoroutineDispatcher

    lateinit var testContext: Context

    lateinit var tempDir: File

    @Before
    fun baseTestSetup() {
        hiltRule.inject()
        testContext = InstrumentationRegistry.getInstrumentation().context
        tempDir = File(context.cacheDir, "temp").apply { mkdirs() }
    }

    @After
    fun baseTestTearDown() {
        appDatabase.close()
        tempDir.deleteRecursively()
    }

    fun copy(src: ByteArray, dest: File) {
        src.inputStream().use { input ->
            dest.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    fun copyFromAssets(assetPath: String, dest: File) {
        val bytes = readFromAssetsAsBytes(assetPath)
        copy(bytes, dest)
    }

    fun readFromAssets(assetPath: String): String {
        return testContext.assets.open(assetPath).bufferedReader().use { it.readText() }
    }

    fun readFromAssetsAsBytes(assetPath: String): ByteArray {
        return testContext.assets.open(assetPath).use { it.readBytes() }
    }
}

fun File.countEntries(
    extension: String? = null,
): Int {
    val ext = extension?.removePrefix(".")
    val entries = if (ext == null) {
        listFiles()
    } else {
        listFiles { file ->
            file.isFile && file.extension.equals(ext, ignoreCase = true)
        }
    }
    return entries?.size ?: 0
}
