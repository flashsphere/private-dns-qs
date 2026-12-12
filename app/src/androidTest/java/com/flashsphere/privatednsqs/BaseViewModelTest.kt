package com.flashsphere.privatednsqs

import android.graphics.Bitmap
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.SavedStateHandle
import com.flashsphere.privatednsqs.repository.SettingsRepository
import com.flashsphere.privatednsqs.shortcut.ShortcutManager
import com.flashsphere.privatednsqs.util.ImageOperations
import com.flashsphere.privatednsqs.util.PrivateDns
import com.flashsphere.privatednsqs.util.iconsDir
import com.flashsphere.privatednsqs.viewmodel.MainViewModel
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import org.junit.After
import org.junit.Before
import java.io.File
import java.io.OutputStream

abstract class BaseViewModelTest : BaseTest() {
    lateinit var privateDns: PrivateDns
    lateinit var imageOperations: ImageOperations
    lateinit var shortcutManager: ShortcutManager

    @Before
    fun baseVmTestSetup() {
        imageOperations = mockk<ImageOperations>().also {
            coEvery { it.processIcon(any()) } answers {
                val src = arg<File>(0)
                val bitmap = mockk<Bitmap>().also { bitmap ->
                    every { bitmap.compress(any(), any(), any()) } answers {
                        val outputStream = arg<OutputStream>(2)
                        src.inputStream().use { input ->
                            outputStream.use { output ->
                                input.copyTo(output)
                            }
                        }
                        true
                    }
                }
                Result.success(bitmap)
            }
        }

        privateDns = mockk<PrivateDns>().also {
            every { it.hasPermission() } returns false
        }

        shortcutManager = mockk<ShortcutManager>().also {
            coEvery { it.updateShortcuts() } just Runs
            coEvery { it.updateShortcut(any()) } just Runs
            every { it.disableShortcut(any()) } just Runs
            every { it.disableShortcuts(any()) } just Runs
        }

        context.iconsDir.mkdirs()
    }

    @After
    fun baseVmTestTearDown() {
        context.cacheDir
            .listFiles { file -> file.isFile && file.extension.equals("png", ignoreCase = true) }
            ?.forEach { it.delete() }
        context.iconsDir.deleteRecursively()
    }

    fun createDataStore(scope: CoroutineScope): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(context.filesDir, "settings.preferences_pb") }
        )
    }

    fun createSettingsRepository(scope: CoroutineScope): SettingsRepository {
        return SettingsRepository(
            dataStore = createDataStore(scope),
            json = json,
            computeDispatcher = computeDispatcher,
            appDatabase = appDatabase,
        )
    }

    fun createViewModel(settingsRepository: SettingsRepository): MainViewModel {
        return MainViewModel(
            context = context,
            json = json,
            privateDns = privateDns,
            ioDispatcher = ioDispatcher,
            fileOperations = fileOperations,
            imageOperations = imageOperations,
            appRepository = appRepository,
            settingsRepository = settingsRepository,
            shortcutManager = shortcutManager,
            savedStateHandle = SavedStateHandle(),
        )
    }
}
