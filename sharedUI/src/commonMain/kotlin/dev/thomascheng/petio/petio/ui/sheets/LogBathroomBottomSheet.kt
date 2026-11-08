package dev.thomascheng.petio.petio.ui.sheets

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBathroomBottomSheet(
    onDismiss: () -> Unit,
    contextualDateBanner: String? = null,
    onSaveBathroom: (type: String, stoolScore: String?, hasAbnormality: Boolean) -> Unit
) {
    val colors = PetioTheme.colors
    var type by remember { mutableStateOf("stool") }
    var stoolScore by remember { mutableStateOf("normal") }
    var hasAbnormality by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Log Bathroom",
                style = PetioTheme.typography.title,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            if (contextualDateBanner != null) {
                Text(
                    text = "🗓️ $contextualDateBanner",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.careBlue,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1-Tap Quick Repeat Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.careBlue.copy(alpha = 0.12f))
                    .border(1.dp, colors.careBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable {
                        onSaveBathroom("stool", "normal", false)
                    }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "⚡ Quick Log (Normal Stool)",
                        style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Type: Stool • Consistency: Normal",
                        style = PetioTheme.typography.caption,
                        color = colors.textSecondary
                    )
                }
                Text(
                    text = "1-Tap Log",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.careBlue
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Custom Details",
                style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text("Elimination Type", style = PetioTheme.typography.caption, color = colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                listOf("urine", "stool", "both").forEach { item ->
                    val isSelected = type == item
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.careBlue else colors.background)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                            .clickable { type = item }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.replaceFirstChar { it.uppercase() },
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else colors.textPrimary
                        )
                    }
                }
            }

            if (type == "stool" || type == "both") {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Stool Consistency (Bristol Scale)", style = PetioTheme.typography.caption, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    listOf("hard", "normal", "soft", "diarrhea").forEach { score ->
                        val isSelected = stoolScore == score
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) colors.careBlue else colors.background)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { stoolScore = score }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = score.replaceFirstChar { it.uppercase() },
                                style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) Color.White else colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = hasAbnormality,
                        onCheckedChange = { hasAbnormality = it },
                        colors = CheckboxDefaults.colors(checkedColor = colors.alertRed)
                    )
                    Text(
                        text = "Flag abnormality (blood, mucus, foreign object)",
                        style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = if (hasAbnormality) colors.alertRed else colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    onSaveBathroom(type, if (type == "urine") null else stoolScore, hasAbnormality)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.careBlue,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Save Bathroom Log",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
