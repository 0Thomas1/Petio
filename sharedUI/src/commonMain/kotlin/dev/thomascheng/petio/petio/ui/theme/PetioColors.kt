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
            background = Color(0xFFFFF7ED),       // Warm Cream Peach
            surface = Color(0xFFFFFFFF),          // Pure Warm White
            cardBorder = Color(0xFFFED7AA),       // Soft Warm Bisque
            textPrimary = Color(0xFF1C1917),      // Deep Warm Espresso
            textSecondary = Color(0xFF78716C),    // Warm Stone Gray
            divider = Color(0xFFF5E6D3),          // Soft Bisque Divider
            primaryAmber = Color(0xFFF97316),     // Terracotta Brand
            activityGreen = Color(0xFF10B981),    // Meadow Sage Green
            nutritionAmber = Color(0xFFF59E0B),   // Warm Honey Amber
            careBlue = Color(0xFF3B82F6),         // Trust Medical Blue
            wellnessPurple = Color(0xFFA855F7),   // Soft Orchid
            alertRed = Color(0xFFEF4444),         // Soft Crimson
            isDark = false
        )

        fun dark(): PetioColors = PetioColors(
            background = Color(0xFF1C1917),       // Deep Warm Charcoal
            surface = Color(0xFF292524),          // Warm Slate Surface
            cardBorder = Color(0xFF44403C),       // Subtle Warm Border
            textPrimary = Color(0xFFF5F5F4),      // Warm White
            textSecondary = Color(0xFFA8A29E),    // Warm Sand Gray
            divider = Color(0xFF3D3835),          // Deep Warm Divider
            primaryAmber = Color(0xFFFB923C),     // Bright Terracotta
            activityGreen = Color(0xFF34D399),    // Luminous Sage
            nutritionAmber = Color(0xFFFBBF24),   // Luminous Honey
            careBlue = Color(0xFF60A5FA),         // Bright Sky Blue
            wellnessPurple = Color(0xFFC084FC),   // Luminous Orchid
            alertRed = Color(0xFFF87171),         // Luminous Crimson
            isDark = true
        )
    }
}
