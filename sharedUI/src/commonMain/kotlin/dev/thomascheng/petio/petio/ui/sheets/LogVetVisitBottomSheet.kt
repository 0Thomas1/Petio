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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.components.PetioDatePickerField
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import dev.thomascheng.petio.petio.ui.util.currentInstant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogVetVisitBottomSheet(
    onDismiss: () -> Unit,
    onPickDocument: ((onPicked: (fileName: String, bytes: ByteArray) -> Unit) -> Unit)? = null,
    onSaveVisit: (
        date: String,
        clinic: String,
        doctor: String?,
        type: String,
        diagnosis: String?,
        notes: String?,
        cost: Double?,
        documentPath: String?,
        documentBytes: ByteArray?,
        linkedVaccines: List<String>
    ) -> Unit
) {
    val colors = PetioTheme.colors

    var visitDate by remember {
        mutableStateOf(currentInstant().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString())
    }
    var clinicName by remember { mutableStateOf("") }
    var veterinarian by remember { mutableStateOf("") }
    var visitType by remember { mutableStateOf("Routine Checkup") }
    var diagnosis by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var attachedDocName by remember { mutableStateOf<String?>(null) }
    var attachedDocBytes by remember { mutableStateOf<ByteArray?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val commonVaccines = listOf("Rabies", "DHPP", "Bordetella", "Lyme", "FVRCP")
    val selectedVaccines = remember { mutableStateListOf<String>() }

    val visitTypes = listOf("Routine Checkup", "Vaccination", "Sick/Urgent", "Dental", "Surgery")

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
                text = "Log Vet Visit & Checkup",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Clinic Name
            OutlinedTextField(
                value = clinicName,
                onValueChange = {
                    clinicName = it
                    errorText = null
                },
                label = { Text("Clinic / Hospital Name *") },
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

            // 2. Doctor Name & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = veterinarian,
                    onValueChange = { veterinarian = it },
                    label = { Text("Doctor (Optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = colors.careBlue,
                        unfocusedBorderColor = colors.cardBorder
                    )
                )

                PetioDatePickerField(
                    selectedDate = visitDate,
                    onDateSelected = { visitDate = it },
                    label = "Date",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Visit Type Selector
            Text("Visit Type", style = PetioTheme.typography.caption, color = colors.textSecondary)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                visitTypes.take(3).forEach { type ->
                    val isSelected = type == visitType
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.careBlue else colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .clickable { visitType = type }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = type,
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Cost Input
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text("Total Cost ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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

            // 5. Diagnosis & Notes
            OutlinedTextField(
                value = diagnosis,
                onValueChange = { diagnosis = it },
                label = { Text("Diagnosis / Assessment (Optional)") },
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

            // 6. Vaccines Administered Auto-Linker
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.background)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "💉 Vaccines Administered During This Visit",
                    style = PetioTheme.typography.headline.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Automatically creates linked vaccination records.",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    commonVaccines.forEach { vaccine ->
                        val isChecked = selectedVaccines.contains(vaccine)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isChecked) colors.careBlue else colors.surface)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (isChecked) selectedVaccines.remove(vaccine) else selectedVaccines.add(vaccine)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isChecked) "✓ $vaccine" else vaccine,
                                style = PetioTheme.typography.caption.copy(fontSize = 11.sp),
                                color = if (isChecked) Color.White else colors.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7. Document Attachment Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.background)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        if (onPickDocument != null) {
                            onPickDocument { fileName, bytes ->
                                attachedDocName = fileName
                                attachedDocBytes = bytes
                            }
                        } else {
                            attachedDocName = "invoice_${visitDate}.pdf"
                            attachedDocBytes = null
                        }
                    }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "📎", fontSize = 16.sp)
                    Text(
                        text = attachedDocName ?: "Attach Invoice or Lab Report",
                        style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = if (attachedDocName != null) colors.careBlue else colors.textSecondary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    text = if (attachedDocName != null) "✓ Attached" else "Choose File",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.careBlue
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText ?: "",
                    color = colors.alertRed,
                    style = PetioTheme.typography.caption,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (clinicName.isBlank()) {
                        errorText = "Please enter a clinic name."
                        return@Button
                    }
                    val cost = costText.toDoubleOrNull()
                    onSaveVisit(
                        visitDate,
                        clinicName.trim(),
                        veterinarian.trim().ifEmpty { null },
                        visitType,
                        diagnosis.trim().ifEmpty { null },
                        notes.trim().ifEmpty { null },
                        cost,
                        attachedDocName,
                        attachedDocBytes,
                        selectedVaccines.toList()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.careBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Save Vet Visit",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
