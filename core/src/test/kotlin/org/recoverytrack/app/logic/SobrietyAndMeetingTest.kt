package org.recoverytrack.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class SobrietyAndMeetingTest {
    @Test
    fun counterTextUsesDaysThenHours() {
        val start = 0L
        val text = SobrietyLogic.counterText(SobrietyLogic.elapsed(start, 2 * 86_400_000L + 3 * 3_600_000L))
        assertEquals("2 days · 3 hours", text)
    }

    @Test
    fun milestonesIncludeTheSunriseMarks() {
        val zone = TimeZone.getTimeZone("UTC")
        val start = 1_700_000_000_000L
        val ids = SobrietyLogic.milestoneSchedule(start, zone).map { it.id }
        assertEquals(listOf("h24", "d3", "d7", "d30", "d60", "d90"), ids.take(6))
        assertTrue(ids.contains("m6"))
        assertTrue(ids.contains("y1"))
        assertTrue(ids.contains("y40"))
        val day = SobrietyLogic.milestoneSchedule(start, zone).first { it.id == "h24" }
        assertEquals(start + 86_400_000L, day.atMillis)
        assertEquals("1 day. You earned this sunrise.", day.card)
    }

    @Test
    fun streakCountsBackwardFromToday() {
        val zone = TimeZone.getTimeZone("UTC")
        val today = "2026-12-13"
        val dates = setOf("2026-12-11", "2026-12-12", "2026-12-13")
        assertTrue(SobrietyLogic.checkInOn(dates, today))
        assertEquals(3, SobrietyLogic.checkInStreak(dates, today, zone))
        assertEquals(2, SobrietyLogic.checkInStreak(setOf("2026-12-11", "2026-12-12"), today, zone))
        assertEquals(0, SobrietyLogic.checkInStreak(setOf("2026-12-01"), today, zone))
    }

    @Test
    fun isoRoundTrip() {
        val millis = 1_700_000_000_000L
        assertEquals(millis, TimeFormat.parseIso(TimeFormat.formatIso(millis)))
    }

    @Test
    fun meetingSearchUrlAndParse() {
        val url = MeetingLogic.searchUrl("Austin, TX", "aa", 1)
        assertTrue(url.startsWith("https://recoverytrack.org/api/meetings/search?"))
        assertTrue(url.contains("q=Austin%2C+TX") || url.contains("q=Austin%2C%20TX"))
        assertTrue(url.contains("fellowship=aa"))
        assertTrue(url.contains("day=1"))

        val parsed = MeetingLogic.parseMeetingSearch(
            """
            {
              "ok": true,
              "matches": [{"name":"Austin","state_name":"Texas","page_url":"https://recoverytrack.org/meetings/us/tx/austin"}],
              "location": {"title":"Meetings in Austin","page_url":"https://recoverytrack.org/meetings/us/tx/austin","attribution":"Confirm before you go."},
              "meetings": [{
                "name":"Sunrise Group",
                "fellowship_label":"AA",
                "day_name":"Sunday",
                "time_display":"7:00 PM",
                "venue":"Hall",
                "address":"1 Main",
                "city":"Austin",
                "state":"TX",
                "page_url":"https://recoverytrack.org/meetings/us/tx/austin"
              }],
              "attribution": "Confirm before you go."
            }
            """.trimIndent(),
        )
        assertEquals(1, parsed.meetings.size)
        assertEquals("Sunrise Group", parsed.meetings[0].name)
        assertEquals("AA", parsed.meetings[0].fellowship)
        assertEquals("Sunday · 7:00 PM", parsed.meetings[0].whenLabel)
        assertEquals("Austin", parsed.matches[0].name)
        assertTrue(MeetingLogic.isRecoveryTrackHttps(parsed.meetings[0].pageUrl))
        assertFalse(MeetingLogic.isRecoveryTrackHttps("https://example.com/meetings"))
    }
}
