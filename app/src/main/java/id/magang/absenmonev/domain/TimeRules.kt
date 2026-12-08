package id.magang.absenmonev.domain

import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TimeRules {
    val ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    /** Awal jendela aktif (inklusif). */
    val WINDOW_START: LocalTime = LocalTime.of(15, 0)

    /** Akhir jendela aktif: pada detik ini notifikasi dihapus dan hari dicatat Terlewat. */
    val WINDOW_END: LocalTime = LocalTime.of(23, 59, 59)

    /** Jam notifikasi bersuara/heads-up. 15:00 = kemunculan pertama, sisanya pengingat ulang (F2.5). */
    val ALERT_TIMES: List<LocalTime> = listOf(
        LocalTime.of(15, 0),
        LocalTime.of(18, 0),
        LocalTime.of(21, 0),
        LocalTime.of(23, 0),
    )

    /**
     * Rentang setelah jam alert yang masih dianggap "jam alert". Disamakan dengan periode
     * WorkManager cadangan, supaya alarm yang telat karena optimasi baterai tetap berbunyi.
     */
    val ALERT_GRACE: Duration = Duration.ofMinutes(15)

    /**
     * Check-in yang dilakukan pada atau setelah jam ini dihitung untuk hari itu (§6 PRD).
     * Ubah ke LocalTime.of(15, 0) jika hanya interaksi setelah 15:00 yang dihitung.
     */
    val CHECKIN_COUNTS_FROM: LocalTime = LocalTime.MIDNIGHT

    const val HISTORY_DAYS = 30

    val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
}
