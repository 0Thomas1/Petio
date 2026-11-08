package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.domain.models.WeightLog
import dev.thomascheng.petio.petio.export.VetSummaryFormatter

@Composable
fun VetSummaryScreen(
    pet: Pet,
    weights: List<WeightLog> = emptyList(),
    vaccinations: List<Vaccination> = emptyList(),
    medications: List<Medication> = emptyList(),
    onShareClicked: (String) -> Unit = {}
) {
    val summaryText = remember(pet, weights, vaccinations, medications) {
        VetSummaryFormatter.format(pet, weights, vaccinations, medications)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Vet Health Summary", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Share this summary directly with your veterinary clinic or print it out.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = summaryText,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { onShareClicked(summaryText) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("📤 Share with Vet")
        }
    }
}
