package dev.thomascheng.petio.petio.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun EditorialWellnessCard(
    title: String,
    activityMins: Int,
    targetActivityMins: Int,
    activityProgress: Float,
    mealsLogged: Int,
    targetMeals: Int,
    careProgress: Float,
    careStatusLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    val animatedActivity by animateFloatAsState(
        targetValue = activityProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450)
    )
    val animatedCare by animateFloatAsState(
        targetValue = careProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450)
    )
    val overallPercent = (
        ((activityProgress.coerceIn(0f, 1f) +
            (if (targetMeals > 0) (mealsLogged.toFloat() / targetMeals.toFloat()).coerceIn(0f, 1f) else 0f) +
            careProgress.coerceIn(0f, 1f)) / 3f) * 100f
        ).toInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$overallPercent%",
                style = PetioTheme.typography.title.copy(fontSize = 18.sp),
                color = colors.activityGreen
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Activity bar
        LedgerBarRow(
            dotColor = colors.activityGreen,
            label = "Activity",
            value = "$activityMins / ${targetActivityMins}m",
            progress = animatedActivity,
            barColor = colors.activityGreen
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            thickness = 1.dp,
            color = colors.divider
        )

        // 2. Nutrition segmented pills
        val segments = targetMeals.coerceIn(1, 6)
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.nutritionAmber)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Nutrition",
                        style = PetioTheme.typography.callout.copy(fontSize = 13.5.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "$mealsLogged / $targetMeals meals",
                    style = PetioTheme.typography.caption.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until segments) {
                    val isFilled = i < mealsLogged
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isFilled) colors.nutritionAmber else colors.background)
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            thickness = 1.dp,
            color = colors.divider
        )

        // 3. Care & Meds bar
        LedgerBarRow(
            dotColor = colors.careBlue,
            label = "Care & Meds",
            value = careStatusLabel,
            progress = animatedCare,
            barColor = colors.careBlue
        )
    }
}

@Composable
private fun LedgerBarRow(
    dotColor: Color,
    label: String,
    value: String,
    progress: Float,
    barColor: Color
) {
    val colors = PetioTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = PetioTheme.typography.callout.copy(fontSize = 13.5.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = value,
                style = PetioTheme.typography.caption.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.background)
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
            }
        }
    }
}
