package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

data class CalendarDayItem(
    val dateString: String, // e.g. "2026-11-08"
    val dayOfWeekShort: String, // e.g. "Sun"
    val dayOfMonth: String, // e.g. "8"
    val isToday: Boolean,
    val completionPercent: Int = 0
)

@Composable
fun PetioCalendarStrip(
    days: List<CalendarDayItem>,
    selectedDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { day ->
            val isSelected = day.dateString == selectedDate
            val backgroundColor = when {
                isSelected -> colors.textPrimary
                day.isToday -> colors.surface
                else -> Color.Transparent
            }
            val textColor = when {
                isSelected -> colors.surface
                else -> colors.textPrimary
            }
            val subtextColor = when {
                isSelected -> colors.surface.copy(alpha = 0.78f)
                else -> colors.textSecondary
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(backgroundColor)
                    .then(
                        if (!isSelected && day.isToday) {
                            Modifier.border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                        } else Modifier
                    )
                    .clickable { onDateSelected(day.dateString) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = day.dayOfWeekShort,
                    style = PetioTheme.typography.caption.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = subtextColor
                )
                Text(
                    text = day.dayOfMonth,
                    style = PetioTheme.typography.headline.copy(
                        fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 15.sp
                    ),
                    color = textColor
                )
                // Completion dot
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> Color.White
                                day.completionPercent >= 100 -> colors.activityGreen
                                day.completionPercent > 0 -> colors.nutritionAmber
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}
