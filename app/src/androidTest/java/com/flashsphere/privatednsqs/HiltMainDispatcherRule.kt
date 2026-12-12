package com.flashsphere.privatednsqs

import androidx.test.core.app.ApplicationProvider
import com.flashsphere.privatednsqs.hilt.TestSchedulerEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class HiltMainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) {
        val scheduler = EntryPointAccessors.fromApplication(
            context = ApplicationProvider.getApplicationContext(),
            entryPoint = TestSchedulerEntryPoint::class.java
        ).scheduler()

        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
