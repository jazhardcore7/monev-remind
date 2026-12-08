package id.magang.absenmonev.data

import id.magang.absenmonev.domain.CheckinSource
import id.magang.absenmonev.domain.CheckinStatus
import id.magang.absenmonev.domain.ReminderPolicy
import id.magang.absenmonev.domain.TimeRules
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

class CheckinRepository(
    private val dao: CheckinDao,
    private val settings: SettingsRepository,
    private val policy: ReminderPolicy,
) {
    fun observeDay(date: LocalDate): Flow<CheckinLog?> = dao.observe(date.format(TimeRules.DATE_FORMAT))

    fun observeHistory(): Flow<List<CheckinLog>> = dao.observeRecent(TimeRules.HISTORY_DAYS)

    /** Jam check-in pada [date], atau null jika belum check-in / Terlewat. */
    suspend fun checkinTimeOn(date: LocalDate): LocalTime? {
        val log = dao.get(date.format(TimeRules.DATE_FORMAT)) ?: return null
        if (log.status != CheckinStatus.CHECKED_IN.name) return null
        return log.checkinTime?.let { LocalTime.parse(it, TimeRules.TIME_FORMAT) }
    }

    /** Mencatat check-in hari ini (F1). Mengembalikan false jika hari ini bukan hari aktif. */
    suspend fun checkIn(source: CheckinSource): Boolean {
        val now = policy.now()
        val current = settings.current()
        if (!policy.isActiveDay(now.toLocalDate(), current.activeDays)) return false
        if (!policy.countsAsCheckin(now.toLocalTime())) return false
        dao.insertIgnore(
            CheckinLog(
                date = now.toLocalDate().format(TimeRules.DATE_FORMAT),
                status = CheckinStatus.CHECKED_IN.name,
                checkinTime = now.toLocalTime().format(TimeRules.TIME_FORMAT),
                source = source.name,
            )
        )
        return true
    }

    suspend fun markMissed(date: LocalDate) {
        dao.insertIgnore(
            CheckinLog(
                date = date.format(TimeRules.DATE_FORMAT),
                status = CheckinStatus.MISSED.name,
                checkinTime = null,
                source = null,
            )
        )
    }

    suspend fun recordedDatesSince(from: LocalDate): Set<LocalDate> =
        dao.datesSince(from.format(TimeRules.DATE_FORMAT)).map(LocalDate::parse).toSet()
}
