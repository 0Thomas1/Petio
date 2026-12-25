package dev.thomascheng.petio.petio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogMoodBottomSheet(
    onDismiss: () -> Unit,
    contextualDateBanner: String? = null,
    onSaveMood: (energy: String, mood: String) -> Unit
) {
    val colors = PetioTheme.colors
    var energy by remember { mutableStateOf("normal") }
    var mood by remember { mutableStateOf("happy") }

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
                text = "Log Mood & Energy",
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
                    .background(colors.wellnessPurple.copy(alpha = 0.12f))
                    .border(1.dp, colors.wellnessPurple.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable {
                        onSaveMood("normal", "happy")
                    }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "⚡ Quick Log (Happy & Normal Energy)",
                        style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Energy: Normal • Mood: Happy 😊",
                        style = PetioTheme.typography.caption,
                        color = colors.textSecondary
                    )
                }
                Text(
                    text = "1-Tap Log",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.wellnessPurple
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Energy Level", style = PetioTheme.typography.caption, color = colors.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.background)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("lethargic", "low", "normal", "high").forEach { e ->
                    val isSelected = energy == e
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.textPrimary else Color.Transparent)
                            .clickable { energy = e }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = e.replaceFirstChar { it.uppercase() },
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) colors.surface else colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Mood", style = PetioTheme.typography.caption, color = colors.textSecondary)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("happy", "calm", "anxious", "restless", "aggressive").forEach { m ->
                    val isSelected = mood == m
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) colors.wellnessPurple else colors.background)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.wellnessPurple else colors.cardBorder,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { mood = m }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = m.replaceFirstChar { it.uppercase() },
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) Color.White else colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    onSaveMood(energy, mood)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.wellnessPurple,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Save Mood",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
