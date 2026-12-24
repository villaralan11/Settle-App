package com.example

import com.example.data.TaskRepeat
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderSchedulerTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
        }.timeInMillis
    }

    @Test
    fun nonRepeating_returnsAnchorOnlyIfFuture() {
        val futureNow = utcMillis(2026, 1, 10, 8, 59)
        val future = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-01-10",
            dueTime = "09:00",
            repeat = TaskRepeat.NONE,
            nowMillis = futureNow,
            timeZone = utc
        )
        assertNotNull(future)
        assertEquals("2026-01-10", future?.date)
        assertEquals(utcMillis(2026, 1, 10, 9, 0), future?.triggerMillis)

        val exactNow = utcMillis(2026, 1, 10, 9, 0)
        assertNull(
            ReminderScheduler.computeNextOccurrence(
                dueDate = "2026-01-10",
                dueTime = "09:00",
                repeat = TaskRepeat.NONE,
                nowMillis = exactNow,
                timeZone = utc
            )
        )
    }

    @Test
    fun daily_keepsFutureAnchorAndAdvancesPastAnchorByWholeDays() {
        val beforeAnchor = utcMillis(2026, 5, 1, 7, 59)
        val anchor = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-05-01",
            dueTime = "08:00",
            repeat = TaskRepeat.DAILY,
            nowMillis = beforeAnchor,
            timeZone = utc
        )
        assertEquals("2026-05-01", anchor?.date)
        assertEquals(utcMillis(2026, 5, 1, 8, 0), anchor?.triggerMillis)

        val exactAnchor = utcMillis(2026, 5, 1, 8, 0)
        val nextDay = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-05-01",
            dueTime = "08:00",
            repeat = TaskRepeat.DAILY,
            nowMillis = exactAnchor,
            timeZone = utc
        )
        assertEquals("2026-05-02", nextDay?.date)
        assertEquals(utcMillis(2026, 5, 2, 8, 0), nextDay?.triggerMillis)

        val daysLater = utcMillis(2026, 5, 11, 8, 15)
        val afterMissed = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-05-01",
            dueTime = "08:00",
            repeat = TaskRepeat.DAILY,
            nowMillis = daysLater,
            timeZone = utc
        )
        assertEquals("2026-05-12", afterMissed?.date)
        assertEquals(utcMillis(2026, 5, 12, 8, 0), afterMissed?.triggerMillis)

        val beforeTodayTrigger = utcMillis(2026, 5, 11, 7, 59)
        val sameDayFuture = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-05-01",
            dueTime = "08:00",
            repeat = TaskRepeat.DAILY,
            nowMillis = beforeTodayTrigger,
            timeZone = utc
        )
        assertEquals("2026-05-11", sameDayFuture?.date)
        assertEquals(utcMillis(2026, 5, 11, 8, 0), sameDayFuture?.triggerMillis)
    }

    @Test
    fun daily_handlesMultiYearGapAccurately() {
        val now = utcMillis(2026, 12, 23, 18, 0)
        val next = ReminderScheduler.computeNextOccurrence(
            dueDate = "2020-01-01",
            dueTime = "09:30",
            repeat = TaskRepeat.DAILY,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals("2026-12-24", next?.date)
        assertEquals(utcMillis(2026, 12, 24, 9, 30), next?.triggerMillis)
    }

    @Test
    fun weekly_advancesBySevenDayMultiplesFromAnchor() {
        val exactAnchor = utcMillis(2026, 1, 5, 10, 0)
        val nextWeek = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-01-05",
            dueTime = "10:00",
            repeat = TaskRepeat.WEEKLY,
            nowMillis = exactAnchor,
            timeZone = utc
        )
        assertEquals("2026-01-12", nextWeek?.date)
        assertEquals(utcMillis(2026, 1, 12, 10, 0), nextWeek?.triggerMillis)

        val missedThreeWeeks = utcMillis(2026, 1, 27, 11, 0)
        val fourthWeek = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-01-05",
            dueTime = "10:00",
            repeat = TaskRepeat.WEEKLY,
            nowMillis = missedThreeWeeks,
            timeZone = utc
        )
        assertEquals("2026-02-02", fourthWeek?.date)
        assertEquals(utcMillis(2026, 2, 2, 10, 0), fourthWeek?.triggerMillis)
    }

    @Test
    fun weekly_crossesYearBoundaryProperly() {
        val now = utcMillis(2026, 12, 29, 9, 0)
        val next = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-12-22",
            dueTime = "09:00",
            repeat = TaskRepeat.WEEKLY,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals("2027-01-05", next?.date)
        assertEquals(utcMillis(2027, 1, 5, 9, 0), next?.triggerMillis)
    }

    @Test
    fun monthly_day31DoesNotDriftAfterFebruary() {
        assertEquals("2026-01-31", ReminderScheduler.computeOccurrenceDate("2026-01-31", TaskRepeat.MONTHLY, 0, utc))
        assertEquals("2026-02-28", ReminderScheduler.computeOccurrenceDate("2026-01-31", TaskRepeat.MONTHLY, 1, utc))
        assertEquals("2026-03-31", ReminderScheduler.computeOccurrenceDate("2026-01-31", TaskRepeat.MONTHLY, 2, utc))
        assertEquals("2026-04-30", ReminderScheduler.computeOccurrenceDate("2026-01-31", TaskRepeat.MONTHLY, 3, utc))
        assertEquals("2026-05-31", ReminderScheduler.computeOccurrenceDate("2026-01-31", TaskRepeat.MONTHLY, 4, utc))

        // Right before Feb 28 alarm fires
        val beforeFeb = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-01-31",
            dueTime = "09:00",
            repeat = TaskRepeat.MONTHLY,
            nowMillis = utcMillis(2026, 2, 28, 8, 59),
            timeZone = utc
        )
        assertEquals("2026-02-28", beforeFeb?.date)
        assertEquals(utcMillis(2026, 2, 28, 9, 0), beforeFeb?.triggerMillis)

        // When Feb 28 alarm fires, reschedule from original Jan 31 anchor -> Mar 31 (NOT Mar 28)
        val afterFeb = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-01-31",
            dueTime = "09:00",
            repeat = TaskRepeat.MONTHLY,
            nowMillis = utcMillis(2026, 2, 28, 9, 0),
            timeZone = utc
        )
        assertEquals("2026-03-31", afterFeb?.date)
        assertEquals(utcMillis(2026, 3, 31, 9, 0), afterFeb?.triggerMillis)

        // When app reopens in May after missing several months
        val reopenedInMay = ReminderScheduler.computeNextOccurrence(
            dueDate = "2026-01-31",
            dueTime = "09:00",
            repeat = TaskRepeat.MONTHLY,
            nowMillis = utcMillis(2026, 5, 10, 12, 0),
            timeZone = utc
        )
        assertEquals("2026-05-31", reopenedInMay?.date)
        assertEquals(utcMillis(2026, 5, 31, 9, 0), reopenedInMay?.triggerMillis)
    }

    @Test
    fun monthly_day31HandlesLeapYearAndYearRollover() {
        assertEquals("2024-02-29", ReminderScheduler.computeOccurrenceDate("2024-01-31", TaskRepeat.MONTHLY, 1, utc))
        assertEquals("2024-03-31", ReminderScheduler.computeOccurrenceDate("2024-01-31", TaskRepeat.MONTHLY, 2, utc))

        assertEquals("2027-01-31", ReminderScheduler.computeOccurrenceDate("2026-12-31", TaskRepeat.MONTHLY, 1, utc))
        assertEquals("2027-02-28", ReminderScheduler.computeOccurrenceDate("2026-12-31", TaskRepeat.MONTHLY, 2, utc))
        assertEquals("2027-03-31", ReminderScheduler.computeOccurrenceDate("2026-12-31", TaskRepeat.MONTHLY, 3, utc))
    }

    @Test
    fun invalidDatesAndTimesReturnNull() {
        assertNull(ReminderScheduler.computeTriggerMillis("2026-02-29", "09:00", utc))
        assertNull(ReminderScheduler.computeTriggerMillis("2026-04-31", "09:00", utc))
        assertNull(ReminderScheduler.computeTriggerMillis("2026-01-10", "24:00", utc))
        assertNull(ReminderScheduler.computeTriggerMillis("", "09:00", utc))
        assertNull(ReminderScheduler.computeNextOccurrence("2026-02-30", "09:00", TaskRepeat.MONTHLY, 0L, utc))
    }

    @Test
    fun nextOccurrenceDate_matchesSinglePeriodFromAnchor() {
        assertEquals("2026-05-02", ReminderScheduler.nextOccurrenceDate("2026-05-01", TaskRepeat.DAILY))
        assertEquals("2026-05-08", ReminderScheduler.nextOccurrenceDate("2026-05-01", TaskRepeat.WEEKLY))
        assertEquals("2026-02-28", ReminderScheduler.nextOccurrenceDate("2026-01-31", TaskRepeat.MONTHLY))
        assertNull(ReminderScheduler.nextOccurrenceDate("2026-05-01", TaskRepeat.NONE))
    }
}
