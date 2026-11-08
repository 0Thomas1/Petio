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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMealBottomSheet(
    onDismiss: () -> Unit,
    contextualDateBanner: String? = null,
    onSaveMeal: (foodType: String, portion: Double, unit: String, appetite: String) -> Unit
) {
    val colors = PetioTheme.colors
    var foodType by remember { mutableStateOf("dry") }
    var portionText by remember { mutableStateOf("150") }
    var appetite by remember { mutableStateOf("all") }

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
                text = "Log Meal",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            if (contextualDateBanner != null) {
                Text(
                    text = "🗓️ $contextualDateBanner",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.careBlue,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1-Tap Quick Repeat Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.nutritionAmber.copy(alpha = 0.12f))
                    .border(1.dp, colors.nutritionAmber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable {
                        onSaveMeal("dry", 150.0, "g", "all")
                    }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "⚡ Quick Log (Same as Last)",
                        style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "150g Dry Kibble • Ate all",
                        style = PetioTheme.typography.caption,
                        color = colors.textSecondary
                    )
                }
                Text(
                    text = "1-Tap Log",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.nutritionAmber
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Custom Meal Details",
                style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text("Food Type", style = PetioTheme.typography.caption, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                listOf("dry", "wet", "raw", "treat").forEach { type ->
                    val isSelected = foodType == type
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.nutritionAmber else colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .clickable { foodType = type }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = type.replaceFirstChar { it.uppercase() },
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = portionText,
                onValueChange = { portionText = it },
                label = { Text("Portion (grams)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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

            Text("Appetite", style = PetioTheme.typography.caption, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                listOf("all", "half", "little", "refused").forEach { app ->
                    val isSelected = appetite == app
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.nutritionAmber else colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .clickable { appetite = app }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = app.replaceFirstChar { it.uppercase() },
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val portion = portionText.toDoubleOrNull() ?: 150.0
                    onSaveMeal(foodType, portion, "g", appetite)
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
                    text = "Save Meal",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
