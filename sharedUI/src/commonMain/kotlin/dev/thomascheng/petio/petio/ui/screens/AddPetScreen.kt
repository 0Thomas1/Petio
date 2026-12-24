package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun AddPetScreen(
    initialPet: Pet? = null,
    onPetSaved: (
        name: String,
        species: String,
        breed: String?,
        targetWeight: Double?,
        weightUnit: String,
        activityGoalMins: Int,
        mealsPerDay: Int,
        avatarEmoji: String
    ) -> Unit,
    onDeletePet: (() -> Unit)? = null,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    val isEditing = initialPet != null
    val emojis = listOf("🐕", "🐩", "🐈", "🐈‍⬛", "🐇", "🦜", "🐾")
    val speciesList = listOf("Dog", "Cat", "Rabbit", "Bird", "Other")

    var name by remember(initialPet?.id) { mutableStateOf(initialPet?.name ?: "") }
    var species by remember(initialPet?.id) { mutableStateOf(initialPet?.species?.lowercase() ?: "dog") }
    var breed by remember(initialPet?.id) { mutableStateOf(initialPet?.breed ?: "") }
    var targetWeightText by remember(initialPet?.id) {
        mutableStateOf(
            initialPet?.targetWeight?.takeIf { it > 0.0 }?.toString() ?: ""
        )
    }
    var weightUnit by remember(initialPet?.id) { mutableStateOf(initialPet?.weightUnit ?: "kg") }
    var activityGoalMins by remember(initialPet?.id) { mutableStateOf(initialPet?.activityGoalMins ?: 45) }
    var mealsPerDay by remember(initialPet?.id) { mutableStateOf(initialPet?.dailyMeals ?: 2) }
    var selectedEmoji by remember(initialPet?.id) {
        mutableStateOf(
            initialPet?.avatarUrl?.takeIf { it in emojis }
                ?: when (initialPet?.species?.lowercase()) {
                    "cat" -> "🐈"
                    "rabbit" -> "🐇"
                    "bird" -> "🦜"
                    else -> "🐕"
                }
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    if (showArchiveConfirm && initialPet != null && onDeletePet != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = {
                Text(
                    text = "Archive ${initialPet.name}?",
                    style = PetioTheme.typography.title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This hides ${initialPet.name} from your active pets list while preserving historical records.",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirm = false
                        onDeletePet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.alertRed)
                ) {
                    Text("Archive", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.surface
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Text(
            text = if (isEditing) "Edit Pet Profile" else "Add New Pet",
            style = PetioTheme.typography.largeTitle,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isEditing) {
                "Update your pet's details, targets, and daily rings."
            } else {
                "Create your pet's profile, health targets, and daily rings."
            },
            style = PetioTheme.typography.caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        // 1. Avatar Selector
        Text(
            text = "Select Avatar Icon",
            style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(emojis) { emoji ->
                val isSelected = emoji == selectedEmoji
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.activityGreen.copy(alpha = 0.2f) else colors.surface)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colors.activityGreen else colors.cardBorder,
                            shape = CircleShape
                        )
                        .clickable { selectedEmoji = emoji }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 26.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 2. Name Input
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                errorText = null
            },
            label = { Text("Pet Name *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.activityGreen,
                unfocusedBorderColor = colors.cardBorder
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Species Selector
        Text(
            text = "Species",
            style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            speciesList.forEach { s ->
                val isSelected = s.lowercase() == species.lowercase()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) colors.activityGreen else colors.surface)
                        .border(1.dp, if (isSelected) colors.activityGreen else colors.cardBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            species = s.lowercase()
                            if (species == "dog") {
                                activityGoalMins = 45
                                selectedEmoji = "🐕"
                            } else if (species == "cat") {
                                activityGoalMins = 15
                                selectedEmoji = "🐈"
                            } else {
                                activityGoalMins = 20
                                selectedEmoji = "🐾"
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = s,
                        style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSelected) Color.White else colors.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Breed Input
        OutlinedTextField(
            value = breed,
            onValueChange = { breed = it },
            label = { Text("Breed (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.activityGreen,
                unfocusedBorderColor = colors.cardBorder
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 5. Target Weight & Unit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = targetWeightText,
                onValueChange = { targetWeightText = it },
                label = { Text("Target Weight") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.activityGreen,
                    unfocusedBorderColor = colors.cardBorder
                )
            )

            // Unit toggle pills
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                listOf("kg", "lbs").forEach { unit ->
                    val isSelected = unit == weightUnit
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.textPrimary else Color.Transparent)
                            .clickable { weightUnit = unit }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = unit,
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) colors.surface else colors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 6. Daily Goals Section
        Text(
            text = "Daily Wellness Goals",
            style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Daily Activity Target",
                    style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Minutes of walk or play",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .clickable { if (activityGoalMins > 10) activityGoalMins -= 5 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "−", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${activityGoalMins}m",
                    style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .clickable { activityGoalMins += 5 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "+", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Feeding Frequency",
                    style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Meals scheduled per day",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .clickable { if (mealsPerDay > 1) mealsPerDay -= 1 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "−", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "$mealsPerDay",
                    style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .clickable { mealsPerDay += 1 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "+", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (errorText != null) {
            Text(
                text = errorText ?: "",
                color = colors.alertRed,
                style = PetioTheme.typography.caption,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Save & Cancel Actions
        Button(
            onClick = {
                if (name.isBlank()) {
                    errorText = "Please enter a pet name."
                    return@Button
                }
                val weight = targetWeightText.toDoubleOrNull() ?: 0.0
                onPetSaved(
                    name.trim(),
                    species.lowercase(),
                    breed.trim().ifEmpty { null },
                    weight,
                    weightUnit,
                    activityGoalMins,
                    mealsPerDay,
                    selectedEmoji
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.activityGreen,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (isEditing) "Update Pet Profile" else "Save Pet Profile",
                style = PetioTheme.typography.headline,
                fontWeight = FontWeight.Bold
            )
        }

        if (isEditing && onDeletePet != null) {
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { showArchiveConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.alertRed
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.alertRed.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Archive Pet",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.textPrimary
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorder)
        ) {
            Text(
                text = "Cancel",
                style = PetioTheme.typography.headline,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
