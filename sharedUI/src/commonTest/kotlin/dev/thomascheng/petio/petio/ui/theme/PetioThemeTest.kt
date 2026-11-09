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

        // Verify warm canvas
        assertEquals(Color(0xFFFFF7ED), lightColors.background)
        assertEquals(Color(0xFF1C1917), darkColors.background)

        // Verify surface contrast
        assertEquals(Color(0xFFFFFFFF), lightColors.surface)
        assertEquals(Color(0xFF292524), darkColors.surface)

        // Verify semantic ring tokens exist
        assertEquals(Color(0xFF10B981), lightColors.activityGreen)
        assertEquals(Color(0xFFF59E0B), lightColors.nutritionAmber)
        assertEquals(Color(0xFF3B82F6), lightColors.careBlue)

        // Verify text contrast
        assertNotEquals(lightColors.textPrimary, darkColors.textPrimary)
    }
}
