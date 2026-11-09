package dev.thomascheng.petio.petio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.thomascheng.petio.petio.data.auth.AuthRepository
import dev.thomascheng.petio.petio.data.auth.AuthState
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.domain.models.VetVisit
import dev.thomascheng.petio.petio.domain.models.WeightLog
import dev.thomascheng.petio.petio.navigation.Screen
import dev.thomascheng.petio.petio.ui.components.PetioBottomBar
import dev.thomascheng.petio.petio.ui.components.PetioTopBar
import dev.thomascheng.petio.petio.ui.components.TimelineEventItem
import dev.thomascheng.petio.petio.ui.screens.AddPetScreen
import dev.thomascheng.petio.petio.ui.screens.AuthScreen
import dev.thomascheng.petio.petio.ui.screens.HomeScreen
import dev.thomascheng.petio.petio.ui.screens.MedicalScreen
import dev.thomascheng.petio.petio.ui.screens.OnboardingScreen
import dev.thomascheng.petio.petio.ui.screens.ProfileScreen
import dev.thomascheng.petio.petio.ui.screens.VetSummaryScreen
import dev.thomascheng.petio.petio.ui.sheets.PetSwitcherBottomSheet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import kotlinx.coroutines.launch

@Composable
fun App() {
    PetioTheme {
        val scope = rememberCoroutineScope()
        val authRepository = remember { AuthRepository.create() }
        val authState by authRepository.authState.collectAsState()

        var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
        var showPetSwitcher by remember { mutableStateOf(false) }

        // Automatically navigate to Home on successful authentication
        LaunchedEffect(authState) {
            if (authState is AuthState.Authenticated && currentScreen is Screen.Auth) {
                currentScreen = Screen.Home
            }
        }

        // Pets State
        val petsList = remember {
            mutableStateListOf(
                Pet(
                    id = "demo-1",
                    ownerId = "owner-1",
                    name = "Max",
                    species = "dog",
                    breed = "Golden Retriever",
                    targetWeight = 30.0,
                    weightUnit = "kg"
                ),
                Pet(
                    id = "demo-2",
                    ownerId = "owner-1",
                    name = "Luna",
                    species = "cat",
                    breed = "Siamese",
                    targetWeight = 4.2,
                    weightUnit = "kg"
                )
            )
        }

        var activePet by remember { mutableStateOf<Pet?>(petsList.firstOrNull()) }

        // Wellness Timeline & Rings State
        val timelineEvents = remember {
            mutableStateListOf(
                TimelineEventItem(
                    id = "event-1",
                    icon = "🍲",
                    title = "Breakfast • 200g Kibble",
                    time = "08:15 AM",
                    notes = "Ate enthusiastically, bowl licked clean.",
                    tags = listOf("Dry Kibble", "Ate all"),
                    category = "meal"
                ),
                TimelineEventItem(
                    id = "event-2",
                    icon = "🦮",
                    title = "Morning Walk • 30 mins",
                    time = "09:30 AM",
                    notes = "Park loop, met friendly lab.",
                    tags = listOf("Walk", "30m"),
                    category = "activity"
                ),
                TimelineEventItem(
                    id = "event-3",
                    icon = "💩",
                    title = "Potty Break • Normal Stool",
                    time = "10:15 AM",
                    notes = null,
                    tags = listOf("Stool", "Normal"),
                    category = "bathroom"
                )
            )
        }

        var activityProgress by remember { mutableStateOf(0.67f) }
        var nutritionProgress by remember { mutableStateOf(0.50f) }
        var careProgress by remember { mutableStateOf(1.0f) }

        // Medical & Vet Records State
        val weights = remember { mutableStateListOf(28.5, 29.0, 29.2, 30.1, 29.8) }
        val medications = remember {
            mutableStateListOf(
                Medication(
                    id = "med-1",
                    petId = "demo-1",
                    name = "Heartgard Plus",
                    dosage = "1 chewable",
                    frequency = "Monthly",
                    reminderTimes = listOf("09:00"),
                    startDate = "2026-01-01"
                )
            )
        }
        val vaccinations = remember {
            mutableStateListOf(
                Vaccination(
                    id = "vac-1",
                    petId = "demo-1",
                    name = "Rabies (3-yr)",
                    administeredDate = "2025-05-10",
                    nextDueDate = "2028-05-10"
                ),
                Vaccination(
                    id = "vac-2",
                    petId = "demo-1",
                    name = "DHPP Booster",
                    administeredDate = "2026-03-15",
                    nextDueDate = "2027-03-15"
                )
            )
        }
        val vetVisits = remember {
            mutableStateListOf(
                VetVisit(
                    id = "visit-1",
                    petId = "demo-1",
                    visitDate = "2026-10-14",
                    clinicName = "Downtown Animal Hospital",
                    veterinarian = "Dr. Sarah Jenkins",
                    visitType = "Routine Checkup",
                    diagnosis = "Healthy, dental clean recommended",
                    notes = "Weight stable, coat clean, all vitals normal.",
                    cost = 145.0,
                    invoicePath = "invoices/visit_20261014.pdf",
                    documentPath = "reports/lab_20261014.pdf"
                )
            )
        }

        // Show Onboarding if 0 pets exist
        if (petsList.isEmpty() && currentScreen !is Screen.AddPet && currentScreen !is Screen.Auth) {
            OnboardingScreen(onAddFirstPet = { currentScreen = Screen.AddPet })
            return@PetioTheme
        }

        Scaffold(
            topBar = {
                if (currentScreen !is Screen.AddPet && currentScreen !is Screen.Auth) {
                    PetioTopBar(
                        activePet = activePet,
                        onSwitchPetClicked = { showPetSwitcher = true }
                    )
                }
            },
            bottomBar = {
                if (currentScreen !is Screen.AddPet && currentScreen !is Screen.Auth) {
                    PetioBottomBar(
                        currentScreen = currentScreen,
                        onNavigate = { screen -> currentScreen = screen }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PetioTheme.colors.background)
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                when (currentScreen) {
                    is Screen.Home -> HomeScreen(
                        activePet = activePet,
                        timelineEvents = timelineEvents.toList(),
                        activityProgress = activityProgress,
                        nutritionProgress = nutritionProgress,
                        careProgress = careProgress,
                        onDeleteTimelineEvent = { eventId ->
                            timelineEvents.removeAll { it.id == eventId }
                        },
                        onLogMeal = { food, portion, unit, appetite ->
                            timelineEvents.add(
                                0,
                                TimelineEventItem(
                                    id = "meal-${timelineEvents.size + 1}",
                                    icon = "🍲",
                                    title = "Meal • ${portion.toInt()}$unit ${food.replaceFirstChar { it.uppercase() }}",
                                    time = "Just now",
                                    notes = "Appetite: $appetite",
                                    tags = listOf(food.replaceFirstChar { it.uppercase() }, appetite),
                                    category = "meal"
                                )
                            )
                            nutritionProgress = (nutritionProgress + 0.5f).coerceAtMost(1.0f)
                        },
                        onLogActivity = { type, mins, notes ->
                            timelineEvents.add(
                                0,
                                TimelineEventItem(
                                    id = "act-${timelineEvents.size + 1}",
                                    icon = if (type == "run") "🏃" else "🦮",
                                    title = "${type.replaceFirstChar { it.uppercase() }} • ${mins}m",
                                    time = "Just now",
                                    notes = notes,
                                    tags = listOf(type.replaceFirstChar { it.uppercase() }, "${mins}m"),
                                    category = "activity"
                                )
                            )
                            activityProgress = (activityProgress + (mins / 45f)).coerceAtMost(1.0f)
                        },
                        onLogBathroom = { type, stool, abnormal ->
                            timelineEvents.add(
                                0,
                                TimelineEventItem(
                                    id = "potty-${timelineEvents.size + 1}",
                                    icon = "💩",
                                    title = "${type.replaceFirstChar { it.uppercase() }} Elimination",
                                    time = "Just now",
                                    notes = if (abnormal) "⚠️ Flagged abnormality observed" else null,
                                    tags = listOfNotNull(type, stool, if (abnormal) "Abnormal" else null),
                                    category = "bathroom"
                                )
                            )
                        },
                        onLogMood = { energy, mood ->
                            timelineEvents.add(
                                0,
                                TimelineEventItem(
                                    id = "mood-${timelineEvents.size + 1}",
                                    icon = "😊",
                                    title = "Mood: ${mood.replaceFirstChar { it.uppercase() }}",
                                    time = "Just now",
                                    notes = "Energy level: $energy",
                                    tags = listOf(mood, energy),
                                    category = "mood"
                                )
                            )
                        }
                    )
                    is Screen.Medical -> MedicalScreen(
                        activePet = activePet,
                        weights = weights.toList(),
                        medications = medications.toList(),
                        vaccinations = vaccinations.toList(),
                        vetVisits = vetVisits.toList(),
                        onLogVetVisit = { date, clinic, doctor, type, diagnosis, notes, cost, docPath, linkedVaccines ->
                            vetVisits.add(
                                0,
                                VetVisit(
                                    id = "visit-${vetVisits.size + 1}",
                                    petId = activePet?.id ?: "demo-1",
                                    visitDate = date,
                                    clinicName = clinic,
                                    veterinarian = doctor,
                                    visitType = type,
                                    diagnosis = diagnosis,
                                    notes = notes,
                                    cost = cost,
                                    invoicePath = docPath,
                                    documentPath = docPath
                                )
                            )
                            // Auto-link vaccinations if selected
                            linkedVaccines.forEach { vacName ->
                                vaccinations.add(
                                    0,
                                    Vaccination(
                                        id = "vac-${vaccinations.size + 1}",
                                        petId = activePet?.id ?: "demo-1",
                                        name = vacName,
                                        administeredDate = date,
                                        nextDueDate = "2027-11-08",
                                        clinicName = clinic,
                                        documentPath = docPath
                                    )
                                )
                            }
                        },
                        onMedicationToggle = { medId, taken ->
                            careProgress = if (taken) 1.0f else 0.5f
                        }
                    )
                    is Screen.Profile -> ProfileScreen(
                        activePet = activePet,
                        onViewVetSummary = { currentScreen = Screen.VetSummary },
                        onDeactivateAccount = {
                            scope.launch { authRepository.deactivateAccount() }
                        },
                        onSignOut = {
                            scope.launch { authRepository.signOut() }
                            currentScreen = Screen.Auth
                        }
                    )
                    is Screen.AddPet -> AddPetScreen(
                        onPetSaved = { name, species, breed, targetWeight, weightUnit, activityGoalMins, mealsPerDay, avatarEmoji ->
                            val newPet = Pet(
                                id = "pet-${petsList.size + 1}",
                                ownerId = "owner-1",
                                name = name,
                                species = species,
                                breed = breed,
                                targetWeight = targetWeight,
                                weightUnit = weightUnit
                            )
                            petsList.add(newPet)
                            activePet = newPet
                            currentScreen = Screen.Home
                        },
                        onCancel = {
                            currentScreen = Screen.Home
                        }
                    )
                    is Screen.VetSummary -> activePet?.let {
                        VetSummaryScreen(
                            pet = it,
                            weights = weights.map { w ->
                                WeightLog(
                                    id = "wl",
                                    petId = it.id,
                                    weight = w,
                                    loggedAt = "2026-11-08"
                                )
                            },
                            vaccinations = vaccinations.toList(),
                            medications = medications.toList(),
                            onShareClicked = { /* Native share bridge */ }
                        )
                    } ?: Text("No pet selected")
                    is Screen.Auth -> AuthScreen(
                        authState = authState,
                        onSignIn = { email, pass ->
                            scope.launch { authRepository.signIn(email, pass) }
                        },
                        onSignUp = { email, pass ->
                            scope.launch { authRepository.signUp(email, pass) }
                        },
                        onResetPassword = { email ->
                            scope.launch { authRepository.resetPasswordForEmail(email) }
                        },
                        onReactivateAccount = {
                            scope.launch { authRepository.reactivateAccount() }
                        },
                        onResendConfirmationEmail = { email, pass ->
                            scope.launch { authRepository.resendConfirmationEmail(email, pass) }
                        },
                        onCancelConfirmation = {
                            authRepository.cancelVerificationPolling()
                        },
                        onContinueAsGuest = {
                            currentScreen = Screen.Home
                        }
                    )
                }
            }
        }

        // Pet Switcher Bottom Sheet
        if (showPetSwitcher) {
            PetSwitcherBottomSheet(
                pets = petsList.toList(),
                activePetId = activePet?.id,
                onSelectPet = { selected ->
                    activePet = selected
                    showPetSwitcher = false
                },
                onEditPet = {
                    showPetSwitcher = false
                    currentScreen = Screen.AddPet
                },
                onAddNewPet = {
                    showPetSwitcher = false
                    currentScreen = Screen.AddPet
                },
                onDismiss = { showPetSwitcher = false }
            )
        }
    }
}
