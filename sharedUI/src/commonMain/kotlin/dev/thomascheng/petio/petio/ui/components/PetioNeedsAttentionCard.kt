package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.designsystem.PetioIcon
import dev.thomascheng.petio.petio.ui.designsystem.PetioVectorIcon
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun PetioNeedsAttentionCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    val cardBg = if (colors.isDark) colors.surface else colors.textPrimary
    val onCard = if (colors.isDark) colors.textPrimary else colors.surface

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.primaryAmber.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                PetioVectorIcon(
                    icon = PetioIcon.Alert,
                    tint = colors.primaryAmber,
                    size = 18.dp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                    color = onCard,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = PetioTheme.typography.caption.copy(fontSize = 12.sp),
                    color = onCard.copy(alpha = 0.78f)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = actionLabel,
            style = PetioTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(colors.primaryAmber)
                .clickable { onAction() }
                .padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}
