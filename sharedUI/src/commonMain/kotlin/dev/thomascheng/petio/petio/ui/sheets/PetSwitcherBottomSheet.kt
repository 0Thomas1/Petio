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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetSwitcherBottomSheet(
    pets: List<Pet>,
    activePetId: String?,
    onSelectPet: (Pet) -> Unit,
    onEditPet: (Pet) -> Unit = {},
    onAddNewPet: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PetioTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Switch Pet",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(pets) { pet ->
                    val isSelected = pet.id == activePetId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) colors.activityGreen.copy(alpha = 0.12f) else colors.background)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.activityGreen else colors.cardBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSelectPet(pet)
                                onDismiss()
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                val avatarEmoji = pet.avatarUrl
                                    ?.takeIf { it.isNotBlank() && !it.startsWith("http") && !it.contains("/") }
                                    ?: when (pet.species.lowercase()) {
                                        "cat" -> "🐱"
                                        "rabbit" -> "🐰"
                                        "bird" -> "🦜"
                                        else -> "🐶"
                                    }
                                Text(text = avatarEmoji, fontSize = 22.sp)
                            }
                            Column(modifier = Modifier.padding(start = 12.dp)) {
                                Text(
                                    text = pet.name,
                                    style = PetioTheme.typography.headline.copy(fontSize = 16.sp),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = pet.breed ?: pet.species.replaceFirstChar { it.uppercase() },
                                    style = PetioTheme.typography.caption,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSelected) {
                                Text(
                                    text = "✓ Active",
                                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                    color = colors.activityGreen,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            }
                            // Edit shortcut button
                            Box(
                                modifier = Modifier
                                    .semantics { contentDescription = "Edit ${pet.name}" }
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .clickable {
                                        onDismiss()
                                        onEditPet(pet)
                                    }
                                    .padding(8.dp)
                            ) {
                                Text(text = "✏️", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onDismiss()
                    onAddNewPet()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activityGreen,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "➕ Add New Pet",
                    style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
