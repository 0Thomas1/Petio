package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.sheets.LogActivityBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogBathroomBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogMealBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogMoodBottomSheet

@Composable
fun HomeScreen(
    activePet: Pet?,
    onLogMeal: (foodType: String, portion: Double, unit: String, appetite: String) -> Unit = { _, _, _, _ -> },
    onLogActivity: (type: String, minutes: Int, notes: String?) -> Unit = { _, _, _ -> },
    onLogBathroom: (type: String, stoolScore: String?, hasAbnormality: Boolean) -> Unit = { _, _, _ -> },
    onLogMood: (energy: String, mood: String) -> Unit = { _, _ -> }
) {
    var showMealSheet by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var showBathroomSheet by remember { mutableStateOf(false) }
    var showMoodSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Today's Wellness Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Today's Wellness — ${activePet?.name ?: "Pet"}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("🍲 Feeding: Logged")
                    Text("🦮 Walk: 30 min")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("💩 Stool: Normal")
                    Text("⚡ Energy: Normal")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "Quick Actions", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))

        // Quick Action Buttons Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showMealSheet = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("🍲 Meal")
            }
            Button(
                onClick = { showActivitySheet = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("🦮 Walk")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showBathroomSheet = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("💩 Bathroom")
            }
            Button(
                onClick = { showMoodSheet = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("😊 Mood")
            }
        }
    }

    if (showMealSheet) {
        LogMealBottomSheet(
            onDismiss = { showMealSheet = false },
            onSaveMeal = onLogMeal
        )
    }

    if (showActivitySheet) {
        LogActivityBottomSheet(
            onDismiss = { showActivitySheet = false },
            onSaveActivity = onLogActivity
        )
    }

    if (showBathroomSheet) {
        LogBathroomBottomSheet(
            onDismiss = { showBathroomSheet = false },
            onSaveBathroom = onLogBathroom
        )
    }

    if (showMoodSheet) {
        LogMoodBottomSheet(
            onDismiss = { showMoodSheet = false },
            onSaveMood = onLogMood
        )
    }
}
