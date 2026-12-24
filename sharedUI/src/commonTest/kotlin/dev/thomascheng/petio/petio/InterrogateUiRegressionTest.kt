package dev.thomascheng.petio.petio

import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.VetVisit
import dev.thomascheng.petio.petio.domain.models.WeightLog
import dev.thomascheng.petio.petio.ui.components.TimelineEventItem
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InterrogateUiRegressionTest {

    @Test
    fun testBuildLoggedAtForSelectedDatePreservesCalendarDateInUtcPlus13() {
        val nzZone = TimeZone.of("Pacific/Auckland")
        val now = Instant.parse("2026-11-10T00:00:00Z")
        val loggedAt = buildLoggedAtForSelectedDate(
            date = "2026-11-08",
            timeZone = nzZone,
            now = now
        )
        val resolvedDate = Instant.parse(loggedAt).toLocalDateTime(nzZone).date.toString()
        assertEquals("2026-11-08", resolvedDate)
    }

    @Test
    fun testTimelineEventsSortChronologicallyByLoggedAtNotUuid() {
        val morning = TimelineEventItem(
            id = "zzzz-0001-morning",
            icon = "🍲",
            title = "Meal",
            time = "08:00",
            date = "2026-12-23",
            loggedAt = "2026-12-23T08:00:00Z",
            category = "meal"
        )
        val evening = TimelineEventItem(
            id = "0000-0002-evening",
            icon = "🦮",
            title = "Walk",
            time = "18:00",
            date = "2026-12-23",
            loggedAt = "2026-12-23T18:00:00Z",
            category = "activity"
        )
        val sorted = listOf(morning, evening).sortedByDescending { it.loggedAt }
        assertEquals(listOf("Walk", "Meal"), sorted.map { it.title })
    }

    @Test
    fun testComputeUrgentMedicationAlertPicksEarliestUntakenActiveMedAndClearsWhenTaken() {
        val futureMed = Medication(
            id = "m-future",
            petId = "pet-1",
            name = "FutureMed",
            dosage = "1 pill",
            frequency = "Daily",
            reminderTimes = listOf("07:00"),
            startDate = "2026-12-30",
            isActive = true
        )
        val eveningMed = Medication(
            id = "m-evening",
            petId = "pet-1",
            name = "EveningMed",
            dosage = "1 chew",
            frequency = "Daily",
            reminderTimes = listOf("20:00"),
            startDate = "2026-12-01",
            isActive = true
        )
        val morningMed = Medication(
            id = "m-morning",
            petId = "pet-1",
            name = "Apoquel",
            dosage = "16mg",
            frequency = "Daily",
            reminderTimes = listOf("08:30"),
            startDate = "2026-12-01",
            isActive = true
        )

        val activeToday = activeMedicationsForDate(
            medications = listOf(futureMed, eveningMed, morningMed),
            date = "2026-12-24"
        )
        assertEquals(listOf("m-evening", "m-morning"), activeToday.map { it.id })

        val firstAlert = computeUrgentMedicationAlert(activeToday, emptySet())
        assertEquals("m-morning", firstAlert?.medicationId)
        assertEquals("Apoquel Due", firstAlert?.title)
        assertEquals(2, firstAlert?.remainingDueCount)

        val secondAlert = computeUrgentMedicationAlert(activeToday, setOf("m-morning"))
        assertEquals("m-evening", secondAlert?.medicationId)
        assertEquals(1, secondAlert?.remainingDueCount)

        val cleared = computeUrgentMedicationAlert(activeToday, setOf("m-morning", "m-evening"))
        assertNull(cleared)
    }

    @Test
    fun testFilterWeightLogsByTimeframeFiltersAndSortsChronologically() {
        val now = Instant.parse("2026-12-24T12:00:00Z")
        val utc = TimeZone.UTC
        val old = WeightLog(id = "w1", petId = "p1", weight = 9.0, loggedAt = "2025-01-10T12:00:00Z")
        val halfYear = WeightLog(id = "w2", petId = "p1", weight = 10.0, loggedAt = "2026-08-01T12:00:00Z")
        val recent = WeightLog(id = "w3", petId = "p1", weight = 10.5, loggedAt = "2026-12-10T12:00:00Z")

        val all = listOf(recent, old, halfYear)
        assertEquals(listOf("w3"), filterWeightLogsByTimeframe(all, "1M", now, utc).map { it.id })
        assertEquals(listOf("w2", "w3"), filterWeightLogsByTimeframe(all, "6M", now, utc).map { it.id })
        assertEquals(listOf("w2", "w3"), filterWeightLogsByTimeframe(all, "1Y", now, utc).map { it.id })
        assertEquals(listOf("w1", "w2", "w3"), filterWeightLogsByTimeframe(all, "All", now, utc).map { it.id })
    }

    @Test
    fun testAnnualVetSpendCurrencyAndBoosterDateHelpers() {
        val visits = listOf(
            VetVisit(id = "v1", petId = "p1", visitDate = "2025-11-01", clinicName = "OldClinic", visitType = "Checkup", cost = 200.0),
            VetVisit(id = "v2", petId = "p1", visitDate = "2026-03-10", clinicName = "BayVet", visitType = "Checkup", cost = 120.50),
            VetVisit(id = "v3", petId = "p1", visitDate = "2026-09-15", clinicName = "BayVet", visitType = "Dental", cost = 45.25)
        )
        assertEquals(165.75, computeAnnualVetSpend(visits, 2026))
        assertEquals("$165.75", formatCurrency(165.75))
        assertEquals("$0.00", formatCurrency(0.0))
        assertEquals("2027-12-24", addOneYearToIsoDate("2026-12-24"))
        assertEquals("2025-02-28", addOneYearToIsoDate("2024-02-29"))
    }
}
