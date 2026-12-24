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
    val primaryAmber: Color,
    val activityGreen: Color,
    val nutritionAmber: Color,
    val careBlue: Color,
    val wellnessPurple: Color,
    val alertRed: Color,
    val isDark: Boolean
) {
    companion object {
        fun light(): PetioColors = PetioColors(
            background = Color(0xFFF5F0E8),       // Warm Linen
            surface = Color(0xFFFFFDF9),          // Cream Paper
            cardBorder = Color(0xFFE5DDD0),       // Subtle Linen Hairline
            textPrimary = Color(0xFF1B3242),      // Heritage Deep Navy
            textSecondary = Color(0xFF69747C),    // Muted Slate
            divider = Color(0xFFE8E0D4),          // Soft Editorial Rule
            primaryAmber = Color(0xFFD9A043),     // Golden Ochre
            activityGreen = Color(0xFF2F6F5E),    // Eucalyptus Forest
            nutritionAmber = Color(0xFFC78D3B),   // Warm Ochre
            careBlue = Color(0xFF1B3242),         // Heritage Navy
            wellnessPurple = Color(0xFF6B5B8C),   // Muted Plum
            alertRed = Color(0xFFB91C1C),         // Editorial Crimson
            isDark = false
        )

        fun dark(): PetioColors = PetioColors(
            background = Color(0xFF141C24),       // Midnight Navy
            surface = Color(0xFF1D2833),          // Elevated Slate Navy
            cardBorder = Color(0xFF2D3C4B),       // Subtle Hairline
            textPrimary = Color(0xFFF5F0E8),      // Warm Linen Ink
            textSecondary = Color(0xFF9BA8B4),    // Cool Mist
            divider = Color(0xFF2A3846),          // Deep Rule
            primaryAmber = Color(0xFFE5B35C),     // Warm Gold
            activityGreen = Color(0xFF4EA88F),    // Luminous Eucalyptus
            nutritionAmber = Color(0xFFE5B35C),   // Luminous Ochre
            careBlue = Color(0xFF7BA3C9),         // Soft Heritage Blue
            wellnessPurple = Color(0xFFA594C8),   // Soft Plum
            alertRed = Color(0xFFF87171),         // Soft Crimson
            isDark = true
        )
    }
}
