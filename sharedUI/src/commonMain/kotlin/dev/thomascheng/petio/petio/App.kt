package dev.thomascheng.petio.petio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.navigation.Screen
import dev.thomascheng.petio.petio.ui.components.PetioBottomBar
import dev.thomascheng.petio.petio.ui.components.PetioTopBar
import dev.thomascheng.petio.petio.ui.screens.HomeScreen
import dev.thomascheng.petio.petio.ui.screens.MedicalScreen
import dev.thomascheng.petio.petio.ui.screens.ProfileScreen
import dev.thomascheng.petio.petio.ui.screens.VetSummaryScreen

@Composable
fun App() {
    MaterialTheme {
        var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
        var activePet by remember {
            mutableStateOf<Pet?>(
                Pet(
                    id = "demo-1",
                    ownerId = "owner-1",
                    name = "Max",
                    species = "dog",
                    breed = "Golden Retriever",
                    targetWeight = 30.0
                )
            )
        }

        Scaffold(
            topBar = {
                PetioTopBar(
                    activePet = activePet,
                    onSwitchPetClicked = { /* Switch active pet */ },
                    onAddPetClicked = { currentScreen = Screen.AddPet }
                )
            },
            bottomBar = {
                PetioBottomBar(
                    currentScreen = currentScreen,
                    onNavigate = { screen -> currentScreen = screen }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                when (currentScreen) {
                    is Screen.Home -> HomeScreen(
                        activePet = activePet,
                        onLogMeal = { food, portion, unit, appetite -> },
                        onLogActivity = { type, mins, notes -> },
                        onLogBathroom = { type, stool, abnormal -> },
                        onLogMood = { energy, mood -> }
                    )
                    is Screen.Medical -> MedicalScreen(activePet = activePet)
                    is Screen.Profile -> ProfileScreen(
                        activePet = activePet,
                        onViewVetSummary = { currentScreen = Screen.VetSummary },
                        onDeactivateAccount = { /* Deactivate */ },
                        onSignOut = { currentScreen = Screen.Auth }
                    )
                    is Screen.AddPet -> Text("➕ Add New Pet")
                    is Screen.VetSummary -> activePet?.let {
                        VetSummaryScreen(
                            pet = it,
                            onShareClicked = { /* Native share bridge */ }
                        )
                    } ?: Text("No pet selected")
                    is Screen.Auth -> Text("🔐 Authentication")
                }
            }
        }
    }
}
