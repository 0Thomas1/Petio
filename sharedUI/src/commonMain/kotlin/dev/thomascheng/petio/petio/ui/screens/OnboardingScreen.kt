package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.ui.components.PetioBadgeType
import dev.thomascheng.petio.petio.ui.components.PetioIconBadge
import dev.thomascheng.petio.petio.ui.designsystem.PetioIcon
import dev.thomascheng.petio.petio.ui.designsystem.PetioVectorIcon
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun OnboardingScreen(
    onAddFirstPet: () -> Unit,
    onSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(colors.textPrimary),
            contentAlignment = Alignment.Center
        ) {
            PetioVectorIcon(
                icon = PetioIcon.Wellness,
                tint = colors.primaryAmber,
                size = 36.dp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Welcome to Petio",
            style = PetioTheme.typography.largeTitle,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Your pet's daily wellness journal, preventative records, and medication reminders in one calm place.",
            style = PetioTheme.typography.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(30.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FeatureRow(
                badgeType = PetioBadgeType.WALK,
                title = "Daily Wellness Rings",
                desc = "Track walks, nutrition portions, and daily habits."
            )
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            FeatureRow(
                badgeType = PetioBadgeType.VET,
                title = "Preventative Health",
                desc = "Stay on top of vaccinations, meds, and weight curves."
            )
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            FeatureRow(
                badgeType = PetioBadgeType.VACCINE,
                title = "Vet Health Summary",
                desc = "One-tap medical export ready for any clinic checkup."
            )
        }

        Spacer(modifier = Modifier.height(36.dp))

        Button(
            onClick = onAddFirstPet,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.textPrimary,
                contentColor = colors.surface
            )
        ) {
            Text(
                text = "Add Your Pet",
                style = PetioTheme.typography.headline,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
            onClick = onSignIn,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Already have an account? Sign In",
                style = PetioTheme.typography.callout,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FeatureRow(badgeType: PetioBadgeType, title: String, desc: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PetioIconBadge(type = badgeType, size = 36.dp, iconSize = 18)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                color = PetioTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = desc,
                style = PetioTheme.typography.caption.copy(fontSize = 12.sp),
                color = PetioTheme.colors.textSecondary
            )
        }
    }
}
