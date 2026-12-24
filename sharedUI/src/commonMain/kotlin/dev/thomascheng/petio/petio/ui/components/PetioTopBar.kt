package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetioTopBar(
    activePet: Pet?,
    isOffline: Boolean = false,
    onSwitchPetClicked: () -> Unit = {}
) {
    val colors = PetioTheme.colors

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background
        ),
        title = {
            if (activePet != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                        .clickable { onSwitchPetClicked() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.background),
                        contentAlignment = Alignment.Center
                    ) {
                        val emoji = activePet.avatarUrl
                            ?.takeIf { it.isNotBlank() && !it.startsWith("http") && !it.contains("/") }
                            ?: when (activePet.species.lowercase()) {
                                "cat" -> "🐱"
                                "rabbit" -> "🐰"
                                "bird" -> "🦜"
                                else -> "🐶"
                            }
                        Text(text = emoji, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = activePet.name,
                        style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = " ▾",
                        style = PetioTheme.typography.caption.copy(fontSize = 13.sp),
                        color = colors.textSecondary
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                        .clickable { onSwitchPetClicked() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "➕ Add Your Pet",
                        style = PetioTheme.typography.headline.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.activityGreen
                        )
                    )
                }
            }
        },
        actions = {
            // Offline / Synced pill badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isOffline) colors.nutritionAmber else colors.activityGreen)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isOffline) "Offline" else "Synced",
                    style = PetioTheme.typography.caption.copy(fontSize = 10.sp),
                    color = colors.textSecondary
                )
            }
        }
    )
}
