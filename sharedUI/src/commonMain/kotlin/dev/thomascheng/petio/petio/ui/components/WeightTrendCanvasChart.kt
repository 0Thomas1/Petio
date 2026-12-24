package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.WeightLog
import dev.thomascheng.petio.petio.filterWeightLogsByTimeframe
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun WeightTrendCanvasChart(
    weightLogs: List<WeightLog>,
    targetWeight: Double?,
    unit: String = "kg",
    onLogWeightClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    var selectedTimeframe by remember { mutableStateOf("6M") }
    val timeframes = listOf("1M", "6M", "1Y", "All")

    val filteredLogs = remember(weightLogs, selectedTimeframe) {
        filterWeightLogsByTimeframe(weightLogs, selectedTimeframe)
    }
    val weights = remember(filteredLogs) { filteredLogs.map { it.weight } }

    val effectiveTarget = if (targetWeight != null && targetWeight > 0.0) targetWeight else 0.0
    val latestWeight = remember(weightLogs) {
        weightLogs.maxByOrNull { it.loggedAt }?.weight ?: 0.0
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        // Header with Timeframe Pills and "+ Log Weight" button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weight Trend",
                    style = PetioTheme.typography.headline.copy(fontSize = 16.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Current: $latestWeight $unit • Target: $effectiveTarget $unit",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Timeframe pills
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                        .padding(2.dp)
                ) {
                    timeframes.forEach { tf ->
                        val isSelected = tf == selectedTimeframe
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) colors.textPrimary else Color.Transparent)
                                .clickable { selectedTimeframe = tf }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tf,
                                style = PetioTheme.typography.caption.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) colors.surface else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // + Log Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.nutritionAmber)
                        .clickable { onLogWeightClick() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "+ Log",
                        style = PetioTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Chart or Low-Data Milestone Card
        if (weights.size < 3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.background)
                    .clickable { onLogWeightClick() }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "⚖️", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            weightLogs.isEmpty() -> "No weigh-ins logged yet"
                            weights.isEmpty() -> "No weigh-ins in $selectedTimeframe"
                            else -> "Baseline recorded ($latestWeight $unit)"
                        },
                        style = PetioTheme.typography.headline.copy(fontSize = 13.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tap here or '+ Log' above to record weights.",
                        style = PetioTheme.typography.caption,
                        color = colors.nutritionAmber
                    )
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val width = size.width
                val height = size.height

                val minVal = listOfNotNull(weights.minOrNull(), if (effectiveTarget > 0) effectiveTarget else null).minOrNull() ?: 0.0
                val maxVal = listOfNotNull(weights.maxOrNull(), if (effectiveTarget > 0) effectiveTarget else null).maxOrNull() ?: 10.0
                val minW = minVal * 0.95
                val maxW = maxVal * 1.05
                val range = if (maxW > minW) (maxW - minW) else 1.0

                fun getY(weight: Double): Float {
                    return (height - ((weight - minW) / range * height)).toFloat()
                }

                // Draw target guideline (dashed) ONLY if target > 0
                if (effectiveTarget > 0.0) {
                    val targetY = getY(effectiveTarget)
                    drawLine(
                        color = colors.nutritionAmber.copy(alpha = 0.5f),
                        start = Offset(0f, targetY),
                        end = Offset(width, targetY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    )
                }

                // Plot points & curve
                val stepX = width / (weights.size - 1).coerceAtLeast(1)
                val path = Path()
                val fillPath = Path()
                weights.forEachIndexed { index, weight ->
                    val x = index * stepX
                    val y = getY(weight)
                    if (index == 0) {
                        path.moveTo(x, y)
                        fillPath.moveTo(x, y)
                    } else {
                        val prevX = (index - 1) * stepX
                        val prevY = getY(weights[index - 1])
                        val cX1 = prevX + (x - prevX) / 2f
                        val cX2 = prevX + (x - prevX) / 2f
                        path.cubicTo(cX1, prevY, cX2, y, x, y)
                        fillPath.cubicTo(cX1, prevY, cX2, y, x, y)
                    }

                    // Draw data point dots
                    drawCircle(
                        color = colors.activityGreen,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }

                // Fill gradient beneath curve
                fillPath.lineTo(width, height)
                fillPath.lineTo(0f, height)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(colors.activityGreen.copy(alpha = 0.2f), Color.Transparent)
                    )
                )

                drawPath(
                    path = path,
                    color = colors.activityGreen,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
    }
}
