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
import dev.thomascheng.petio.petio.domain.models.VetVisit
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun VetVisitCard(
    visit: VetVisit,
    onViewDocument: (path: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = visit.clinicName,
                    style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${visit.visitDate}${if (!visit.veterinarian.isNullOrBlank()) " • ${visit.veterinarian}" else ""}",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Cost badge if present
            val visitCost = visit.cost
            if (visitCost != null && visitCost > 0.0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.activityGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$$visitCost",
                        style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                        color = colors.activityGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Visit type tag
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.careBlue.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = visit.visitType.replaceFirstChar { it.uppercase() },
                    style = PetioTheme.typography.caption.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.careBlue
                )
            }

            if (!visit.diagnosis.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.background)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Dx: ${visit.diagnosis}",
                        style = PetioTheme.typography.caption.copy(fontSize = 11.sp),
                        color = colors.textPrimary
                    )
                }
            }
        }

        val visitNotes = visit.notes
        if (!visitNotes.isNullOrBlank()) {
            Text(
                text = visitNotes,
                style = PetioTheme.typography.body.copy(fontSize = 13.sp),
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Document / Invoice Attachment Badges
        val docPath = visit.documentPath ?: visit.invoicePath
        if (!docPath.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                    .clickable { onViewDocument(docPath) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(text = "📄", fontSize = 14.sp)
                Text(
                    text = "View Attached Report / Invoice",
                    style = PetioTheme.typography.caption.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.careBlue
                    ),
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp)
                )
                Text(text = "↗", fontSize = 12.sp, color = colors.careBlue)
            }
        }
    }
}
