package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun MedicationCard(
    medication: Medication,
    isTakenToday: Boolean = false,
    onTakenToggled: (Boolean) -> Unit = {},
    onArchiveClick: (() -> Unit)? = null
) {
    var takenToday by remember(medication.id, isTakenToday) { mutableStateOf(isTakenToday) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    if (showArchiveConfirm && onArchiveClick != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text("Archive ${medication.name}?") },
            text = { Text("This stops scheduled reminders and hides the prescription from active medications.") },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirm = false
                        onArchiveClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PetioTheme.colors.alertRed)
                ) {
                    Text("Archive", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medication.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${medication.dosage} • ${medication.frequency}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    medication.reminderTimes.forEach { time ->
                        SuggestionChip(
                            onClick = {},
                            label = { Text(time) }
                        )
                    }
                }
                if (onArchiveClick != null) {
                    TextButton(
                        onClick = { showArchiveConfirm = true },
                        modifier = Modifier.semantics { contentDescription = "Archive ${medication.name}" }
                    ) {
                        Text(
                            text = "Archive",
                            style = MaterialTheme.typography.labelSmall,
                            color = PetioTheme.colors.alertRed
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Checkbox(
                    checked = takenToday,
                    onCheckedChange = {
                        takenToday = it
                        onTakenToggled(it)
                    }
                )
                Text("Taken", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
