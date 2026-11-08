package dev.thomascheng.petio.petio.ui.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.thomascheng.petio.petio.navigation.Screen

@Composable
fun PetioBottomBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentScreen is Screen.Home,
            onClick = { onNavigate(Screen.Home) },
            icon = { Text(text = "🐾") },
            label = { Text("Wellness") }
        )
        NavigationBarItem(
            selected = currentScreen is Screen.Medical,
            onClick = { onNavigate(Screen.Medical) },
            icon = { Text(text = "🩺") },
            label = { Text("Medical") }
        )
        NavigationBarItem(
            selected = currentScreen is Screen.Profile,
            onClick = { onNavigate(Screen.Profile) },
            icon = { Text(text = "👤") },
            label = { Text("Profile") }
        )
    }
}
