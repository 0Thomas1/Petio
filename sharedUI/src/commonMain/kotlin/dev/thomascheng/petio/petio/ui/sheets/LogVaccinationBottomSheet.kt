package dev.thomascheng.petio.petio.ui.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.thomascheng.petio.petio.addOneYearToIsoDate
import dev.thomascheng.petio.petio.ui.components.PetioDatePickerField
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import dev.thomascheng.petio.petio.ui.util.currentInstant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogVaccinationBottomSheet(
    onDismiss: () -> Unit,
    onSaveVaccination: (
        name: String,
        administeredDate: String,
        nextDueDate: String?,
        clinicName: String?
    ) -> Unit
) {
    val colors = PetioTheme.colors
    val today = remember {
        currentInstant().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
    }

    var vaccineName by remember { mutableStateOf("") }
    var administeredDate by remember { mutableStateOf(today) }
    var nextDueDate by remember { mutableStateOf(addOneYearToIsoDate(today)) }
    var clinicName by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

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
                text = "Log Vaccination",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = vaccineName,
                onValueChange = {
                    vaccineName = it
                    errorText = null
                },
                label = { Text("Vaccine Name *") },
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

            PetioDatePickerField(
                selectedDate = administeredDate,
                onDateSelected = {
                    administeredDate = it
                    nextDueDate = addOneYearToIsoDate(it)
                },
                label = "Administered Date",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            PetioDatePickerField(
                selectedDate = nextDueDate,
                onDateSelected = { nextDueDate = it },
                label = "Next Due Date",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = clinicName,
                onValueChange = { clinicName = it },
                label = { Text("Clinic (Optional)") },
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

            if (errorText != null) {
                Text(
                    text = errorText ?: "",
                    color = colors.alertRed,
                    style = PetioTheme.typography.caption,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (vaccineName.isBlank()) {
                        errorText = "Please enter a vaccine name."
                        return@Button
                    }
                    onSaveVaccination(
                        vaccineName.trim(),
                        administeredDate,
                        nextDueDate.trim().ifEmpty { null },
                        clinicName.trim().ifEmpty { null }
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
                    text = "Save Vaccination",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
