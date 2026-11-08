package dev.thomascheng.petio.petio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalPetioColors = staticCompositionLocalOf { PetioColors.light() }
val LocalPetioTypography = staticCompositionLocalOf { PetioTypography() }

object PetioTheme {
    val colors: PetioColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPetioColors.current

    val typography: PetioTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPetioTypography.current
}

@Composable
fun PetioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val petioColors = if (darkTheme) PetioColors.dark() else PetioColors.light()
    val petioTypography = PetioTypography()

    val materialColors = if (darkTheme) {
        darkColorScheme(
            background = petioColors.background,
            surface = petioColors.surface,
            primary = petioColors.activityGreen,
            onBackground = petioColors.textPrimary,
            onSurface = petioColors.textPrimary
        )
    } else {
        lightColorScheme(
            background = petioColors.background,
            surface = petioColors.surface,
            primary = petioColors.activityGreen,
            onBackground = petioColors.textPrimary,
            onSurface = petioColors.textPrimary
        )
    }

    CompositionLocalProvider(
        LocalPetioColors provides petioColors,
        LocalPetioTypography provides petioTypography
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}
