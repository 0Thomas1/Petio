package dev.thomascheng.petio.petio

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.thomascheng.petio.petio.platform.ShareSheet

class MainActivity : ComponentActivity() {
    private var pendingDocumentCallback: ((String, ByteArray) -> Unit)? = null

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val callback = pendingDocumentCallback
        pendingDocumentCallback = null
        if (uri == null || callback == null) return@registerForActivityResult
        val fileName = resolveDisplayName(uri) ?: "medical_document.pdf"
        val bytes = readBoundedBytes(uri, maxBytes = 10 * 1024 * 1024) ?: return@registerForActivityResult
        callback(fileName, bytes)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as PetioApplication).container
        setContent {
            App(
                container = container,
                onShareText = { summaryText -> ShareSheet(this).shareText("Vet Health Summary", summaryText) },
                onPickDocument = { onPicked ->
                    pendingDocumentCallback = onPicked
                    openDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
                }
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun readBoundedBytes(uri: Uri, maxBytes: Int): ByteArray? {
        return runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(maxBytes + 1)
                var total = 0
                while (total < buffer.size) {
                    val read = input.read(buffer, total, buffer.size - total)
                    if (read <= 0) break
                    total += read
                }
                if (total in 1..maxBytes) buffer.copyOf(total) else null
            }
        }.getOrNull()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
