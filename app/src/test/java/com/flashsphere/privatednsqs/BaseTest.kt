package com.flashsphere.privatednsqs

import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.io.File
import kotlin.io.path.createTempDirectory

abstract class BaseTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    lateinit var tempDir: File

    @Before
    fun baseTestSetup() {
        tempDir = createTempDirectory().toFile()
    }

    @After
    fun baseTestTearDown() {
        tempDir.deleteRecursively()
    }
}