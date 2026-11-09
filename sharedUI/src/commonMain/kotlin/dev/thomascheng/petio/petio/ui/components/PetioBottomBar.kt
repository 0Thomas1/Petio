package dev.thomascheng.petio.petio.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.navigation.Screen
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@Composable
fun PetioBottomBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors

    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .border(1.dp, colors.divider, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        NavigationBarItem(
            selected = currentScreen is Screen.Home,
            onClick = { onNavigate(Screen.Home) },
            icon = {
                Text(
                    text = "🐾",
                    fontSize = 20.sp
                )
            },
            label = {
                Text(
                    text = "Wellness",
                    style = PetioTheme.typography.caption.copy(
                        fontWeight = if (currentScreen is Screen.Home) FontWeight.Bold else FontWeight.Medium
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = colors.primaryAmber,
                selectedTextColor = colors.primaryAmber,
                indicatorColor = colors.primaryAmber.copy(alpha = 0.15f),
                unselectedIconColor = colors.textSecondary,
                unselectedTextColor = colors.textSecondary
            )
        )
        NavigationBarItem(
            selected = currentScreen is Screen.Medical,
            onClick = { onNavigate(Screen.Medical) },
            icon = {
                Text(
                    text = "🩺",
                    fontSize = 20.sp
                )
            },
            label = {
                Text(
                    text = "Medical",
                    style = PetioTheme.typography.caption.copy(
                        fontWeight = if (currentScreen is Screen.Medical) FontWeight.Bold else FontWeight.Medium
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = colors.careBlue,
                selectedTextColor = colors.careBlue,
                indicatorColor = colors.careBlue.copy(alpha = 0.15f),
                unselectedIconColor = colors.textSecondary,
                unselectedTextColor = colors.textSecondary
            )
        )
        NavigationBarItem(
            selected = currentScreen is Screen.Profile,
            onClick = { onNavigate(Screen.Profile) },
            icon = {
                Text(
                    text = "👤",
                    fontSize = 20.sp
                )
            },
            label = {
                Text(
                    text = "Profile",
                    style = PetioTheme.typography.caption.copy(
                        fontWeight = if (currentScreen is Screen.Profile) FontWeight.Bold else FontWeight.Medium
                    )
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = colors.primaryAmber,
                selectedTextColor = colors.primaryAmber,
                indicatorColor = colors.primaryAmber.copy(alpha = 0.15f),
                unselectedIconColor = colors.textSecondary,
                unselectedTextColor = colors.textSecondary
            )
        )
    }
}
