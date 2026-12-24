package dev.thomascheng.petio.petio.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PetioThemeTest {

    @Test
    fun testLightAndDarkColorsTokens() {
        val lightColors = PetioColors.light()
        val darkColors = PetioColors.dark()

        // Verify warm linen / midnight navy editorial canvas
        assertEquals(Color(0xFFF5F0E8), lightColors.background)
        assertEquals(Color(0xFF141C24), darkColors.background)

        // Verify surface contrast
        assertEquals(Color(0xFFFFFDF9), lightColors.surface)
        assertEquals(Color(0xFF1D2833), darkColors.surface)

        // Verify semantic ring tokens exist
        assertEquals(Color(0xFF2F6F5E), lightColors.activityGreen)
        assertEquals(Color(0xFFC78D3B), lightColors.nutritionAmber)
        assertEquals(Color(0xFF1B3242), lightColors.careBlue)

        // Verify text contrast
        assertNotEquals(lightColors.textPrimary, darkColors.textPrimary)
    }
}
