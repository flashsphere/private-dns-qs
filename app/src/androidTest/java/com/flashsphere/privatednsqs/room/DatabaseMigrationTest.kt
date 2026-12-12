package com.flashsphere.privatednsqs.room

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isTrue
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val testDbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        databaseClass = AppDatabase::class,
        driver = BundledSQLiteDriver(),
        file = instrumentation.targetContext.getDatabasePath(testDbName),
    )
    
    @Test
    fun migrate() = runTest {
        helper.createDatabase(1).use { conn ->
            conn.execSQL("INSERT INTO dns_providers (id, hostname, position) VALUES " +
                    "(1, 'one.one.one.one', 1)")
        }

        val hasData = helper.runMigrationsAndValidate(2).use { conn ->
            conn.prepare("SELECT COUNT(*) FROM dns_providers").use { stmt ->
                stmt.step()
                stmt.getLong(0) > 0
            }
        }

        assertThat(hasData).isTrue()
    }
}
