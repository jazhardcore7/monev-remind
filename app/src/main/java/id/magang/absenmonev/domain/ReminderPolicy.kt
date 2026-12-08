package id.magang.absenmonev.domain

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime

sealed interface ReminderAction {
    /** Notifikasi harus tidak ada. */
    data object ShouldHide : ReminderAction

    /** Notifikasi harus ada, dipasang tanpa suara. */
    data object ShouldShow : ReminderAction

    /** Notifikasi harus ada dan berbunyi/bergetar untuk [slot] ini. */
    data class ShouldAlert(val slot: LocalDateTime) : ReminderAction
}

data class ReminderDecision(
    val action: ReminderAction,
    /** Kapan alarm berikutnya harus berbunyi; null jika tidak ada hari aktif. */
    val nextAlarm: ZonedDateTime?,
    /** Tanggal yang harus dicatat MISSED sekarang, jika ada. */
    val missedDate: LocalDate?,
)

/**
 * Satu-satunya tempat keputusan tampil/sembunyi/bunyi. Tanpa efek samping:
 * hasil hanya bergantung pada [clock] dan argumen.
 */
class ReminderPolicy(
    private val clock: Clock,
    private val checkinCountsFrom: LocalTime = TimeRules.CHECKIN_COUNTS_FROM,
) {
    fun now(): ZonedDateTime = ZonedDateTime.now(clock).withZoneSameInstant(TimeRules.ZONE)

    fun today(): LocalDate = now().toLocalDate()

    fun isActiveDay(date: LocalDate, activeDays: Set<DayOfWeek>): Boolean =
        date.dayOfWeek in activeDays

    fun countsAsCheckin(time: LocalTime): Boolean = !time.isBefore(checkinCountsFrom)

    /**
     * @param checkinToday jam check-in hari ini (WIB), atau null jika belum ada.
     * @param lastAlertSlot slot alert terakhir yang sudah dibunyikan, agar tidak berbunyi dua kali.
     */
    fun evaluate(
        activeDays: Set<DayOfWeek>,
        checkinToday: LocalTime?,
        lastAlertSlot: LocalDateTime? = null,
    ): ReminderDecision {
        val now = now()
        val date = now.toLocalDate()
        val time = now.toLocalTime()
        val checkedIn = checkinToday != null && countsAsCheckin(checkinToday)
        val pending = isActiveDay(date, activeDays) && !checkedIn
        val inWindow = !time.isBefore(TimeRules.WINDOW_START) && time.isBefore(TimeRules.WINDOW_END)

        val action = when {
            !pending || !inWindow -> ReminderAction.ShouldHide
            else -> {
                val slot = currentAlertSlot(now.toLocalDateTime())
                if (slot != null && slot != lastAlertSlot) ReminderAction.ShouldAlert(slot)
                else ReminderAction.ShouldShow
            }
        }
        val missedDate = if (pending && !time.isBefore(TimeRules.WINDOW_END)) date else null
        return ReminderDecision(action, nextAlarm(now, activeDays, pending), missedDate)
    }

    /** Hari aktif sebelum hari ini (sejak [trackingSince], maks. 30 hari) yang belum punya catatan. */
    fun pastDaysToMarkMissed(
        activeDays: Set<DayOfWeek>,
        trackingSince: LocalDate,
        recordedDates: Set<LocalDate>,
    ): List<LocalDate> {
        val today = today()
        val start = maxOf(trackingSince, today.minusDays(TimeRules.HISTORY_DAYS.toLong()))
        return generateSequence(start) { it.plusDays(1) }
            .takeWhile { it.isBefore(today) }
            .filter { isActiveDay(it, activeDays) && it !in recordedDates }
            .toList()
    }

    /** Notifikasi uji (F6) tetap dipasang ulang selama belum lewat [until]. */
    fun keepTestNotification(until: Instant): Boolean = clock.instant().isBefore(until)

    private fun currentAlertSlot(now: LocalDateTime): LocalDateTime? =
        TimeRules.ALERT_TIMES
            .map { LocalDateTime.of(now.toLocalDate(), it) }
            .lastOrNull { !now.isBefore(it) && now.isBefore(it.plus(TimeRules.ALERT_GRACE)) }

    private fun nextAlarm(
        now: ZonedDateTime,
        activeDays: Set<DayOfWeek>,
        pendingToday: Boolean,
    ): ZonedDateTime? {
        val date = now.toLocalDate()
        if (pendingToday) {
            val points = TimeRules.ALERT_TIMES + TimeRules.WINDOW_END
            points.map { ZonedDateTime.of(date, it, TimeRules.ZONE) }
                .firstOrNull { it.isAfter(now) }
                ?.let { return it }
        }
        for (offset in 1L..7L) {
            val day = date.plusDays(offset)
            if (isActiveDay(day, activeDays)) {
                return ZonedDateTime.of(day, TimeRules.WINDOW_START, TimeRules.ZONE)
            }
        }
        return null
    }
}
