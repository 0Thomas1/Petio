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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.thomascheng.petio.petio.data.auth.AuthRepository
import dev.thomascheng.petio.petio.data.auth.AuthState
import dev.thomascheng.petio.petio.di.PetioAppContainer
import dev.thomascheng.petio.petio.domain.models.ActivityLog
import dev.thomascheng.petio.petio.domain.models.BathroomLog
import dev.thomascheng.petio.petio.domain.models.MealLog
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.MoodLog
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
import dev.thomascheng.petio.petio.ui.screens.SplashScreen
import dev.thomascheng.petio.petio.ui.screens.VetSummaryScreen
import dev.thomascheng.petio.petio.ui.sheets.PetSwitcherBottomSheet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import dev.thomascheng.petio.petio.ui.util.currentInstant
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToLong

@Composable
fun App(
    container: PetioAppContainer? = null,
    onShareText: (String) -> Unit = {},
    onPickDocument: ((onPicked: (fileName: String, bytes: ByteArray) -> Unit) -> Unit)? = null
) {
    PetioTheme {
        val scope = rememberCoroutineScope()
        val authRepo = container?.authRepository ?: remember { AuthRepository.create() }
        val authState by authRepo.authState.collectAsState()
        val isOnline by (container?.networkMonitor?.isOnline?.collectAsState() ?: remember { mutableStateOf(true) })

        var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
        var showPetSwitcher by remember { mutableStateOf(false) }
        var isRefreshingHome by remember { mutableStateOf(false) }

        // Current Owner ID (Guest Mode vs Authenticated User)
        val authenticatedUserId = (authState as? AuthState.Authenticated)?.userId
        val lastActiveOwnerId by (container?.activePetManager?.lastActiveOwnerIdFlow?.collectAsState()
            ?: remember { mutableStateOf("guest_owner") })
        LaunchedEffect(authenticatedUserId) {
            if (authenticatedUserId != null && container != null) {
                container.activePetManager.updateActiveOwnerId(authenticatedUserId)
            }
        }
        val currentOwnerId = authenticatedUserId ?: lastActiveOwnerId

        // Automatically route on auth transitions & trigger cloud pull / guest migration
        LaunchedEffect(authState) {
            when (val state = authState) {
                is AuthState.Authenticated -> {
                    if (currentScreen is Screen.Auth) {
                        currentScreen = Screen.Home
                    }
                    if (container != null) {
                        container.petRepository.migrateGuestPets(state.userId)
                        container.syncEngine.flushPendingSync()
                        container.petRepository.pullPetsFromCloud(state.userId)
                    }
                }
                is AuthState.Deactivated -> {
                    currentScreen = Screen.Auth
                }
                else -> Unit
            }
        }

        LaunchedEffect(isOnline) {
            if (isOnline && container != null) {
                if (authState is AuthState.Error) {
                    authRepo.refreshAccountStatus()
                }
                if (authRepo.authState.value is AuthState.Authenticated) {
                    container.syncEngine.flushPendingSync()
                }
            }
        }

        // Real SQLite Pets vs In-Memory Fallback
        val observedPets: List<Pet>? = if (container != null) {
            val dbPets by container.petRepository.observePets(currentOwnerId).collectAsState(initial = null)
            dbPets
        } else {
            remember {
                listOf(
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
        }

        if (authState is AuthState.Loading || observedPets == null) {
            SplashScreen()
            return@PetioTheme
        }

        var selectedPetId by remember {
            mutableStateOf<String?>(container?.activePetManager?.lastActivePetId)
        }
        val activePet = observedPets.find { it.id == selectedPetId } ?: observedPets.firstOrNull()

        LaunchedEffect(activePet?.id) {
            if (activePet != null && container != null) {
                container.activePetManager.setActivePetId(activePet.id)
                container.activePetManager.setActivePet(activePet)
            }
        }

        // Real Logs vs Fallback Logs
        val activePetId = activePet?.id ?: "none"

        val dbMeals: List<MealLog> = if (container != null && activePet != null) {
            val list by container.mealRepository.observeMealLogs(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbActivities: List<ActivityLog> = if (container != null && activePet != null) {
            val list by container.activityRepository.observeActivityLogs(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbBathroom: List<BathroomLog> = if (container != null && activePet != null) {
            val list by container.bathroomRepository.observeBathroomLogs(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbMood: List<MoodLog> = if (container != null && activePet != null) {
            val list by container.moodRepository.observeMoodLogs(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbWeights: List<WeightLog> = if (container != null && activePet != null) {
            val list by container.weightRepository.observeWeightLogs(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbVaccinations: List<Vaccination> = if (container != null && activePet != null) {
            val list by container.vaccinationRepository.observeVaccinations(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbVetVisits: List<VetVisit> = if (container != null && activePet != null) {
            val list by container.vetVisitRepository.observeVetVisits(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val dbMedications: List<Medication> = if (container != null && activePet != null) {
            val list by container.medicationRepository.observeActiveMedications(activePetId).collectAsState(initial = emptyList())
            list
        } else emptyList()

        val todayLocalDate = currentInstant().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        var takenMedicationIds by remember(activePetId, todayLocalDate, dbMedications) {
            mutableStateOf(
                dbMedications
                    .filter { container?.activePetManager?.isMedicationTaken(it.id, todayLocalDate) == true }
                    .map { it.id }
                    .toSet()
            )
        }

        // Combine into live daily timeline
        val timelineEvents = remember(dbMeals, dbActivities, dbBathroom, dbMood) {
            val items = mutableListOf<TimelineEventItem>()
            dbMeals.forEach { m ->
                items.add(
                    TimelineEventItem(
                        id = m.id,
                        icon = "🍲",
                        title = "Meal • ${m.portionValue.toInt()}${m.portionUnit} ${m.foodType.replaceFirstChar { it.uppercase() }}",
                        time = formatLogTimeTo24Hr(m.loggedAt),
                        date = extractLogLocalDate(m.loggedAt),
                        loggedAt = m.loggedAt,
                        notes = m.notes ?: "Appetite: ${m.appetite}",
                        tags = listOf(m.foodType.replaceFirstChar { it.uppercase() }, m.appetite),
                        category = "meal"
                    )
                )
            }
            dbActivities.forEach { a ->
                items.add(
                    TimelineEventItem(
                        id = a.id,
                        icon = if (a.activityType == "run") "🏃" else "🦮",
                        title = "${a.activityType.replaceFirstChar { it.uppercase() }} • ${a.durationMinutes}m",
                        time = formatLogTimeTo24Hr(a.loggedAt),
                        date = extractLogLocalDate(a.loggedAt),
                        loggedAt = a.loggedAt,
                        notes = a.notes,
                        tags = listOf(a.activityType.replaceFirstChar { it.uppercase() }, "${a.durationMinutes}m"),
                        category = "activity"
                    )
                )
            }
            dbBathroom.forEach { b ->
                items.add(
                    TimelineEventItem(
                        id = b.id,
                        icon = "💧",
                        title = "${b.eliminationType.replaceFirstChar { it.uppercase() }} Elimination",
                        time = formatLogTimeTo24Hr(b.loggedAt),
                        date = extractLogLocalDate(b.loggedAt),
                        loggedAt = b.loggedAt,
                        notes = b.notes ?: if (b.hasAbnormality) "⚠️ Abnormality flagged" else null,
                        tags = listOfNotNull(b.eliminationType, b.stoolScore, if (b.hasAbnormality) "Abnormal" else null),
                        category = "bathroom"
                    )
                )
            }
            dbMood.forEach { mood ->
                items.add(
                    TimelineEventItem(
                        id = mood.id,
                        icon = "✨",
                        title = "Mood: ${mood.mood.replaceFirstChar { it.uppercase() }}",
                        time = formatLogTimeTo24Hr(mood.loggedAt),
                        date = extractLogLocalDate(mood.loggedAt),
                        loggedAt = mood.loggedAt,
                        notes = mood.notes ?: "Energy: ${mood.energyLevel}",
                        tags = listOf(mood.mood, mood.energyLevel),
                        category = "mood"
                    )
                )
            }
            items.sortedByDescending { it.loggedAt }
        }

        val totalActivityMins = dbActivities.sumOf { it.durationMinutes }
        val totalMealsCount = dbMeals.size
        val petGoalMins = (activePet?.activityGoalMins ?: 45).toFloat()
        val petGoalMeals = (activePet?.dailyMeals ?: 2).toFloat()

        // Live calculation of progress rings
        val activityProgress = if (petGoalMins > 0) {
            (totalActivityMins.toFloat() / petGoalMins).coerceIn(0f, 1f)
        } else 0f

        val nutritionProgress = if (petGoalMeals > 0) {
            (totalMealsCount.toFloat() / petGoalMeals).coerceIn(0f, 1f)
        } else 0f

        val activeTodayMedications = remember(dbMedications, todayLocalDate) {
            activeMedicationsForDate(dbMedications, todayLocalDate)
        }
        val urgentMedicationAlert = remember(activeTodayMedications, takenMedicationIds) {
            computeUrgentMedicationAlert(activeTodayMedications, takenMedicationIds)
        }
        val careProgress = if (activeTodayMedications.isEmpty()) {
            1.0f
        } else {
            val takenCount = activeTodayMedications.count { it.id in takenMedicationIds }
            (takenCount.toFloat() / activeTodayMedications.size.toFloat()).coerceIn(0f, 1f)
        }
        val careStatusLabel = when {
            urgentMedicationAlert == null -> "All Completed"
            else -> "${urgentMedicationAlert.remainingDueCount} Due"
        }

        // Show Onboarding if 0 pets exist
        if (observedPets.isEmpty() && currentScreen !is Screen.AddPet && currentScreen !is Screen.EditPet && currentScreen !is Screen.Auth) {
            OnboardingScreen(
                onAddFirstPet = { currentScreen = Screen.AddPet },
                onSignIn = { currentScreen = Screen.Auth }
            )
            return@PetioTheme
        }

        Scaffold(
            topBar = {
                if (currentScreen !is Screen.AddPet && currentScreen !is Screen.EditPet && currentScreen !is Screen.Auth) {
                    PetioTopBar(
                        activePet = activePet,
                        isOffline = !isOnline,
                        onSwitchPetClicked = { showPetSwitcher = true }
                    )
                }
            },
            bottomBar = {
                if (currentScreen !is Screen.AddPet && currentScreen !is Screen.EditPet && currentScreen !is Screen.Auth) {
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
                        timelineEvents = timelineEvents,
                        totalActivityMins = totalActivityMins,
                        totalMealsLogged = totalMealsCount,
                        activityProgress = activityProgress,
                        nutritionProgress = nutritionProgress,
                        careProgress = careProgress,
                        careStatusLabel = careStatusLabel,
                        urgentAlertTitle = urgentMedicationAlert?.title,
                        urgentAlertSubtitle = urgentMedicationAlert?.subtitle,
                        isRefreshing = isRefreshingHome,
                        onUrgentAction = {
                            val medId = urgentMedicationAlert?.medicationId ?: return@HomeScreen
                            container?.activePetManager?.setMedicationTaken(medId, todayLocalDate, true)
                            takenMedicationIds = takenMedicationIds + medId
                        },
                        onRefresh = {
                            activePet?.let { pet ->
                                scope.launch {
                                    isRefreshingHome = true
                                    container?.refreshPetData(pet.id)
                                    isRefreshingHome = false
                                }
                            }
                        },
                        onDeleteTimelineEvent = { eventId ->
                            val target = timelineEvents.find { it.id == eventId }
                            if (target != null && container != null) {
                                scope.launch {
                                    when (target.category) {
                                        "meal" -> container.mealRepository.deleteMeal(eventId)
                                        "activity" -> container.activityRepository.deleteActivity(eventId)
                                        "bathroom" -> container.bathroomRepository.deleteBathroom(eventId)
                                        "mood" -> container.moodRepository.deleteMood(eventId)
                                    }
                                }
                            }
                        },
                        onLogMeal = { food, portion, unit, appetite, date ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val loggedAt = buildLoggedAtForSelectedDate(date)
                                    container?.mealRepository?.logMeal(
                                        petId = pet.id,
                                        foodType = food,
                                        portionValue = portion,
                                        portionUnit = unit,
                                        appetite = appetite,
                                        loggedAt = loggedAt
                                    )
                                }
                            }
                        },
                        onLogActivity = { type, mins, notes, date ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val loggedAt = buildLoggedAtForSelectedDate(date)
                                    container?.activityRepository?.logActivity(
                                        petId = pet.id,
                                        activityType = type,
                                        durationMinutes = mins,
                                        notes = notes,
                                        loggedAt = loggedAt
                                    )
                                }
                            }
                        },
                        onLogBathroom = { type, stool, abnormal, date ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val loggedAt = buildLoggedAtForSelectedDate(date)
                                    container?.bathroomRepository?.logBathroom(
                                        petId = pet.id,
                                        eliminationType = type,
                                        stoolScore = stool,
                                        hasAbnormality = abnormal,
                                        loggedAt = loggedAt
                                    )
                                }
                            }
                        },
                        onLogMood = { energy, mood, date ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val loggedAt = buildLoggedAtForSelectedDate(date)
                                    container?.moodRepository?.logMood(
                                        petId = pet.id,
                                        energyLevel = energy,
                                        mood = mood,
                                        loggedAt = loggedAt
                                    )
                                }
                            }
                        }
                    )
                    is Screen.Medical -> MedicalScreen(
                        activePet = activePet,
                        weightLogs = dbWeights,
                        medications = dbMedications,
                        vaccinations = dbVaccinations,
                        vetVisits = dbVetVisits,
                        takenMedicationIds = takenMedicationIds,
                        onPickDocument = onPickDocument,
                        onLogVetVisit = { date, clinic, doctor, type, diagnosis, notes, cost, docPath, docBytes, linkedVaccines ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val resolvedDocPath = if (docPath != null && docBytes != null && container != null) {
                                        container.storageRepository
                                            .uploadMedicalDocument(
                                                ownerId = currentOwnerId,
                                                petId = pet.id,
                                                fileName = docPath,
                                                bytes = docBytes
                                            )
                                            .getOrElse { docPath }
                                    } else {
                                        docPath
                                    }
                                    container?.vetVisitRepository?.recordVetVisit(
                                        petId = pet.id,
                                        visitDate = date,
                                        clinicName = clinic,
                                        veterinarian = doctor,
                                        visitType = type,
                                        diagnosis = diagnosis,
                                        notes = notes,
                                        cost = cost,
                                        invoicePath = resolvedDocPath,
                                        documentPath = resolvedDocPath
                                    )
                                    val nextDue = addOneYearToIsoDate(date)
                                    linkedVaccines.forEach { vacName ->
                                        container?.vaccinationRepository?.recordVaccination(
                                            petId = pet.id,
                                            name = vacName,
                                            administeredDate = date,
                                            nextDueDate = nextDue,
                                            clinicName = clinic,
                                            documentPath = resolvedDocPath
                                        )
                                    }
                                }
                            }
                        },
                        onLogVaccination = { name, administeredDate, nextDueDate, clinicName ->
                            activePet?.let { pet ->
                                scope.launch {
                                    container?.vaccinationRepository?.recordVaccination(
                                        petId = pet.id,
                                        name = name,
                                        administeredDate = administeredDate,
                                        nextDueDate = nextDueDate,
                                        clinicName = clinicName
                                    )
                                }
                            }
                        },
                        onLogWeight = { weight, notes, date ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val loggedAt = buildLoggedAtForSelectedDate(date)
                                    container?.weightRepository?.logWeight(
                                        petId = pet.id,
                                        weight = weight,
                                        notes = notes,
                                        loggedAt = loggedAt
                                    )
                                }
                            }
                        },
                        onAddMedication = { name, dosage, freq, times, startDate, instructions ->
                            activePet?.let { pet ->
                                scope.launch {
                                    val saved = container?.medicationRepository?.addMedication(
                                        petId = pet.id,
                                        name = name,
                                        dosage = dosage,
                                        frequency = freq,
                                        reminderTimes = times,
                                        startDate = startDate,
                                        endDate = null,
                                        instructions = instructions
                                    )
                                    if (saved != null) {
                                        container.reminderScheduler?.scheduleMedicationAlarms(pet.name, saved)
                                    }
                                }
                            }
                        },
                        onMedicationToggle = { id, taken ->
                            container?.activePetManager?.setMedicationTaken(id, todayLocalDate, taken)
                            takenMedicationIds = if (taken) {
                                takenMedicationIds + id
                            } else {
                                takenMedicationIds - id
                            }
                        },
                        onArchiveMedication = { med ->
                            scope.launch {
                                container?.medicationRepository?.setMedicationActive(med.id, false)
                                container?.reminderScheduler?.cancelMedicationAlarms(med)
                            }
                        },
                        onShareDocument = { _, shareText ->
                            onShareText(shareText)
                        }
                    )
                    is Screen.Profile -> ProfileScreen(
                        activePet = activePet,
                        isGuest = authState !is AuthState.Authenticated,
                        userEmail = (authState as? AuthState.Authenticated)?.email,
                        onViewVetSummary = { currentScreen = Screen.VetSummary },
                        onSignInOrCreateAccount = { currentScreen = Screen.Auth },
                        onDeactivateAccount = {
                            scope.launch { authRepo.deactivateAccount() }
                        },
                        onSignOut = {
                            scope.launch {
                                val res = authRepo.signOut()
                                if (res.isSuccess) {
                                    container?.activePetManager?.resetActiveOwner()
                                    container?.activePetManager?.setActivePet(null)
                                    container?.activePetManager?.setActivePetId(null)
                                    selectedPetId = null
                                    currentScreen = Screen.Auth
                                }
                            }
                        }
                    )
                    is Screen.AddPet -> AddPetScreen(
                        onPetSaved = { name, species, breed, targetWeight, weightUnit, activityGoalMins, mealsPerDay, avatarEmoji ->
                            scope.launch {
                                if (container != null) {
                                    val created = container.petRepository.createPet(
                                        ownerId = currentOwnerId,
                                        name = name,
                                        species = species,
                                        breed = breed,
                                        targetWeight = targetWeight,
                                        weightUnit = weightUnit,
                                        activityGoalMins = activityGoalMins,
                                        dailyMeals = mealsPerDay,
                                        avatarUrl = avatarEmoji
                                    )
                                    selectedPetId = created.id
                                }
                                currentScreen = Screen.Home
                            }
                        },
                        onCancel = {
                            currentScreen = Screen.Home
                        }
                    )
                    is Screen.EditPet -> {
                        val targetPet = observedPets.find { it.id == (currentScreen as Screen.EditPet).petId }
                        if (targetPet == null) {
                            currentScreen = Screen.Home
                        } else {
                            AddPetScreen(
                                initialPet = targetPet,
                                onPetSaved = { name, species, breed, targetWeight, weightUnit, activityGoalMins, mealsPerDay, avatarEmoji ->
                                    scope.launch {
                                        if (container != null) {
                                            val updated = targetPet.copy(
                                                name = name,
                                                species = species,
                                                breed = breed,
                                                targetWeight = targetWeight,
                                                weightUnit = weightUnit,
                                                activityGoalMins = activityGoalMins,
                                                dailyMeals = mealsPerDay,
                                                avatarUrl = avatarEmoji
                                            )
                                            container.petRepository.updatePet(updated)
                                            selectedPetId = updated.id
                                        }
                                        currentScreen = Screen.Home
                                    }
                                },
                                onDeletePet = {
                                    scope.launch {
                                        if (container != null) {
                                            container.petRepository.deletePet(targetPet.id)
                                            if (selectedPetId == targetPet.id) {
                                                selectedPetId = null
                                            }
                                        }
                                        currentScreen = Screen.Home
                                    }
                                },
                                onCancel = {
                                    currentScreen = Screen.Home
                                }
                            )
                        }
                    }
                    is Screen.VetSummary -> activePet?.let {
                        VetSummaryScreen(
                            pet = it,
                            weights = dbWeights,
                            vaccinations = dbVaccinations,
                            medications = dbMedications,
                            onShareClicked = { summaryText -> onShareText(summaryText) }
                        )
                    } ?: Text("No pet selected")
                    is Screen.Auth -> AuthScreen(
                        authState = authState,
                        onSignIn = { email, pass ->
                            scope.launch { authRepo.signIn(email, pass) }
                        },
                        onSignUp = { email, pass ->
                            scope.launch { authRepo.signUp(email, pass) }
                        },
                        onResetPassword = { email ->
                            scope.launch { authRepo.resetPasswordForEmail(email) }
                        },
                        onReactivateAccount = {
                            scope.launch { authRepo.reactivateAccount() }
                        },
                        onResendConfirmationEmail = { email, pass ->
                            scope.launch { authRepo.resendConfirmationEmail(email, pass) }
                        },
                        onCancelConfirmation = {
                            authRepo.cancelVerificationPolling()
                        },
                        onContinueAsGuest = {
                            if (authState is AuthState.Deactivated || authState is AuthState.Error) {
                                scope.launch {
                                    authRepo.signOut()
                                    if (currentOwnerId != "guest_owner") {
                                        container?.activePetManager?.resetActiveOwner()
                                        container?.activePetManager?.setActivePet(null)
                                        container?.activePetManager?.setActivePetId(null)
                                        selectedPetId = null
                                    }
                                    currentScreen = Screen.Home
                                }
                            } else {
                                currentScreen = Screen.Home
                            }
                        }
                    )
                }
            }
        }

        // Pet Switcher Bottom Sheet
        if (showPetSwitcher) {
            PetSwitcherBottomSheet(
                pets = observedPets,
                activePetId = activePet?.id,
                onSelectPet = { selected ->
                    selectedPetId = selected.id
                    container?.activePetManager?.setActivePetId(selected.id)
                    container?.activePetManager?.setActivePet(selected)
                    showPetSwitcher = false
                },
                onEditPet = { pet ->
                    showPetSwitcher = false
                    currentScreen = Screen.EditPet(pet.id)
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

private fun formatLogTimeTo24Hr(isoString: String): String {
    return runCatching {
        val instant = Instant.parse(isoString)
        val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        val h = local.hour.toString().padStart(2, '0')
        val m = local.minute.toString().padStart(2, '0')
        "$h:$m"
    }.getOrElse {
        if (isoString.contains("T")) {
            isoString.substringAfter("T").take(5)
        } else {
            isoString.take(5)
        }
    }
}

internal fun buildLoggedAtForSelectedDate(
    date: String,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    now: Instant = currentInstant()
): String {
    val todayStr = now.toLocalDateTime(timeZone).date.toString()
    if (date == todayStr) {
        return now.toString()
    }
    return runCatching {
        LocalDate.parse(date).atTime(12, 0).toInstant(timeZone).toString()
    }.getOrElse {
        "${date}T12:00:00Z"
    }
}

internal fun extractLogLocalDate(isoString: String): String {
    return runCatching {
        val instant = Instant.parse(isoString)
        val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        local.date.toString()
    }.getOrElse {
        isoString.take(10)
    }
}

internal data class UrgentMedicationAlert(
    val medicationId: String,
    val title: String,
    val subtitle: String,
    val remainingDueCount: Int
)

internal fun activeMedicationsForDate(
    medications: List<Medication>,
    date: String
): List<Medication> {
    return medications.filter { med ->
        val endDate = med.endDate
        med.isActive &&
            med.startDate <= date &&
            (endDate == null || endDate >= date)
    }
}

internal fun computeUrgentMedicationAlert(
    activeMedications: List<Medication>,
    takenMedicationIds: Set<String>
): UrgentMedicationAlert? {
    val untaken = activeMedications.filter { it.id !in takenMedicationIds }
    if (untaken.isEmpty()) return null

    fun earliestMinutes(med: Medication): Int {
        return med.reminderTimes.mapNotNull { time ->
            val parts = time.split(":")
            if (parts.size != 2) return@mapNotNull null
            val h = parts[0].toIntOrNull() ?: return@mapNotNull null
            val m = parts[1].toIntOrNull() ?: return@mapNotNull null
            if (h in 0..23 && m in 0..59) h * 60 + m else null
        }.minOrNull() ?: Int.MAX_VALUE
    }

    val nextMed = untaken.minWith(compareBy<Medication> { earliestMinutes(it) }.thenBy { it.name })
    val earliestTime = nextMed.reminderTimes.minByOrNull { time ->
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 99
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 99
        h * 60 + m
    }
    val subtitle = if (earliestTime != null) {
        "${nextMed.dosage} • Scheduled at $earliestTime"
    } else {
        "${nextMed.dosage} • ${nextMed.frequency}"
    }
    return UrgentMedicationAlert(
        medicationId = nextMed.id,
        title = "${nextMed.name} Due",
        subtitle = subtitle,
        remainingDueCount = untaken.size
    )
}

internal fun filterWeightLogsByTimeframe(
    logs: List<WeightLog>,
    timeframe: String,
    now: Instant = currentInstant(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): List<WeightLog> {
    val sorted = logs.sortedBy { it.loggedAt }
    if (timeframe == "All") return sorted

    val today = now.toLocalDateTime(timeZone).date
    val cutoff = when (timeframe) {
        "1M" -> today.minus(DatePeriod(months = 1))
        "6M" -> today.minus(DatePeriod(months = 6))
        "1Y" -> today.minus(DatePeriod(years = 1))
        else -> return sorted
    }.toString()

    return sorted.filter { extractLogLocalDate(it.loggedAt) >= cutoff }
}

internal fun computeAnnualVetSpend(vetVisits: List<VetVisit>, year: Int): Double {
    val yearPrefix = "$year-"
    return vetVisits
        .filter { it.visitDate.startsWith(yearPrefix) }
        .mapNotNull { it.cost }
        .sum()
}

internal fun formatCurrency(amount: Double): String {
    val totalCents = (amount * 100.0).roundToLong()
    val sign = if (totalCents < 0) "-" else ""
    val absCents = if (totalCents < 0) -totalCents else totalCents
    val dollars = absCents / 100
    val cents = (absCents % 100).toString().padStart(2, '0')
    return "$sign$$dollars.$cents"
}

internal fun addOneYearToIsoDate(isoDate: String): String {
    return runCatching {
        LocalDate.parse(isoDate).plus(DatePeriod(years = 1)).toString()
    }.getOrElse { isoDate }
}
