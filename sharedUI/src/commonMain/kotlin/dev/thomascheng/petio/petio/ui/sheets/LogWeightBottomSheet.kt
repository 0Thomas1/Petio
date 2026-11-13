package dev.thomascheng.petio.petio.ui.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogWeightBottomSheet(
    unit: String = "kg",
    onDismiss: () -> Unit,
    onSaveWeight: (weight: Double, notes: String?, date: String) -> Unit
) {
    val colors = PetioTheme.colors
    val todayDate = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
    }

    var weightText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(todayDate) }
    var notesText by remember { mutableStateOf("") }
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
        ) {
            Text(
                text = "Log Pet Weight",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Record a weigh-in to update your pet's growth curve.",
                style = PetioTheme.typography.caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            // Weight Input
            OutlinedTextField(
                value = weightText,
                onValueChange = {
                    weightText = it
                    errorText = null
                },
                label = { Text("Weight ($unit) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.nutritionAmber,
                    unfocusedBorderColor = colors.cardBorder
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Date Input
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.nutritionAmber,
                    unfocusedBorderColor = colors.cardBorder
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Notes Input
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (Scale used, conditions - Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.nutritionAmber,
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

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val weightVal = weightText.toDoubleOrNull()
                    if (weightVal == null) {
                        errorText = "Please enter a valid weight number (e.g. 15.5)."
                        return@Button
                    }
                    onSaveWeight(weightVal, notesText.trim().ifEmpty { null }, dateText.trim())
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.nutritionAmber,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Save Weigh-in",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
