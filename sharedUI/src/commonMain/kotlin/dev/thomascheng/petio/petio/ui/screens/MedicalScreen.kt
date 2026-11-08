package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.ui.components.MedicationCard
import dev.thomascheng.petio.petio.ui.components.VaccinationCard
import dev.thomascheng.petio.petio.ui.components.WeightTrendCanvasChart

@Composable
fun MedicalScreen(
    activePet: Pet?,
    weights: List<Double> = listOf(28.5, 29.0, 29.2, 30.1, 29.8),
    medications: List<Medication> = listOf(
        Medication(
            id = "med-1",
            petId = "pet-1",
            name = "Heartgard Plus",
            dosage = "1 chewable",
            frequency = "Monthly",
            reminderTimes = listOf("09:00"),
            startDate = "2026-01-01"
        )
    ),
    vaccinations: List<Vaccination> = listOf(
        Vaccination(
            id = "vac-1",
            petId = "pet-1",
            name = "Rabies (3-yr)",
            administeredDate = "2025-05-10",
            nextDueDate = "2028-05-10"
        ),
        Vaccination(
            id = "vac-2",
            petId = "pet-1",
            name = "DHPP Booster",
            administeredDate = "2026-03-15",
            nextDueDate = "2027-03-15"
        )
    )
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Weight Progression", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                WeightTrendCanvasChart(
                    weights = weights,
                    targetWeight = activePet?.targetWeight ?: 30.0,
                    unit = activePet?.weightUnit ?: "kg"
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Active Medications", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        medications.forEach { med ->
            MedicationCard(medication = med)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Vaccinations & Boosters", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        vaccinations.forEach { vac ->
            VaccinationCard(vaccination = vac)
        }
    }
}
