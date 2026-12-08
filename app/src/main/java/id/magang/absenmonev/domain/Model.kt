package id.magang.absenmonev.domain

enum class CheckinStatus { CHECKED_IN, MISSED }

enum class CheckinSource { APP_OPEN, BUTTON, NOTIFICATION_ACTION }

/** Jumlah hari aktif berturut-turut tanpa Terlewat; input diurutkan dari yang terbaru. */
fun streakOf(statusesNewestFirst: List<CheckinStatus>): Int =
    statusesNewestFirst.takeWhile { it == CheckinStatus.CHECKED_IN }.size
