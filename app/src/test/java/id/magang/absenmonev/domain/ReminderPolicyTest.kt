package id.magang.absenmonev.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderPolicyTest {

    private val zone = TimeRules.ZONE
    private val allDays = DayOfWeek.entries.toSet()
    private val weekdays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)

    // 2026-12-08 = Selasa, 2026-12-11 = Jumat, 2026-12-12 = Sabtu, 2026-12-14 = Senin
    private val tuesday = LocalDate.of(2026, 12, 8)
    private val friday = LocalDate.of(2026, 12, 11)
    private val saturday = LocalDate.of(2026, 12, 12)
    private val monday = LocalDate.of(2026, 12, 14)

    private fun policyAt(
        date: LocalDate,
        h: Int, m: Int, s: Int = 0,
        countsFrom: LocalTime = TimeRules.CHECKIN_COUNTS_FROM,
    ): ReminderPolicy {
        val instant = ZonedDateTime.of(date, LocalTime.of(h, m, s), zone).toInstant()
        return ReminderPolicy(Clock.fixed(instant, zone), countsFrom)
    }

    private fun at(date: LocalDate, h: Int, m: Int, s: Int = 0) =
        ZonedDateTime.of(date, LocalTime.of(h, m, s), zone)

    private fun slot(date: LocalDate, h: Int) = LocalDateTime.of(date, LocalTime.of(h, 0))

    @Test
    fun sanityCheckDaysOfWeek() {
        assertEquals(TUESDAY, tuesday.dayOfWeek)
        assertEquals(FRIDAY, friday.dayOfWeek)
        assertEquals(SATURDAY, saturday.dayOfWeek)
        assertEquals(MONDAY, monday.dayOfWeek)
    }

    @Test
    fun at145959_hidden_nextAlarmAt1500() {
        val d = policyAt(tuesday, 14, 59, 59).evaluate(allDays, null)
        assertEquals(ReminderAction.ShouldHide, d.action)
        assertEquals(at(tuesday, 15, 0), d.nextAlarm)
        assertNull(d.missedDate)
    }

    @Test
    fun at150000_alerts() {
        val d = policyAt(tuesday, 15, 0, 0).evaluate(allDays, null)
        assertEquals(ReminderAction.ShouldAlert(slot(tuesday, 15)), d.action)
        assertEquals(at(tuesday, 18, 0), d.nextAlarm)
        assertNull(d.missedDate)
    }

    @Test
    fun at150000_alreadyAlerted_showsSilently() {
        val d = policyAt(tuesday, 15, 0, 30).evaluate(allDays, null, slot(tuesday, 15))
        assertEquals(ReminderAction.ShouldShow, d.action)
    }

    @Test
    fun afternoonOutsideAlertTimes_showsSilently() {
        val d = policyAt(tuesday, 16, 30).evaluate(allDays, null, slot(tuesday, 15))
        assertEquals(ReminderAction.ShouldShow, d.action)
        assertEquals(at(tuesday, 18, 0), d.nextAlarm)
    }

    @Test
    fun alertGraceEnds() {
        assertEquals(
            ReminderAction.ShouldAlert(slot(tuesday, 18)),
            policyAt(tuesday, 18, 14, 59).evaluate(allDays, null, slot(tuesday, 15)).action,
        )
        assertEquals(
            ReminderAction.ShouldShow,
            policyAt(tuesday, 18, 15, 0).evaluate(allDays, null, slot(tuesday, 15)).action,
        )
    }

    @Test
    fun reminderAlertsAt18_21_23() {
        val p18 = policyAt(tuesday, 18, 0).evaluate(allDays, null, slot(tuesday, 15))
        assertEquals(ReminderAction.ShouldAlert(slot(tuesday, 18)), p18.action)
        assertEquals(at(tuesday, 21, 0), p18.nextAlarm)

        val p21 = policyAt(tuesday, 21, 0).evaluate(allDays, null, slot(tuesday, 18))
        assertEquals(ReminderAction.ShouldAlert(slot(tuesday, 21)), p21.action)
        assertEquals(at(tuesday, 23, 0), p21.nextAlarm)

        val p23 = policyAt(tuesday, 23, 0).evaluate(allDays, null, slot(tuesday, 21))
        assertEquals(ReminderAction.ShouldAlert(slot(tuesday, 23)), p23.action)
        assertEquals(at(tuesday, 23, 59, 59), p23.nextAlarm)
    }

    @Test
    fun at235958_stillShown() {
        val d = policyAt(tuesday, 23, 59, 58).evaluate(allDays, null, slot(tuesday, 23))
        assertEquals(ReminderAction.ShouldShow, d.action)
        assertEquals(at(tuesday, 23, 59, 59), d.nextAlarm)
        assertNull(d.missedDate)
    }

    @Test
    fun at235959_hiddenAndMissed() {
        val d = policyAt(tuesday, 23, 59, 59).evaluate(allDays, null, slot(tuesday, 23))
        assertEquals(ReminderAction.ShouldHide, d.action)
        assertEquals(tuesday, d.missedDate)
        assertEquals(at(tuesday.plusDays(1), 15, 0), d.nextAlarm)
    }

    @Test
    fun at000000_newDay_hiddenAndNoMissed() {
        val d = policyAt(tuesday.plusDays(1), 0, 0, 0).evaluate(allDays, null, slot(tuesday, 23))
        assertEquals(ReminderAction.ShouldHide, d.action)
        assertNull(d.missedDate)
        assertEquals(at(tuesday.plusDays(1), 15, 0), d.nextAlarm)
    }

    @Test
    fun dayChange_previousDayAlertSlotDoesNotSilenceNextDay() {
        val d = policyAt(tuesday.plusDays(1), 15, 0).evaluate(allDays, null, slot(tuesday, 23))
        assertEquals(ReminderAction.ShouldAlert(slot(tuesday.plusDays(1), 15)), d.action)
    }

    @Test
    fun dayChange_fridayEnd_nextAlarmMondayForWeekdays() {
        val d = policyAt(friday, 23, 59, 59).evaluate(weekdays, null)
        assertEquals(ReminderAction.ShouldHide, d.action)
        assertEquals(friday, d.missedDate)
        assertEquals(at(monday, 15, 0), d.nextAlarm)
    }

    @Test
    fun inactiveDay_neverShownNorMissed() {
        val p = policyAt(saturday, 15, 0).evaluate(weekdays, null)
        assertEquals(ReminderAction.ShouldHide, p.action)
        assertEquals(at(monday, 15, 0), p.nextAlarm)

        val end = policyAt(saturday, 23, 59, 59).evaluate(weekdays, null)
        assertEquals(ReminderAction.ShouldHide, end.action)
        assertNull(end.missedDate)
    }

    @Test
    fun noActiveDays_noAlarm() {
        val d = policyAt(tuesday, 16, 0).evaluate(emptySet(), null)
        assertEquals(ReminderAction.ShouldHide, d.action)
        assertNull(d.nextAlarm)
    }

    @Test
    fun checkinBefore1500_noNotificationAllDay() {
        val checkin = LocalTime.of(9, 0)
        for ((h, m, s) in listOf(Triple(15, 0, 0), Triple(18, 0, 0), Triple(23, 0, 0))) {
            val d = policyAt(tuesday, h, m, s).evaluate(allDays, checkin)
            assertEquals(ReminderAction.ShouldHide, d.action)
            assertEquals(at(tuesday.plusDays(1), 15, 0), d.nextAlarm)
        }
        val end = policyAt(tuesday, 23, 59, 59).evaluate(allDays, checkin)
        assertNull(end.missedDate)
    }

    @Test
    fun checkinBefore1500_notCountedWhenRuleIs1500() {
        val p = policyAt(tuesday, 15, 0, countsFrom = LocalTime.of(15, 0))
        assertFalse(p.countsAsCheckin(LocalTime.of(9, 0)))
        assertTrue(p.countsAsCheckin(LocalTime.of(15, 0)))
        val d = p.evaluate(allDays, LocalTime.of(9, 0))
        assertEquals(ReminderAction.ShouldAlert(slot(tuesday, 15)), d.action)
    }

    @Test
    fun checkinDuringWindow_hidesImmediately() {
        val d = policyAt(tuesday, 16, 30, 1).evaluate(allDays, LocalTime.of(16, 30))
        assertEquals(ReminderAction.ShouldHide, d.action)
        assertNull(d.missedDate)
    }

    @Test
    fun clockInOtherZone_isConvertedToJakarta() {
        // 08:00 UTC = 15:00 WIB
        val instant = Instant.parse("2026-12-08T08:00:00Z")
        val policy = ReminderPolicy(Clock.fixed(instant, ZoneOffset.UTC))
        assertEquals(tuesday, policy.today())
        assertEquals(
            ReminderAction.ShouldAlert(slot(tuesday, 15)),
            policy.evaluate(allDays, null).action,
        )
    }

    @Test
    fun pastDaysToMarkMissed_skipsRecordedAndInactiveAndToday() {
        val policy = policyAt(monday, 10, 0)
        val missed = policy.pastDaysToMarkMissed(
            activeDays = weekdays,
            trackingSince = tuesday,
            recordedDates = setOf(tuesday, LocalDate.of(2026, 12, 10)),
        )
        assertEquals(listOf(LocalDate.of(2026, 12, 9), friday), missed)
    }

    @Test
    fun pastDaysToMarkMissed_cappedTo30Days() {
        val policy = policyAt(tuesday, 10, 0)
        val missed = policy.pastDaysToMarkMissed(allDays, tuesday.minusDays(100), emptySet())
        assertEquals(30, missed.size)
        assertEquals(tuesday.minusDays(30), missed.first())
        assertEquals(tuesday.minusDays(1), missed.last())
    }

    @Test
    fun testNotification_keptUntilExpiry() {
        val policy = policyAt(tuesday, 10, 0)
        val now = at(tuesday, 10, 0).toInstant()
        assertTrue(policy.keepTestNotification(now.plusSeconds(1)))
        assertFalse(policy.keepTestNotification(now))
    }

    @Test
    fun streakCountsLeadingCheckins() {
        val c = CheckinStatus.CHECKED_IN
        val x = CheckinStatus.MISSED
        assertEquals(0, streakOf(emptyList()))
        assertEquals(2, streakOf(listOf(c, c, x, c)))
        assertEquals(0, streakOf(listOf(x, c)))
    }
}
