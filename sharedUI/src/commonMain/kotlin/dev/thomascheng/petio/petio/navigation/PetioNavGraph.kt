package dev.thomascheng.petio.petio.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Auth : Screen

    @Serializable
    data object Home : Screen

    @Serializable
    data object Medical : Screen

    @Serializable
    data object Profile : Screen

    @Serializable
    data object AddPet : Screen

    @Serializable
    data class EditPet(val petId: String) : Screen

    @Serializable
    data object VetSummary : Screen
}
