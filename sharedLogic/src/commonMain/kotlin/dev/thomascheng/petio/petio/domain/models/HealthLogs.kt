package dev.thomascheng.petio.petio.domain.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WeightLog(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    val weight: Double,
    @SerialName("logged_at")
    val loggedAt: String,
    val notes: String? = null
)

@Serializable
data class Vaccination(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    val name: String,
    @SerialName("administered_date")
    val administeredDate: String,
    @SerialName("next_due_date")
    val nextDueDate: String? = null,
    @SerialName("clinic_name")
    val clinicName: String? = null,
    @SerialName("document_path")
    val documentPath: String? = null
)

@Serializable
data class Medication(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    val name: String,
    val dosage: String,
    val frequency: String,
    @SerialName("reminder_times")
    val reminderTimes: List<String>,
    @SerialName("start_date")
    val startDate: String,
    @SerialName("end_date")
    val endDate: String? = null,
    val instructions: String? = null,
    @SerialName("is_active")
    val isActive: Boolean = true
)

@Serializable
data class VetVisit(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("visit_date")
    val visitDate: String,
    @SerialName("clinic_name")
    val clinicName: String,
    val veterinarian: String? = null,
    @SerialName("visit_type")
    val visitType: String,
    val diagnosis: String? = null,
    val notes: String? = null,
    val cost: Double? = null,
    @SerialName("invoice_path")
    val invoicePath: String? = null,
    @SerialName("document_path")
    val documentPath: String? = null
)

@Serializable
data class MealLog(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("food_type")
    val foodType: String,
    @SerialName("portion_value")
    val portionValue: Double,
    @SerialName("portion_unit")
    val portionUnit: String,
    val appetite: String,
    @SerialName("logged_at")
    val loggedAt: String,
    val notes: String? = null
)

@Serializable
data class ActivityLog(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("activity_type")
    val activityType: String,
    @SerialName("duration_minutes")
    val durationMinutes: Int,
    @SerialName("logged_at")
    val loggedAt: String,
    val notes: String? = null
)

@Serializable
data class BathroomLog(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("elimination_type")
    val eliminationType: String,
    @SerialName("stool_score")
    val stoolScore: String? = null,
    @SerialName("has_abnormality")
    val hasAbnormality: Boolean = false,
    @SerialName("logged_at")
    val loggedAt: String,
    val notes: String? = null
)

@Serializable
data class MoodLog(
    val id: String,
    @SerialName("pet_id")
    val petId: String,
    @SerialName("energy_level")
    val energyLevel: String,
    val mood: String,
    @SerialName("logged_at")
    val loggedAt: String,
    val notes: String? = null
)
