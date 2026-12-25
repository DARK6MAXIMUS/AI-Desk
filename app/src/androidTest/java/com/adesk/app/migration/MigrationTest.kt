package com.adesk.app.migration

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adesk.app.shared.data.local.AiDeskDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AiDeskDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate5To6AddsSortOrderToPrompts() {
        helper.createDatabase(TEST_DB, 5).close()
        helper.runMigrationsAndValidate(TEST_DB, 6, true, AiDeskDatabase.MIGRATION_5_6).close()
    }

    @Test
    fun migrate6To7AddsTokenLimitToChats() {
        helper.createDatabase(TEST_DB, 6).close()
        helper.runMigrationsAndValidate(TEST_DB, 7, true, AiDeskDatabase.MIGRATION_6_7).close()
    }

    @Test
    fun migrate7To8AddsNoteFlagToChats() {
        helper.createDatabase(TEST_DB, 7).close()
        helper.runMigrationsAndValidate(TEST_DB, 8, true, AiDeskDatabase.MIGRATION_7_8).close()
    }

    companion object {
        private const val TEST_DB = "migration-test"
    }
}
