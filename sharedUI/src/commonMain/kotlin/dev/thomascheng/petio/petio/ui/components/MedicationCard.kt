package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun MedicationCard(
    medication: Medication,
    isTakenToday: Boolean = false,
    onTakenToggled: (Boolean) -> Unit = {},
    onArchiveClick: (() -> Unit)? = null
) {
    val colors = PetioTheme.colors
    var takenToday by remember(medication.id, isTakenToday) { mutableStateOf(isTakenToday) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    if (showArchiveConfirm && onArchiveClick != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            containerColor = colors.surface,
            title = { Text("Archive ${medication.name}?", color = colors.textPrimary) },
            text = {
                Text(
                    "This stops scheduled reminders and hides the prescription from active medications.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirm = false
                        onArchiveClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.alertRed)
                ) {
                    Text("Archive", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = medication.name,
                style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${medication.dosage} · ${medication.frequency}",
                style = PetioTheme.typography.caption.copy(fontSize = 13.sp),
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                medication.reminderTimes.forEach { time ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = time,
                            style = PetioTheme.typography.caption.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textPrimary
                        )
                    }
                }
            }
            if (onArchiveClick != null) {
                TextButton(
                    onClick = { showArchiveConfirm = true },
                    modifier = Modifier.semantics { contentDescription = "Archive ${medication.name}" }
                ) {
                    Text(
                        text = "Archive",
                        style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.alertRed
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
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.activityGreen,
                    uncheckedColor = colors.textSecondary,
                    checkmarkColor = colors.surface
                )
            )
            Text(
                text = "Taken",
                style = PetioTheme.typography.caption.copy(fontSize = 11.sp),
                color = colors.textSecondary
            )
        }
    }
}
