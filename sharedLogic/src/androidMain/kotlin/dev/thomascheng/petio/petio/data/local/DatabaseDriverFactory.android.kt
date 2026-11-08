package dev.thomascheng.petio.petio.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(PetioDatabase.Schema, context, "petio.db")
    }
}
