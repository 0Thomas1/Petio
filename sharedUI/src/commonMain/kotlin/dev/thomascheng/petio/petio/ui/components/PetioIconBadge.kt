package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.thomascheng.petio.petio.ui.designsystem.PetioIcon
import dev.thomascheng.petio.petio.ui.designsystem.PetioVectorIcon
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

    val (bgColor, iconTint, icon) = when (type) {
        PetioBadgeType.MEAL -> Triple(colors.nutritionAmber.copy(alpha = 0.14f), colors.nutritionAmber, PetioIcon.Meal)
        PetioBadgeType.WALK -> Triple(colors.activityGreen.copy(alpha = 0.14f), colors.activityGreen, PetioIcon.Walk)
        PetioBadgeType.POTTY -> Triple(colors.careBlue.copy(alpha = 0.10f), colors.careBlue, PetioIcon.Potty)
        PetioBadgeType.MOOD -> Triple(colors.wellnessPurple.copy(alpha = 0.14f), colors.wellnessPurple, PetioIcon.Mood)
        PetioBadgeType.VET -> Triple(colors.careBlue.copy(alpha = 0.10f), colors.careBlue, PetioIcon.Vet)
        PetioBadgeType.VACCINE -> Triple(colors.activityGreen.copy(alpha = 0.14f), colors.activityGreen, PetioIcon.Vaccine)
        PetioBadgeType.WEIGHT -> Triple(colors.nutritionAmber.copy(alpha = 0.14f), colors.nutritionAmber, PetioIcon.Weight)
        PetioBadgeType.ALERT -> Triple(colors.alertRed.copy(alpha = 0.12f), colors.alertRed, PetioIcon.Alert)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        PetioVectorIcon(
            icon = icon,
            tint = iconTint,
            size = iconSize.dp
        )
    }
}
