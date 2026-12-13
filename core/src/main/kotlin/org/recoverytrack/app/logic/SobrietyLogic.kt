package org.recoverytrack.app.logic

import java.util.Calendar
import java.util.TimeZone

data class Elapsed(val days: Long, val hours: Long, val minutes: Long)

data class Milestone(val id: String, val atMillis: Long, val label: String, val card: String)

object SobrietyLogic {
    private const val DAY_MS = 86_400_000L

    fun elapsed(startMillis: Long, nowMillis: Long): Elapsed {
        val ms = (nowMillis - startMillis).coerceAtLeast(0L)
        val days = ms / DAY_MS
        val hours = (ms % DAY_MS) / 3_600_000L
        val minutes = (ms % 3_600_000L) / 60_000L
        return Elapsed(days, hours, minutes)
    }

    fun counterText(elapsed: Elapsed): String {
        val dayWord = if (elapsed.days == 1L) "day" else "days"
        val hourWord = if (elapsed.hours == 1L) "hour" else "hours"
        val minuteWord = if (elapsed.minutes == 1L) "minute" else "minutes"
        return when {
            elapsed.days > 0L -> "${elapsed.days} $dayWord · ${elapsed.hours} $hourWord"
            elapsed.hours > 0L -> "${elapsed.hours} $hourWord · ${elapsed.minutes} $minuteWord"
            else -> "${elapsed.minutes} $minuteWord"
        }
    }

    fun milestoneSchedule(startMillis: Long, zone: TimeZone = TimeZone.getDefault()): List<Milestone> {
        val dayMarks = listOf(
            1 to ("h24" to "24 hours"),
            3 to ("d3" to "3 days"),
            7 to ("d7" to "7 days"),
            30 to ("d30" to "30 days"),
            60 to ("d60" to "60 days"),
            90 to ("d90" to "90 days"),
        ).map { (days, idLabel) ->
            val (id, label) = idLabel
            val card = if (days == 1) "1 day. You earned this sunrise." else "$label. You earned this sunrise."
            Milestone(id, startMillis + days * DAY_MS, label, card)
        }
        val sixMonthsAt = Calendar.getInstance(zone).apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, 6)
        }.timeInMillis
        val yearly = (1..40).map { years ->
            val at = Calendar.getInstance(zone).apply {
                timeInMillis = startMillis
                add(Calendar.YEAR, years)
            }.timeInMillis
            val id = if (years == 1) "y1" else "y$years"
            val label = if (years == 1) "1 year" else "$years years"
            Milestone(id, at, label, "$label. You earned this sunrise.")
        }
        return (dayMarks +
            Milestone("m6", sixMonthsAt, "6 months", "6 months. You earned this sunrise.") +
            yearly).sortedBy { it.atMillis }
    }

    fun reachedMilestones(startMillis: Long, nowMillis: Long, zone: TimeZone = TimeZone.getDefault()): List<Milestone> {
        return milestoneSchedule(startMillis, zone).filter { it.atMillis <= nowMillis }
    }

    fun nextMilestone(startMillis: Long, nowMillis: Long, zone: TimeZone = TimeZone.getDefault()): Milestone? {
        return milestoneSchedule(startMillis, zone).firstOrNull { it.atMillis > nowMillis }
    }

    fun localDateKey(millis: Long, zone: TimeZone = TimeZone.getDefault()): String {
        val calendar = Calendar.getInstance(zone)
        calendar.timeInMillis = millis
        return "%04d-%02d-%02d".format(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun previousDateKey(dateKey: String, zone: TimeZone = TimeZone.getDefault()): String {
        val parts = dateKey.split("-")
        val calendar = Calendar.getInstance(zone)
        calendar.set(Calendar.YEAR, parts[0].toInt())
        calendar.set(Calendar.MONTH, parts[1].toInt() - 1)
        calendar.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
        calendar.set(Calendar.HOUR_OF_DAY, 12)
        calendar.add(Calendar.DAY_OF_MONTH, -1)
        return localDateKey(calendar.timeInMillis, zone)
    }

    fun checkInOn(dateKeys: Set<String>, todayKey: String): Boolean = todayKey in dateKeys

    fun checkInStreak(dateKeys: Set<String>, todayKey: String, zone: TimeZone = TimeZone.getDefault()): Int {
        var cursor = if (todayKey in dateKeys) todayKey else previousDateKey(todayKey, zone)
        if (cursor !in dateKeys) return 0
        var count = 0
        while (cursor in dateKeys) {
            count += 1
            cursor = previousDateKey(cursor, zone)
        }
        return count
    }

    fun hello(nickname: String, hour: Int): String {
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Hello"
        }
        val name = nickname.trim()
        return if (name.isEmpty()) greeting else "$greeting, $name"
    }
}
