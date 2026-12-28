package com.example.alarm.scheduler

import com.example.alarm.data.model.Alarm
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class AlarmTimeCalculatorTest {

    private fun calendarOf(
        year: Int,
        month: Int, // 0-based (Calendar.JANUARY .. Calendar.DECEMBER)
        dayOfMonth: Int,
        hourOfDay: Int,
        minute: Int,
        second: Int = 0,
        millisecond: Int = 0
    ): Calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, dayOfMonth)
        set(Calendar.HOUR_OF_DAY, hourOfDay)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, second)
        set(Calendar.MILLISECOND, millisecond)
    }

    private fun assertCalendarEquals(
        expectedYear: Int,
        expectedMonth: Int,
        expectedDay: Int,
        expectedHour: Int,
        expectedMinute: Int,
        actualMillis: Long
    ) {
        val actual = Calendar.getInstance().apply { timeInMillis = actualMillis }
        assertEquals("year", expectedYear, actual.get(Calendar.YEAR))
        assertEquals("month", expectedMonth, actual.get(Calendar.MONTH))
        assertEquals("dayOfMonth", expectedDay, actual.get(Calendar.DAY_OF_MONTH))
        assertEquals("hourOfDay", expectedHour, actual.get(Calendar.HOUR_OF_DAY))
        assertEquals("minute", expectedMinute, actual.get(Calendar.MINUTE))
        assertEquals("second", 0, actual.get(Calendar.SECOND))
        assertEquals("millisecond", 0, actual.get(Calendar.MILLISECOND))
    }

    // --- isoDayToCalendarDay ---

    @Test
    fun isoDayToCalendarDay_mapsAllIsoDaysCorrectly() {
        assertEquals(Calendar.MONDAY, AlarmTimeCalculator.isoDayToCalendarDay(1))
        assertEquals(Calendar.TUESDAY, AlarmTimeCalculator.isoDayToCalendarDay(2))
        assertEquals(Calendar.WEDNESDAY, AlarmTimeCalculator.isoDayToCalendarDay(3))
        assertEquals(Calendar.THURSDAY, AlarmTimeCalculator.isoDayToCalendarDay(4))
        assertEquals(Calendar.FRIDAY, AlarmTimeCalculator.isoDayToCalendarDay(5))
        assertEquals(Calendar.SATURDAY, AlarmTimeCalculator.isoDayToCalendarDay(6))
        assertEquals(Calendar.SUNDAY, AlarmTimeCalculator.isoDayToCalendarDay(7))
    }

    @Test
    fun isoDayToCalendarDay_invalidDayFallsBackToMonday() {
        assertEquals(Calendar.MONDAY, AlarmTimeCalculator.isoDayToCalendarDay(0))
        assertEquals(Calendar.MONDAY, AlarmTimeCalculator.isoDayToCalendarDay(8))
        assertEquals(Calendar.MONDAY, AlarmTimeCalculator.isoDayToCalendarDay(-1))
    }

    // --- calculateNextTriggerTime (one-time alarms) ---

    @Test
    fun calculateNextTriggerTime_oneTimeLaterToday_returnsToday() {
        // Wednesday, Jan 14, 2026 at 06:30:45.500
        val now = calendarOf(2026, Calendar.JANUARY, 14, 6, 30, 45, 500).timeInMillis
        val alarm = Alarm(hour = 7, minute = 15)

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2026, Calendar.JANUARY, 14, 7, 15, trigger)
    }

    @Test
    fun calculateNextTriggerTime_oneTimeEarlierToday_returnsTomorrow() {
        // Wednesday, Jan 14, 2026 at 08:00:00.000
        val now = calendarOf(2026, Calendar.JANUARY, 14, 8, 0).timeInMillis
        val alarm = Alarm(hour = 7, minute = 30)

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2026, Calendar.JANUARY, 15, 7, 30, trigger)
    }

    @Test
    fun calculateNextTriggerTime_oneTimeExactSameMinute_returnsTomorrow() {
        val now = calendarOf(2026, Calendar.JANUARY, 14, 7, 0, 0, 0).timeInMillis
        val alarm = Alarm(hour = 7, minute = 0)

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2026, Calendar.JANUARY, 15, 7, 0, trigger)
    }

    @Test
    fun calculateNextTriggerTime_oneTimeSameMinuteWithSeconds_returnsTomorrow() {
        val now = calendarOf(2026, Calendar.JANUARY, 14, 7, 0, 12, 345).timeInMillis
        val alarm = Alarm(hour = 7, minute = 0)

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2026, Calendar.JANUARY, 15, 7, 0, trigger)
    }

    @Test
    fun calculateNextTriggerTime_oneTimeCrossesMonthBoundary_returnsNextMonth() {
        // Saturday, Jan 31, 2026 at 23:30:00
        val now = calendarOf(2026, Calendar.JANUARY, 31, 23, 30).timeInMillis
        val alarm = Alarm(hour = 6, minute = 0)

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2026, Calendar.FEBRUARY, 1, 6, 0, trigger)
    }

    @Test
    fun calculateNextTriggerTime_oneTimeCrossesYearBoundary_returnsNextYear() {
        // Thursday, Dec 31, 2026 at 23:30:00
        val now = calendarOf(2026, Calendar.DECEMBER, 31, 23, 30).timeInMillis
        val alarm = Alarm(hour = 6, minute = 0)

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2027, Calendar.JANUARY, 1, 6, 0, trigger)
    }

    // --- calculateNextTriggerTime (repeating alarms) ---

    @Test
    fun calculateNextTriggerTime_repeatingTodayLater_returnsToday() {
        // Wednesday, Jan 14, 2026 (ISO day 3) at 06:00
        val now = calendarOf(2026, Calendar.JANUARY, 14, 6, 0).timeInMillis
        val alarm = Alarm(hour = 7, minute = 0, daysOfWeek = setOf(1, 3, 5))

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        assertCalendarEquals(2026, Calendar.JANUARY, 14, 7, 0, trigger)
    }

    @Test
    fun calculateNextTriggerTime_repeatingTodayPassed_returnsNextSelectedDay() {
        // Wednesday, Jan 14, 2026 (ISO day 3) at 09:00
        val now = calendarOf(2026, Calendar.JANUARY, 14, 9, 0).timeInMillis
        val alarm = Alarm(hour = 7, minute = 0, daysOfWeek = setOf(1, 3, 5))

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        // Next selected day is Friday, Jan 16, 2026 (ISO day 5)
        assertCalendarEquals(2026, Calendar.JANUARY, 16, 7, 0, trigger)
    }

    @Test
    fun calculateNextTriggerTime_repeatingSingleDayPassed_returnsNextWeek() {
        // Wednesday, Jan 14, 2026 (ISO day 3) at 07:00:01
        val now = calendarOf(2026, Calendar.JANUARY, 14, 7, 0, 1).timeInMillis
        val alarm = Alarm(hour = 7, minute = 0, daysOfWeek = setOf(3))

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        // Next Wednesday, Jan 21, 2026
        assertCalendarEquals(2026, Calendar.JANUARY, 21, 7, 0, trigger)
    }

    @Test
    fun calculateNextTriggerTime_repeatingWrapsFromSundayToMonday() {
        // Sunday, Jan 18, 2026 (ISO day 7) at 10:00
        val now = calendarOf(2026, Calendar.JANUARY, 18, 10, 0).timeInMillis
        val alarm = Alarm(hour = 7, minute = 30, daysOfWeek = setOf(1, 2, 3, 4, 5))

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        // Monday, Jan 19, 2026
        assertCalendarEquals(2026, Calendar.JANUARY, 19, 7, 30, trigger)
    }

    @Test
    fun calculateNextTriggerTime_repeatingWeekendsFromFriday_returnsSaturday() {
        // Friday, Jan 16, 2026 (ISO day 5) at 22:00
        val now = calendarOf(2026, Calendar.JANUARY, 16, 22, 0).timeInMillis
        val alarm = Alarm(hour = 9, minute = 0, daysOfWeek = setOf(6, 7))

        val trigger = AlarmTimeCalculator.calculateNextTriggerTime(alarm, now)

        // Saturday, Jan 17, 2026
        assertCalendarEquals(2026, Calendar.JANUARY, 17, 9, 0, trigger)
    }

    // --- getTimeUntilTriggerFormatted ---

    @Test
    fun getTimeUntilTriggerFormatted_nowOrPast_returnsNowMessage() {
        val now = 1_000_000L
        assertEquals("Alarm is set for now", AlarmTimeCalculator.getTimeUntilTriggerFormatted(now, now))
        assertEquals("Alarm is set for now", AlarmTimeCalculator.getTimeUntilTriggerFormatted(now - 5_000L, now))
    }

    @Test
    fun getTimeUntilTriggerFormatted_lessThanOneMinute_returnsZeroMinutes() {
        val now = 1_000_000L
        val trigger = now + TimeUnit.SECONDS.toMillis(30)

        assertEquals("Alarm in 0 m", AlarmTimeCalculator.getTimeUntilTriggerFormatted(trigger, now))
    }

    @Test
    fun getTimeUntilTriggerFormatted_minutesOnly_formatsMinutes() {
        val now = 1_000_000L
        val trigger = now + TimeUnit.MINUTES.toMillis(45)

        assertEquals("Alarm in 45 m", AlarmTimeCalculator.getTimeUntilTriggerFormatted(trigger, now))
    }

    @Test
    fun getTimeUntilTriggerFormatted_hoursAndMinutes_formatsHoursAndMinutes() {
        val now = 1_000_000L
        val trigger = now + TimeUnit.HOURS.toMillis(8) + TimeUnit.MINUTES.toMillis(15)

        assertEquals("Alarm in 8 h 15 m", AlarmTimeCalculator.getTimeUntilTriggerFormatted(trigger, now))
    }

    @Test
    fun getTimeUntilTriggerFormatted_daysHoursAndMinutes_formatsAllUnits() {
        val now = 1_000_000L
        val trigger = now +
            TimeUnit.DAYS.toMillis(1) +
            TimeUnit.HOURS.toMillis(2) +
            TimeUnit.MINUTES.toMillis(30)

        assertEquals("Alarm in 1 d 2 h 30 m", AlarmTimeCalculator.getTimeUntilTriggerFormatted(trigger, now))
    }
}
