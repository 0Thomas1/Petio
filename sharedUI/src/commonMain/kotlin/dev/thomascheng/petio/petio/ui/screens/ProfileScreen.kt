package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun ProfileScreen(
    activePet: Pet?,
    isGuest: Boolean = true,
    userEmail: String? = null,
    onViewVetSummary: () -> Unit = {},
    onSignInOrCreateAccount: () -> Unit = {},
    onDeactivateAccount: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val colors = PetioTheme.colors
    var showDeactivateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Profile & Settings",
            style = PetioTheme.typography.largeTitle,
            color = colors.textPrimary
        )
        Text(
            text = "Manage your pet's bio, export records, and manage your account.",
            style = PetioTheme.typography.caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
        )

        // Pet Info Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = activePet?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                    Text(
                        text = initial,
                        fontFamily = FontFamily.Serif,
                        fontSize = 24.sp,
                        color = colors.surface,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = activePet?.name ?: "No Pet Selected",
                        style = PetioTheme.typography.title,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activePet?.species?.replaceFirstChar { it.uppercase() } ?: ""} • ${activePet?.breed ?: "Mixed Breed"}",
                        style = PetioTheme.typography.body.copy(fontSize = 14.sp),
                        color = colors.textSecondary
                    )
                    val targetW = activePet?.targetWeight ?: 0.0
                    Text(
                        text = "Target Weight: $targetW ${activePet?.weightUnit ?: "kg"}",
                        style = PetioTheme.typography.caption,
                        color = colors.primaryAmber
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Vet Export Card Action
        Button(
            onClick = onViewVetSummary,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.careBlue,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "📋 View & Export Vet Health Summary",
                style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Account & Cloud Sync",
            style = PetioTheme.typography.headline,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (isGuest) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "Back Up Your Pet's Records",
                    style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "You are in Guest Mode (stored locally on this device). Create a free account or sign in to sync across devices.",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onSignInOrCreateAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.textPrimary,
                        contentColor = colors.surface
                    )
                ) {
                    Text("Create Account / Sign In", fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "Signed in as $userEmail",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorder)
            ) {
                Text("Sign Out", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { showDeactivateDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.alertRed.copy(alpha = 0.12f),
                    contentColor = colors.alertRed
                )
            ) {
                Text("Deactivate Account (30-Day Recovery)", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text("Deactivate Account?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Your account will be deactivated immediately. In compliance with Apple App Store policies, you have a 30-day grace period to recover your data simply by signing back in. After 30 days, your account and pet records will be permanently erased.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeactivateDialog = false
                        onDeactivateAccount()
                    }
                ) {
                    Text("Deactivate", color = colors.alertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.surface
        )
    }
}
