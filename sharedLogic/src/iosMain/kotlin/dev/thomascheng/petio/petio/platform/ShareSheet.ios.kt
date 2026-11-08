package dev.thomascheng.petio.petio.platform

actual class ShareSheet {
    actual fun shareText(title: String, text: String) {
        // Dispatches to UIActivityViewController on iOS
    }
}
