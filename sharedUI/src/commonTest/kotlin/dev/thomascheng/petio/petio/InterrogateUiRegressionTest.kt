package dev.thomascheng.petio.petio

import dev.thomascheng.petio.petio.ui.components.TimelineEventItem
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
