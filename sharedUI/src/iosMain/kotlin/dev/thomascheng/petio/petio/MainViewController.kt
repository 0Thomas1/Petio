package dev.thomascheng.petio.petio

import androidx.compose.ui.window.ComposeUIViewController
import dev.thomascheng.petio.petio.data.local.DatabaseDriverFactory
import dev.thomascheng.petio.petio.di.PetioAppContainer
import dev.thomascheng.petio.petio.network.IosNetworkMonitor
import dev.thomascheng.petio.petio.notifications.IosReminderScheduler
import platform.UIKit.UIViewController

private val iosContainer: PetioAppContainer by lazy {
    PetioAppContainer(
        driver = DatabaseDriverFactory().createDriver(),
        networkMonitor = IosNetworkMonitor(),
        reminderScheduler = IosReminderScheduler()
    )
}

fun MainViewController(
    onShareText: (String) -> Unit
): UIViewController = ComposeUIViewController {
    App(
        container = iosContainer,
        onShareText = onShareText
    )
}
