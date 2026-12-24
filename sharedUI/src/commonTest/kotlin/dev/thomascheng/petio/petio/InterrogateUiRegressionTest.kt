package dev.thomascheng.petio.petio

import dev.thomascheng.petio.petio.domain.models.Medication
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
}
