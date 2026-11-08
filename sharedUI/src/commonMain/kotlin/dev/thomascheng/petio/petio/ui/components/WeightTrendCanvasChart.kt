package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun WeightTrendCanvasChart(
    weights: List<Double>,
    targetWeight: Double?,
    unit: String = "kg",
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(180.dp)
        .padding(16.dp)
) {
    if (weights.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "No weight logs yet. Log a weight to view trends.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val targetColor = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val minVal = listOfNotNull(weights.minOrNull(), targetWeight).minOrNull() ?: 0.0
        val maxVal = listOfNotNull(weights.maxOrNull(), targetWeight).maxOrNull() ?: 10.0
        val minW = minVal * 0.9
        val maxW = maxVal * 1.1
        val range = if (maxW > minW) (maxW - minW) else 1.0

        fun getY(weight: Double): Float {
            return (height - ((weight - minW) / range * height)).toFloat()
        }

        // Draw target line (dashed) if present
        if (targetWeight != null) {
            val targetY = getY(targetWeight)
            drawLine(
                color = targetColor.copy(alpha = 0.6f),
                start = Offset(0f, targetY),
                end = Offset(width, targetY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
            )
        }

        // Calculate points
        val stepX = if (weights.size > 1) width / (weights.size - 1) else width / 2
        val points = weights.mapIndexed { index, w ->
            val x = if (weights.size > 1) index * stepX else width / 2
            val y = getY(w)
            Offset(x, y)
        }

        // Draw path connecting points
        if (points.size > 1) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = path,
                color = primaryColor,
                style = Stroke(width = 6f)
            )
        }

        // Draw point circles
        for (point in points) {
            drawCircle(
                color = primaryColor,
                radius = 8f,
                center = point
            )
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = point
            )
        }
    }
}
