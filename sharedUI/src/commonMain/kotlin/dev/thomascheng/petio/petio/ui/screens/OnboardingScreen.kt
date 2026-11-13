package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                .size(100.dp)
                .clip(CircleShape)
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🐾", fontSize = 48.sp)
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
            text = "Your pet's preventative health, daily wellness rings, and medical reminders in one simple place.",
            style = PetioTheme.typography.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Key Value Props
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FeatureRow(emoji = "🎯", title = "Daily Wellness Rings", desc = "Track leashed walks, nutrition portions, and habits.")
            FeatureRow(emoji = "🩺", title = "Preventative Health", desc = "Stay on top of vaccinations, meds, and weight curves.")
            FeatureRow(emoji = "📋", title = "Vet Health Summary", desc = "One-tap medical export ready for any clinic checkup.")
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onAddFirstPet,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.activityGreen,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Add Your Pet",
                style = PetioTheme.typography.headline,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onSignIn,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Already have an account? Sign In",
                style = PetioTheme.typography.body,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FeatureRow(emoji: String, title: String, desc: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = emoji, fontSize = 22.sp, modifier = Modifier.padding(end = 12.dp))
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
