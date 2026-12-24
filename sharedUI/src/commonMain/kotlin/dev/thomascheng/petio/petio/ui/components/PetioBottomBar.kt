package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.navigation.Screen
import dev.thomascheng.petio.petio.ui.designsystem.PetioIcon
import dev.thomascheng.petio.petio.ui.designsystem.PetioVectorIcon
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun PetioBottomBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.96f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorialTabItem(
                icon = PetioIcon.Wellness,
                label = "Wellness",
                selected = currentScreen is Screen.Home,
                onClick = { onNavigate(Screen.Home) },
                modifier = Modifier.weight(1f)
            )
            EditorialTabItem(
                icon = PetioIcon.Medical,
                label = "Medical",
                selected = currentScreen is Screen.Medical,
                onClick = { onNavigate(Screen.Medical) },
                modifier = Modifier.weight(1f)
            )
            EditorialTabItem(
                icon = PetioIcon.Profile,
                label = "Profile",
                selected = currentScreen is Screen.Profile,
                onClick = { onNavigate(Screen.Profile) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EditorialTabItem(
    icon: PetioIcon,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    val tint = if (selected) colors.textPrimary else colors.textSecondary.copy(alpha = 0.72f)

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) colors.primaryAmber else colors.surface.copy(alpha = 0f))
        )
        Spacer(modifier = Modifier.height(5.dp))
        PetioVectorIcon(
            icon = icon,
            tint = tint,
            size = 20.dp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = PetioTheme.typography.caption.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint
        )
    }
}
