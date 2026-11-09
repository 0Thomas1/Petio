package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

enum class PetioBadgeType {
    MEAL,
    WALK,
    POTTY,
    MOOD,
    VET,
    VACCINE,
    WEIGHT,
    ALERT
}

@Composable
fun PetioIconBadge(
    type: PetioBadgeType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Int = 18
) {
    val colors = PetioTheme.colors

    val (bgColor, textColor, label) = when (type) {
        PetioBadgeType.MEAL -> Triple(colors.nutritionAmber.copy(alpha = 0.15f), colors.nutritionAmber, "🍲")
        PetioBadgeType.WALK -> Triple(colors.activityGreen.copy(alpha = 0.15f), colors.activityGreen, "🦮")
        PetioBadgeType.POTTY -> Triple(colors.careBlue.copy(alpha = 0.15f), colors.careBlue, "💧")
        PetioBadgeType.MOOD -> Triple(colors.wellnessPurple.copy(alpha = 0.15f), colors.wellnessPurple, "✨")
        PetioBadgeType.VET -> Triple(colors.careBlue.copy(alpha = 0.15f), colors.careBlue, "🩺")
        PetioBadgeType.VACCINE -> Triple(colors.activityGreen.copy(alpha = 0.15f), colors.activityGreen, "💉")
        PetioBadgeType.WEIGHT -> Triple(colors.nutritionAmber.copy(alpha = 0.15f), colors.nutritionAmber, "⚖️")
        PetioBadgeType.ALERT -> Triple(colors.alertRed.copy(alpha = 0.15f), colors.alertRed, "⚠️")
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = iconSize.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
