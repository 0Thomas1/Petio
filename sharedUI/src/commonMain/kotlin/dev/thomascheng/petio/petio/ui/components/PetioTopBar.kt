package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun PetioTopBar(
    activePet: Pet?,
    isOffline: Boolean = false,
    onSwitchPetClicked: () -> Unit = {}
) {
    val colors = PetioTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activePet != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSwitchPetClicked() }
                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = activePet.name.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                    Text(
                        text = initial,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = colors.background,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = activePet.name,
                    style = PetioTheme.typography.headline.copy(fontSize = 16.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                val breedLabel = activePet.breed?.takeIf { it.isNotBlank() }
                if (breedLabel != null) {
                    Text(
                        text = " · $breedLabel",
                        style = PetioTheme.typography.caption.copy(fontSize = 13.sp),
                        color = colors.textSecondary
                    )
                }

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
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(999.dp))
                    .clickable { onSwitchPetClicked() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Add Your Pet",
                    style = PetioTheme.typography.headline.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isOffline) colors.primaryAmber else colors.activityGreen)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isOffline) "Offline" else "Synced",
                style = PetioTheme.typography.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                color = colors.textSecondary
            )
        }
    }
}
