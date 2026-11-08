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

        // Verify canvas contrast
        assertEquals(Color(0xFFF2F2F7), lightColors.background)
        assertEquals(Color(0xFF000000), darkColors.background)

        // Verify surface contrast
        assertEquals(Color(0xFFFFFFFF), lightColors.surface)
        assertEquals(Color(0xFF1C1C1E), darkColors.surface)

        // Verify semantic ring tokens exist on both
        assertEquals(Color(0xFF30D158), lightColors.activityGreen)
        assertEquals(Color(0xFF30D158), darkColors.activityGreen)
        assertEquals(Color(0xFFFF9F0A), lightColors.nutritionAmber)
        assertEquals(Color(0xFFFF9F0A), darkColors.nutritionAmber)
        assertEquals(Color(0xFF0A84FF), lightColors.careBlue)
        assertEquals(Color(0xFF0A84FF), darkColors.careBlue)

        // Verify text contrast
        assertNotEquals(lightColors.textPrimary, darkColors.textPrimary)
    }
}
