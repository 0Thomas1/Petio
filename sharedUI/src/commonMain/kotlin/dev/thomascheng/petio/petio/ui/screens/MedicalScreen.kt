package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.computeAnnualVetSpend
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.domain.models.VetVisit
import dev.thomascheng.petio.petio.domain.models.WeightLog
import dev.thomascheng.petio.petio.formatCurrency
import dev.thomascheng.petio.petio.ui.components.MedicationCard
import dev.thomascheng.petio.petio.ui.components.VaccinationCard
import dev.thomascheng.petio.petio.ui.components.VetVisitCard
import dev.thomascheng.petio.petio.ui.components.WeightTrendCanvasChart
import dev.thomascheng.petio.petio.ui.sheets.LogMedicationBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogVaccinationBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogVetVisitBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogWeightBottomSheet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import dev.thomascheng.petio.petio.ui.util.currentInstant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun MedicalScreen(
    activePet: Pet?,
    weightLogs: List<WeightLog> = emptyList(),
    medications: List<Medication> = emptyList(),
    vaccinations: List<Vaccination> = emptyList(),
    vetVisits: List<VetVisit> = emptyList(),
    takenMedicationIds: Set<String> = emptySet(),
    onLogVetVisit: (
        date: String,
        clinic: String,
        doctor: String?,
        type: String,
        diagnosis: String?,
        notes: String?,
        cost: Double?,
        docPath: String?,
        docBytes: ByteArray?,
        linkedVaccines: List<String>
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onPickDocument: ((onPicked: (fileName: String, bytes: ByteArray) -> Unit) -> Unit)? = null,
    onLogVaccination: (
        name: String,
        administeredDate: String,
        nextDueDate: String?,
        clinicName: String?
    ) -> Unit = { _, _, _, _ -> },
    onLogWeight: (weight: Double, notes: String?, date: String) -> Unit = { _, _, _ -> },
    onMedicationToggle: (id: String, taken: Boolean) -> Unit = { _, _ -> },
    onArchiveMedication: (Medication) -> Unit = {},
    onAddMedication: (
        name: String,
        dosage: String,
        frequency: String,
        times: List<String>,
        startDate: String,
        instructions: String?
    ) -> Unit = { _, _, _, _, _, _ -> },
    onShareDocument: (title: String, text: String) -> Unit = { _, _ -> }
) {
    val colors = PetioTheme.colors
    var selectedSection by remember { mutableStateOf("All") }
    val sections = listOf("All", "Vet Visits", "Vaccines", "Medications")

    var showLogVisitSheet by remember { mutableStateOf(false) }
    var showLogWeightSheet by remember { mutableStateOf(false) }
    var showLogVaccinationSheet by remember { mutableStateOf(false) }
    var showAddMedicationSheet by remember { mutableStateOf(false) }
    var viewingDocumentPath by remember { mutableStateOf<String?>(null) }

    val currentYear = remember {
        currentInstant().toLocalDateTime(TimeZone.currentSystemDefault()).year
    }
    val annualSpend = remember(vetVisits, currentYear) {
        computeAnnualVetSpend(vetVisits, currentYear)
    }

    // In-App Document Viewer with Insurance Share Sheet Trigger
    if (viewingDocumentPath != null) {
        val docName = viewingDocumentPath ?: ""
        AlertDialog(
            onDismissRequest = { viewingDocumentPath = null },
            title = {
                Text(
                    text = "📄 Medical Document",
                    style = PetioTheme.typography.title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "File: $docName",
                        style = PetioTheme.typography.caption,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.background)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "📑", fontSize = 42.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Document Cached Locally",
                                style = PetioTheme.typography.headline.copy(fontSize = 13.sp),
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Synced securely to Petio Medical Vault",
                                style = PetioTheme.typography.caption,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val shareText = "Petio Medical Record: ${activePet?.name ?: "Pet"} - $docName"
                        onShareDocument("Medical Document - $docName", shareText)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
                ) {
                    Text("📤 Send to Insurance / Share", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingDocumentPath = null }) {
                    Text("Close", color = colors.textSecondary)
                }
            },
            containerColor = colors.surface
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp)
    ) {
        // 1. Top Segmented Filter Pills
        item {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(sections) { section ->
                    val isSelected = section == selectedSection
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) colors.textPrimary else colors.surface)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                            .clickable { selectedSection = section }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = section,
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) colors.surface else colors.textSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 2. Annual Vet Spend Card (shown in All or Vet Visits)
        if (selectedSection == "All" || selectedSection == "Vet Visits") {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$currentYear Vet Care Spend",
                            style = PetioTheme.typography.caption,
                            color = colors.textSecondary
                        )
                        Text(
                            text = formatCurrency(annualSpend),
                            style = PetioTheme.typography.largeTitle.copy(fontSize = 26.sp),
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { showLogVisitSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
                    ) {
                        Text("➕ Log Visit", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // 3. Weight Chart (shown in All)
        if (selectedSection == "All") {
            item {
                WeightTrendCanvasChart(
                    weightLogs = weightLogs,
                    targetWeight = activePet?.targetWeight,
                    unit = activePet?.weightUnit ?: "kg",
                    onLogWeightClick = { showLogWeightSheet = true }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 4. Vet Visits Section
        if (selectedSection == "All" || selectedSection == "Vet Visits") {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vet Visits & Checkups",
                        style = PetioTheme.typography.headline.copy(fontSize = 17.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${vetVisits.size} recorded",
                        style = PetioTheme.typography.caption,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (vetVisits.isEmpty()) {
                item {
                    EmptyMedicalCard(
                        emoji = "🩺",
                        title = "No Vet Visits Recorded",
                        description = "Tap '+ Log Visit' to keep track of checkups, vaccines, and doctor notes."
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            } else {
                items(vetVisits) { visit ->
                    VetVisitCard(
                        visit = visit,
                        onViewDocument = { path -> viewingDocumentPath = path },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        // 5. Vaccinations Section
        if (selectedSection == "All" || selectedSection == "Vaccines") {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vaccination History",
                        style = PetioTheme.typography.headline.copy(fontSize = 17.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { showLogVaccinationSheet = true },
                        modifier = Modifier.semantics { contentDescription = "Add Vaccination" },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
                    ) {
                        Text("➕ Vaccine", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (vaccinations.isEmpty()) {
                item {
                    EmptyMedicalCard(
                        emoji = "💉",
                        title = "No Vaccines Logged",
                        description = "Track Rabies, DHPP, and Bordetella boosters to stay up to date."
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            } else {
                items(vaccinations) { vac ->
                    VaccinationCard(
                        vaccination = vac,
                        onViewDocument = { viewingDocumentPath = vac.documentPath ?: "vaccine_cert.pdf" }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        // 6. Medications Section
        if (selectedSection == "All" || selectedSection == "Medications") {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Medications & Reminders",
                        style = PetioTheme.typography.headline.copy(fontSize = 17.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { showAddMedicationSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
                    ) {
                        Text("➕ Add", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (medications.isEmpty()) {
                item {
                    EmptyMedicalCard(
                        emoji = "💊",
                        title = "No Active Prescriptions",
                        description = "Add daily or monthly medications with scheduled local reminders."
                    )
                }
            } else {
                items(medications) { med ->
                    MedicationCard(
                        medication = med,
                        isTakenToday = med.id in takenMedicationIds,
                        onTakenToggled = { taken -> onMedicationToggle(med.id, taken) },
                        onArchiveClick = { onArchiveMedication(med) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(36.dp))
        }
    }

    // Modal Sheet for Logging a Vet Visit
    if (showLogVisitSheet) {
        LogVetVisitBottomSheet(
            onDismiss = { showLogVisitSheet = false },
            onPickDocument = onPickDocument,
            onSaveVisit = { date, clinic, doctor, type, diagnosis, notes, cost, docPath, docBytes, linkedVaccines ->
                onLogVetVisit(date, clinic, doctor, type, diagnosis, notes, cost, docPath, docBytes, linkedVaccines)
                showLogVisitSheet = false
            }
        )
    }

    // Modal Sheet for Logging Weight
    if (showLogWeightSheet) {
        LogWeightBottomSheet(
            unit = activePet?.weightUnit ?: "kg",
            onDismiss = { showLogWeightSheet = false },
            onSaveWeight = { weight, notes, date ->
                onLogWeight(weight, notes, date)
            }
        )
    }

    // Modal Sheet for Standalone Vaccination
    if (showLogVaccinationSheet) {
        LogVaccinationBottomSheet(
            onDismiss = { showLogVaccinationSheet = false },
            onSaveVaccination = { name, administeredDate, nextDueDate, clinicName ->
                onLogVaccination(name, administeredDate, nextDueDate, clinicName)
                showLogVaccinationSheet = false
            }
        )
    }

    // Modal Sheet for Adding Medication
    if (showAddMedicationSheet) {
        LogMedicationBottomSheet(
            onDismiss = { showAddMedicationSheet = false },
            onSaveMedication = { name, dosage, frequency, times, startDate, _, instructions ->
                onAddMedication(name, dosage, frequency, times, startDate, instructions)
                showAddMedicationSheet = false
            }
        )
    }
}

@Composable
private fun EmptyMedicalCard(emoji: String, title: String, description: String) {
    val colors = PetioTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = emoji, fontSize = 28.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = PetioTheme.typography.caption,
                color = colors.textSecondary
            )
        }
    }
}
