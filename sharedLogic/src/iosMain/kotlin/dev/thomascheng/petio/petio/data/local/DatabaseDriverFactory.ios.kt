package dev.thomascheng.petio.petio.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        return NativeSqliteDriver(PetioDatabase.Schema, "petio.db")
    }
}
