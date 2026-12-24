package dev.thomascheng.petio.petio.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

data class TimelineEventItem(
    val id: String,
    val icon: String,
    val title: String,
    val time: String,
    val date: String = "",
    val loggedAt: String = "",
    val notes: String? = null,
    val tags: List<String> = emptyList(),
    val category: String // "meal", "activity", "bathroom", "mood", "medication"
)

@Composable
fun PetioTimelineItem(
    event: TimelineEventItem,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val badgeType = when (event.category) {
        "meal" -> PetioBadgeType.MEAL
        "activity" -> PetioBadgeType.WALK
        "medication" -> PetioBadgeType.VET
        "mood" -> PetioBadgeType.MOOD
        else -> PetioBadgeType.POTTY
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Entry", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this ${event.title} entry?", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteClick(event.id)
                }) {
                    Text("Delete", color = colors.alertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.surface
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Time column
        Column(
            modifier = Modifier.width(55.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = event.time,
                style = PetioTheme.typography.caption.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Vertical indicator dot and line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when (event.category) {
                            "meal" -> colors.nutritionAmber
                            "activity" -> colors.activityGreen
                            "medication" -> colors.careBlue
                            "mood" -> colors.wellnessPurple
                            else -> colors.careBlue
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(52.dp)
                    .background(colors.divider.copy(alpha = 0.6f))
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Content Card
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                .clickable { showDeleteConfirm = true }
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PetioIconBadge(
                    type = badgeType,
                    size = 32.dp,
                    iconSize = 14
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!event.notes.isNullOrBlank()) {
                        Text(
                            text = event.notes,
                            style = PetioTheme.typography.caption.copy(fontSize = 12.sp),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            if (event.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 8.dp, start = 42.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    event.tags.forEach { tag ->
                        Text(
                            text = tag,
                            style = PetioTheme.typography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            color = colors.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.background)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
