package dev.thomascheng.petio.petio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.thomascheng.petio.petio.platform.ShareSheet

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as PetioApplication).container
        setContent {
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
