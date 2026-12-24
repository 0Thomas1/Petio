package dev.thomascheng.petio.petio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import dev.thomascheng.petio.petio.data.local.DatabaseDriverFactory
import dev.thomascheng.petio.petio.di.PetioAppContainer
import dev.thomascheng.petio.petio.network.AndroidNetworkMonitor
import dev.thomascheng.petio.petio.notifications.AndroidReminderScheduler
import dev.thomascheng.petio.petio.platform.ShareSheet

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val container = remember {
                val driver = DatabaseDriverFactory(applicationContext).createDriver()
                PetioAppContainer(
                    driver = driver,
                    networkMonitor = AndroidNetworkMonitor(applicationContext),
                    reminderScheduler = AndroidReminderScheduler(applicationContext)
                )
            }
            App(
                container = container,
                onShareText = { summaryText -> ShareSheet(this).shareText("Vet Health Summary", summaryText) }
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
