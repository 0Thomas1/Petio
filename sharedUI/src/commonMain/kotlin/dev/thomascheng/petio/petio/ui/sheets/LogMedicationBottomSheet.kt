package dev.thomascheng.petio.petio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.components.PetioDatePickerField
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import dev.thomascheng.petio.petio.ui.util.currentInstant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMedicationBottomSheet(
    onDismiss: () -> Unit,
    onSaveMedication: (
        name: String,
        dosage: String,
        frequency: String,
        reminderTimes: List<String>,
        startDate: String,
        endDate: String?,
        instructions: String?
    ) -> Unit
) {
    val colors = PetioTheme.colors
    val todayDate = remember {
        currentInstant().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
    }

    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("Once daily") }
    val reminderTimes = remember { mutableStateListOf("09:00") }
    var startDate by remember { mutableStateOf(todayDate) }
    var endDate by remember { mutableStateOf<String?>(null) }
    var instructions by remember { mutableStateOf("") }
    var customTimeInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val frequencyOptions = listOf(
        "Once daily",
        "Twice daily",
        "Every other day",
        "Monthly",
        "As needed"
    )

    val presetTimes = listOf("08:00", "09:00", "12:00", "18:00", "20:00", "21:00")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Add Medication & Reminder",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Medication Name
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Medication Name *") },
                placeholder = { Text("e.g. Heartgard Plus, Amoxicillin") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.careBlue,
                    unfocusedBorderColor = colors.cardBorder
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Dosage
            OutlinedTextField(
                value = dosage,
                onValueChange = {
                    dosage = it
                    errorText = null
                },
                label = { Text("Dosage *") },
                placeholder = { Text("e.g. 1 chewable, 250mg, 2 drops") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.careBlue,
                    unfocusedBorderColor = colors.cardBorder
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Frequency
            Text(
                text = "Frequency",
                style = PetioTheme.typography.caption,
                color = colors.textSecondary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                items(frequencyOptions) { opt ->
                    val isSelected = opt == frequency
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.careBlue else colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                frequency = opt
                                if (opt == "Twice daily" && reminderTimes.size < 2) {
                                    if (!reminderTimes.contains("09:00")) reminderTimes.add("09:00")
                                    if (!reminderTimes.contains("21:00")) reminderTimes.add("21:00")
                                } else if (opt == "As needed") {
                                    reminderTimes.clear()
                                } else if (reminderTimes.isEmpty()) {
                                    reminderTimes.add("09:00")
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = opt,
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Reminder Time Pills
            Text(
                text = "Reminder Times",
                style = PetioTheme.typography.caption,
                color = colors.textSecondary
            )
            if (reminderTimes.isEmpty()) {
                Text(
                    text = "No scheduled alarms set",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    items(reminderTimes) { time ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.careBlue, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "⏰ $time",
                                style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                color = colors.careBlue
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✕",
                                style = PetioTheme.typography.caption.copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                                modifier = Modifier.clickable { reminderTimes.remove(time) }
                            )
                        }
                    }
                }
            }

            // Quick add time pills
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(presetTimes.filter { !reminderTimes.contains(it) }) { preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
                            .clickable {
                                reminderTimes.add(preset)
                                reminderTimes.sort()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+ $preset",
                            style = PetioTheme.typography.caption.copy(fontSize = 11.sp),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Custom Time Input
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                OutlinedTextField(
                    value = customTimeInput,
                    onValueChange = { customTimeInput = it },
                    placeholder = { Text("Add time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = colors.careBlue,
                        unfocusedBorderColor = colors.cardBorder
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val trimmed = customTimeInput.trim()
                        if (trimmed.matches(Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$"))) {
                            val formatted = if (trimmed.length == 4) "0$trimmed" else trimmed
                            if (!reminderTimes.contains(formatted)) {
                                reminderTimes.add(formatted)
                                reminderTimes.sort()
                            }
                            customTimeInput = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
                ) {
                    Text("+ Time", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Start Date
            PetioDatePickerField(
                selectedDate = startDate,
                onDateSelected = { startDate = it },
                label = "Start Date",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Instructions (Optional)
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Instructions / Notes (Optional)") },
                placeholder = { Text("e.g. Give with food, finish entire course") },
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.careBlue,
                    unfocusedBorderColor = colors.cardBorder
                )
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText ?: "",
                    color = Color(0xFFEF4444),
                    style = PetioTheme.typography.caption
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 7. Save Prescription Button
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorText = "Please enter medication name"
                        return@Button
                    }
                    if (dosage.isBlank()) {
                        errorText = "Please enter dosage"
                        return@Button
                    }
                    val times = if (frequency != "As needed" && reminderTimes.isEmpty()) {
                        listOf("09:00")
                    } else {
                        reminderTimes.toList()
                    }
                    onSaveMedication(
                        name.trim(),
                        dosage.trim(),
                        frequency,
                        times,
                        startDate,
                        endDate,
                        instructions.trim().ifBlank { null }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
            ) {
                Text(
                    text = "Save Prescription",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
