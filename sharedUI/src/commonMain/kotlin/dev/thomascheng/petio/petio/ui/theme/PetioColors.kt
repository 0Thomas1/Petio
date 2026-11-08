package dev.thomascheng.petio.petio.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class PetioColors(
    val background: Color,
    val surface: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val activityGreen: Color,
    val nutritionAmber: Color,
    val careBlue: Color,
    val wellnessPurple: Color,
    val alertRed: Color,
    val isDark: Boolean
) {
    companion object {
        fun light(): PetioColors = PetioColors(
            background = Color(0xFFF2F2F7),
            surface = Color(0xFFFFFFFF),
            cardBorder = Color(0xFFE5E5EA),
            textPrimary = Color(0xFF1C1C1E),
            textSecondary = Color(0xFF8E8E93),
            divider = Color(0xFFC6C6C8),
            activityGreen = Color(0xFF30D158),
            nutritionAmber = Color(0xFFFF9F0A),
            careBlue = Color(0xFF0A84FF),
            wellnessPurple = Color(0xFFBF5AF2),
            alertRed = Color(0xFFFF453A),
            isDark = false
        )

        fun dark(): PetioColors = PetioColors(
            background = Color(0xFF000000),
            surface = Color(0xFF1C1C1E),
            cardBorder = Color(0xFF2C2C2E),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF98989D),
            divider = Color(0xFF38383A),
            activityGreen = Color(0xFF30D158),
            nutritionAmber = Color(0xFFFF9F0A),
            careBlue = Color(0xFF0A84FF),
            wellnessPurple = Color(0xFFBF5AF2),
            alertRed = Color(0xFFFF453A),
            isDark = true
        )
    }
}
