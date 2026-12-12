package com.flashsphere.privatednsqs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isTrue
import coil3.ImageLoader
import com.flashsphere.privatednsqs.hilt.ApplicationModule
import com.flashsphere.privatednsqs.repository.AppRepository
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.room.AppDatabase
import com.flashsphere.privatednsqs.util.FileOperations
import com.flashsphere.privatednsqs.util.ImageOperations
import com.flashsphere.privatednsqs.util.iconsDir
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.io.File

abstract class BaseTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    lateinit var context: Context
    lateinit var testContext: Context
    lateinit var ioDispatcher: CoroutineDispatcher
    lateinit var computeDispatcher: CoroutineDispatcher
    lateinit var appDatabase: AppDatabase
    lateinit var appRepository: AppRepository
    lateinit var imageLoader: ImageLoader
    lateinit var imageOperations: ImageOperations
    lateinit var fileOperations: FileOperations
    lateinit var json: Json
    lateinit var tempDir: File
    lateinit var dataStoreScope: CoroutineScope
    lateinit var dataStore: DataStore<Preferences>
    lateinit var settingsRepository: SettingsRepository

    @Before
    fun baseTestSetup() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        context = instrumentation.targetContext
        testContext = instrumentation.context

        tempDir = File(context.cacheDir, "temp").apply { mkdirs() }
        context.iconsDir.mkdirs()

        json = ApplicationModule.provideJson()

        ioDispatcher = StandardTestDispatcher(mainDispatcherRule.scheduler)
        computeDispatcher = StandardTestDispatcher(mainDispatcherRule.scheduler)

        dataStoreScope = createDataStoreScope(ioDispatcher)
        dataStore = createDataStore(tempDir, dataStoreScope)

        appDatabase = createAppDatabase(context, ioDispatcher)
        appRepository = AppRepository(appDatabase)

        settingsRepository = SettingsRepository(dataStore)

        imageLoader = ApplicationModule.provideImageLoader(context, ioDispatcher)
        imageOperations = ImageOperations(context, imageLoader)
        fileOperations = FileOperations(imageLoader, ioDispatcher)
    }

    @After
    fun baseTestTearDown() {
        runBlocking { dataStoreScope.coroutineContext.job.cancelAndJoin() }
        appDatabase.close()
        context.cacheDir
            .listFiles { file -> file.isFile && file.extension.equals("png", ignoreCase = true) }
            ?.forEach { it.delete() }
        context.iconsDir.deleteRecursively()
        tempDir.deleteRecursively()
    }

    private fun createAppDatabase(context: Context = this.context, dispatcher: CoroutineDispatcher = ioDispatcher): AppDatabase {
        return Room.inMemoryDatabaseBuilder<AppDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(dispatcher)
            .build()
    }

    protected fun createDataStoreScope(dispatcher: CoroutineDispatcher = ioDispatcher): CoroutineScope {
        return CoroutineScope(dispatcher + SupervisorJob())
    }

    protected fun createDataStore(
        directory: File = tempDir,
        coroutineScope: CoroutineScope = dataStoreScope,
        migrations: List<DataMigration<Preferences>> = emptyList(),
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            scope = coroutineScope,
            migrations = migrations,
            produceFile = { File(directory, "test.preferences_pb") }
        )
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

    fun assertBitmap(actual: File, expected: String) {
        val actualBitmap = BitmapFactory.decodeFile(actual.absolutePath)
        assertBitmap(actualBitmap, expected)
    }

    fun assertBitmap(actual: Bitmap, expected: String) {
        val expectedBitmap = testContext.assets.open(expected).use {
            val bitmapOptions = BitmapFactory.Options().apply { inPreferredConfig = actual.config }
            BitmapFactory.decodeStream(it, null, bitmapOptions)
        }

        assertThat(actual.sameAs(expectedBitmap)).isTrue()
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

