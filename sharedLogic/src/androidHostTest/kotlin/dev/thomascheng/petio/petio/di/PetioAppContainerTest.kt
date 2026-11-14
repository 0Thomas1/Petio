package dev.thomascheng.petio.petio.di

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull

class PetioAppContainerTest {

    @Test
    fun testRefreshPetDataExecutesSuccessfully() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        val container = PetioAppContainer(driver = driver, client = null, networkMonitor = null)

        container.refreshPetData("pet-1")
        assertNotNull(container)
    }
}
