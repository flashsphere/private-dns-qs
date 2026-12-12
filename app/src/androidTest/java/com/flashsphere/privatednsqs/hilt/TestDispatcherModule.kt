package com.flashsphere.privatednsqs.hilt

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [DispatcherModule::class]
)
object TestDispatcherModule {
    @Provides
    @Singleton
    fun provideTestScheduler(): TestCoroutineScheduler = TestCoroutineScheduler()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(scheduler: TestCoroutineScheduler): CoroutineDispatcher =
        StandardTestDispatcher(scheduler)

    @Provides
    @ComputeDispatcher
    fun provideDefaultDispatcher(scheduler: TestCoroutineScheduler): CoroutineDispatcher =
        StandardTestDispatcher(scheduler)
}
