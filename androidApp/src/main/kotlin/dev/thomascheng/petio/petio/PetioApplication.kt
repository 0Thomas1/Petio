package dev.thomascheng.petio.petio

import android.app.Application
import dev.thomascheng.petio.petio.data.local.DatabaseDriverFactory
import dev.thomascheng.petio.petio.di.PetioAppContainer
import dev.thomascheng.petio.petio.network.AndroidNetworkMonitor
import dev.thomascheng.petio.petio.notifications.AndroidReminderScheduler

class PetioApplication : Application() {
    val container: PetioAppContainer by lazy {
        val driver = DatabaseDriverFactory(applicationContext).createDriver()
        PetioAppContainer(
            driver = driver,
            networkMonitor = AndroidNetworkMonitor(applicationContext),
            reminderScheduler = AndroidReminderScheduler(applicationContext)
        )
    }
}
