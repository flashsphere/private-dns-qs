package com.flashsphere.privatednsqs

import androidx.lifecycle.SavedStateHandle
import com.flashsphere.privatednsqs.shortcut.ShortcutManager
import com.flashsphere.privatednsqs.util.PrivateDns
import com.flashsphere.privatednsqs.viewmodel.MainViewModel
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import org.junit.After
import org.junit.Before

abstract class BaseViewModelTest : BaseTest() {
    lateinit var privateDns: PrivateDns
    lateinit var shortcutManager: ShortcutManager

    @Before
    fun baseVmTestSetup() {
        privateDns = mockk<PrivateDns>().also {
            every { it.hasPermission() } returns false
        }

        shortcutManager = mockk<ShortcutManager>().also {
            coEvery { it.updateShortcuts() } just Runs
            coEvery { it.updateShortcut(any()) } just Runs
            every { it.disableShortcut(any()) } just Runs
            every { it.disableShortcuts(any()) } just Runs
        }
    }

    @After
    fun baseVmTestTearDown() {
    }

    fun createViewModel(): MainViewModel {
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
