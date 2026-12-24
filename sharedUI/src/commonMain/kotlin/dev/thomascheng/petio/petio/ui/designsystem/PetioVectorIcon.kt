package dev.thomascheng.petio.petio.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PetioIcon {
    Wellness,
    Medical,
    Profile,
    Meal,
    Walk,
    Potty,
    Mood,
    Vet,
    Vaccine,
    Weight,
    Alert
}

@Composable
fun PetioVectorIcon(
    icon: PetioIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = (w * 0.085f).coerceAtLeast(1.6.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (icon) {
            PetioIcon.Wellness -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.84f)
                    cubicTo(w * 0.18f, h * 0.62f, w * 0.12f, h * 0.36f, w * 0.28f, h * 0.24f)
                    cubicTo(w * 0.38f, h * 0.16f, w * 0.47f, h * 0.24f, w * 0.50f, h * 0.32f)
                    cubicTo(w * 0.53f, h * 0.24f, w * 0.62f, h * 0.16f, w * 0.72f, h * 0.24f)
                    cubicTo(w * 0.88f, h * 0.36f, w * 0.82f, h * 0.62f, w * 0.50f, h * 0.84f)
                    close()
                }
                drawPath(p, color = tint, style = stroke)
            }

            PetioIcon.Medical, PetioIcon.Vet -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.20f),
                    size = Size(w * 0.72f, h * 0.62f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.66f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.35f, h * 0.51f), Offset(w * 0.65f, h * 0.51f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            PetioIcon.Profile -> {
                drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.32f), style = stroke)
                val arc = Path().apply {
                    moveTo(w * 0.20f, h * 0.82f)
                    cubicTo(w * 0.24f, h * 0.60f, w * 0.76f, h * 0.60f, w * 0.80f, h * 0.82f)
                }
                drawPath(arc, color = tint, style = stroke)
            }

            PetioIcon.Meal -> {
                val bowl = Path().apply {
                    moveTo(w * 0.16f, h * 0.52f)
                    lineTo(w * 0.84f, h * 0.52f)
                    cubicTo(w * 0.82f, h * 0.78f, w * 0.68f, h * 0.84f, w * 0.50f, h * 0.84f)
                    cubicTo(w * 0.32f, h * 0.84f, w * 0.18f, h * 0.78f, w * 0.16f, h * 0.52f)
                    close()
                }
                drawPath(bowl, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.36f, h * 0.32f), Offset(w * 0.36f, h * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.40f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.64f, h * 0.32f), Offset(w * 0.64f, h * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            PetioIcon.Walk -> {
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.54f, h * 0.22f), style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.48f, h * 0.34f)
                    lineTo(w * 0.42f, h * 0.58f)
                    lineTo(w * 0.28f, h * 0.82f)
                    moveTo(w * 0.42f, h * 0.58f)
                    lineTo(w * 0.60f, h * 0.66f)
                    lineTo(w * 0.68f, h * 0.82f)
                    moveTo(w * 0.30f, h * 0.46f)
                    lineTo(w * 0.48f, h * 0.38f)
                    lineTo(w * 0.68f, h * 0.48f)
                }
                drawPath(body, color = tint, style = stroke)
            }

            PetioIcon.Potty -> {
                val drop = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.74f, h * 0.46f, w * 0.80f, h * 0.62f, w * 0.74f, h * 0.74f)
                    cubicTo(w * 0.66f, h * 0.86f, w * 0.34f, h * 0.86f, w * 0.26f, h * 0.74f)
                    cubicTo(w * 0.20f, h * 0.62f, w * 0.26f, h * 0.46f, w * 0.50f, h * 0.16f)
                    close()
                }
                drawPath(drop, color = tint, style = stroke)
            }

            PetioIcon.Mood -> {
                drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                val smile = Path().apply {
                    moveTo(w * 0.36f, h * 0.56f)
                    cubicTo(w * 0.42f, h * 0.66f, w * 0.58f, h * 0.66f, w * 0.64f, h * 0.56f)
                }
                drawPath(smile, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.40f, h * 0.42f))
                drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.60f, h * 0.42f))
            }

            PetioIcon.Vaccine -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.78f, h * 0.28f)
                    lineTo(w * 0.74f, h * 0.60f)
                    cubicTo(w * 0.70f, h * 0.74f, w * 0.58f, h * 0.82f, w * 0.50f, h * 0.86f)
                    cubicTo(w * 0.42f, h * 0.82f, w * 0.30f, h * 0.74f, w * 0.26f, h * 0.60f)
                    lineTo(w * 0.22f, h * 0.28f)
                    close()
                }
                drawPath(shield, color = tint, style = stroke)
                val check = Path().apply {
                    moveTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.47f, h * 0.60f)
                    lineTo(w * 0.64f, h * 0.42f)
                }
                drawPath(check, color = tint, style = stroke)
            }

            PetioIcon.Weight -> {
                val trend = Path().apply {
                    moveTo(w * 0.16f, h * 0.72f)
                    lineTo(w * 0.40f, h * 0.52f)
                    lineTo(w * 0.58f, h * 0.60f)
                    lineTo(w * 0.84f, h * 0.28f)
                }
                drawPath(trend, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.84f, h * 0.28f))
            }

            PetioIcon.Alert -> {
                val bell = Path().apply {
                    moveTo(w * 0.50f, h * 0.18f)
                    cubicTo(w * 0.32f, h * 0.18f, w * 0.26f, h * 0.34f, w * 0.26f, h * 0.52f)
                    lineTo(w * 0.20f, h * 0.68f)
                    lineTo(w * 0.80f, h * 0.68f)
                    lineTo(w * 0.74f, h * 0.52f)
                    cubicTo(w * 0.74f, h * 0.34f, w * 0.68f, h * 0.18f, w * 0.50f, h * 0.18f)
                }
                drawPath(bell, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.43f, h * 0.80f), Offset(w * 0.57f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
    }
}
