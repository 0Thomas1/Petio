package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun PetioQuickActionRow(
    onMealClick: () -> Unit,
    onWalkClick: () -> Unit,
    onBathroomClick: () -> Unit,
    onMoodClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionButton(
            badgeType = PetioBadgeType.MEAL,
            label = "Meal",
            onClick = onMealClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            badgeType = PetioBadgeType.WALK,
            label = "Walk",
            onClick = onWalkClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            badgeType = PetioBadgeType.POTTY,
            label = "Potty",
            onClick = onBathroomClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionButton(
            badgeType = PetioBadgeType.MOOD,
            label = "Mood",
            onClick = onMoodClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionButton(
    badgeType: PetioBadgeType,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PetioIconBadge(
            type = badgeType,
            size = 38.dp,
            iconSize = 18
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = PetioTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = colors.textPrimary
        )
    }
}
