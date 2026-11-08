package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import kotlin.math.roundToInt

fun calculateRingSweep(progress: Float): Float {
    val clamped = progress.coerceIn(0f, 1f)
    return clamped * 360f
}

fun calculateAverageCompletion(
    activityProgress: Float,
    nutritionProgress: Float,
    careProgress: Float
): Int {
    val avg = ((activityProgress.coerceIn(0f, 1f) +
            nutritionProgress.coerceIn(0f, 1f) +
            careProgress.coerceIn(0f, 1f)) / 3f) * 100f
    return avg.roundToInt()
}

@Composable
fun PetioFitnessRings(
    activityProgress: Float,
    nutritionProgress: Float,
    careProgress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    strokeWidth: Dp = 10.dp,
    ringSpacing: Dp = 4.dp
) {
    val colors = PetioTheme.colors
    val avgPercent = calculateAverageCompletion(activityProgress, nutritionProgress, careProgress)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val spacingPx = ringSpacing.toPx()
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Ring 1 (Outer: Activity - Green)
            val r1Diameter = this.size.width - strokePx
            drawRing(
                center = center,
                diameter = r1Diameter,
                strokeWidth = strokePx,
                trackColor = colors.activityGreen.copy(alpha = 0.2f),
                activeColor = colors.activityGreen,
                progress = activityProgress
            )

            // Ring 2 (Middle: Nutrition - Amber)
            val r2Diameter = r1Diameter - (strokePx * 2f) - (spacingPx * 2f)
            if (r2Diameter > 0) {
                drawRing(
                    center = center,
                    diameter = r2Diameter,
                    strokeWidth = strokePx,
                    trackColor = colors.nutritionAmber.copy(alpha = 0.2f),
                    activeColor = colors.nutritionAmber,
                    progress = nutritionProgress
                )
            }

            // Ring 3 (Inner: Care/Meds - Blue)
            val r3Diameter = r2Diameter - (strokePx * 2f) - (spacingPx * 2f)
            if (r3Diameter > 0) {
                drawRing(
                    center = center,
                    diameter = r3Diameter,
                    strokeWidth = strokePx,
                    trackColor = colors.careBlue.copy(alpha = 0.2f),
                    activeColor = colors.careBlue,
                    progress = careProgress
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$avgPercent%",
                style = PetioTheme.typography.title.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                ),
                color = colors.textPrimary
            )
            Text(
                text = "Today",
                style = PetioTheme.typography.caption.copy(fontSize = 11.sp),
                color = colors.textSecondary
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRing(
    center: Offset,
    diameter: Float,
    strokeWidth: Float,
    trackColor: Color,
    activeColor: Color,
    progress: Float
) {
    val topLeft = Offset(center.x - diameter / 2f, center.y - diameter / 2f)
    val ringSize = Size(diameter, diameter)

    // Background track
    drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = ringSize,
        style = Stroke(width = strokeWidth)
    )

    // Active progress arc starting from top (-90 degrees)
    val sweep = calculateRingSweep(progress)
    if (sweep > 0f) {
        drawArc(
            color = activeColor,
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}
