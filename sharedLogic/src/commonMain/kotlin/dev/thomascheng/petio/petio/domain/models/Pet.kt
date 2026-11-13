package dev.thomascheng.petio.petio.domain.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    val email: String,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("is_active")
    val isActive: Boolean = true,
    @SerialName("deactivated_at")
    val deactivatedAt: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class Pet(
    val id: String,
    @SerialName("owner_id")
    val ownerId: String,
    val name: String,
    val species: String,
    val breed: String? = null,
    @SerialName("birth_date")
    val birthDate: String? = null,
    val gender: String? = null,
    @SerialName("is_neutered")
    val isNeutered: Boolean = false,
    @SerialName("microchip_id")
    val microchipId: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("target_weight")
    val targetWeight: Double? = null,
    @SerialName("weight_unit")
    val weightUnit: String = "kg",
    @SerialName("activity_goal_mins")
    val activityGoalMins: Int = 45,
    @SerialName("daily_meals")
    val dailyMeals: Int = 2,
    @SerialName("is_active")
    val isActive: Boolean = true
)
