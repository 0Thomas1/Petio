package dev.thomascheng.petio.petio.export

import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.domain.models.WeightLog
import kotlin.test.Test
import kotlin.test.assertTrue

class VetSummaryFormatterTest {

    @Test
    fun testVetSummaryIncludesPetNameAndVaccines() {
        val pet = Pet(
            id = "p-1",
            ownerId = "u-1",
            name = "Max",
            species = "dog",
            breed = "Golden Retriever",
            targetWeight = 30.0
        )
        val weights = listOf(
            WeightLog("w-1", "p-1", 29.5, "2026-11-01T00:00:00Z")
        )
        val vaccines = listOf(
            Vaccination("v-1", "p-1", "Rabies", "2025-05-10", "2028-05-10")
        )
        val medications = listOf(
            Medication("m-1", "p-1", "Heartgard", "1 chewable", "Monthly", listOf("09:00"), "2026-01-01")
        )

        val summary = VetSummaryFormatter.format(pet, weights, vaccines, medications)
        assertTrue(summary.contains("PET HEALTH SUMMARY: Max"))
        assertTrue(summary.contains("Species: dog"))
        assertTrue(summary.contains("Vaccinations:"))
        assertTrue(summary.contains("Rabies"))
        assertTrue(summary.contains("Active Medications:"))
        assertTrue(summary.contains("Heartgard"))
    }
}
