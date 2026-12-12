package com.flashsphere.privatednsqs.hilt

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.test.TestCoroutineScheduler

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TestSchedulerEntryPoint {
    fun scheduler(): TestCoroutineScheduler
}
