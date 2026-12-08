package id.magang.absenmonev.scheduling

import id.magang.absenmonev.data.CheckinRepository
import id.magang.absenmonev.data.SettingsRepository
import id.magang.absenmonev.domain.ReminderAction
import id.magang.absenmonev.domain.ReminderPolicy
import id.magang.absenmonev.notification.NotificationHelper
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration

/**
 * Pelaksana keputusan [ReminderPolicy]. Tidak mengambil keputusan sendiri:
 * membaca state, meminta keputusan, lalu menjalankannya.
 */
class ReminderEngine(
    private val settings: SettingsRepository,
    private val checkins: CheckinRepository,
    private val policy: ReminderPolicy,
    private val notifications: NotificationHelper,
    private val alarms: AlarmScheduler,
) {
    private val mutex = Mutex()

    suspend fun run() = mutex.withLock {
        val today = policy.today()
        settings.ensureTrackingSince(today)
        val s = settings.current()

        val since = s.trackingSince ?: today
        policy.pastDaysToMarkMissed(s.activeDays, since, checkins.recordedDatesSince(since))
            .forEach { checkins.markMissed(it) }

        val decision = policy.evaluate(s.activeDays, checkins.checkinTimeOn(today), s.lastAlertSlot)
        decision.missedDate?.let { checkins.markMissed(it) }

        when (val action = decision.action) {
            ReminderAction.ShouldHide -> notifications.cancelReminder()
            ReminderAction.ShouldShow -> notifications.showReminder(alert = false, monevUrl = s.monevUrl)
            is ReminderAction.ShouldAlert -> {
                notifications.showReminder(alert = true, monevUrl = s.monevUrl)
                settings.setLastAlertSlot(action.slot)
            }
        }
        alarms.schedule(decision.nextAlarm)
    }

    /** Tombol "Uji notifikasi" (F6): notifikasi persisten selama 1 menit. */
    suspend fun startTest() {
        settings.setTestNotificationUntil(policy.now().toInstant().plus(TEST_DURATION))
        runTest(alert = true)
    }

    suspend fun runTest(alert: Boolean) {
        val s = settings.current()
        val until = s.testNotificationUntil ?: return
        if (policy.keepTestNotification(until)) {
            val remaining = Duration.between(policy.now().toInstant(), until).toMillis()
            notifications.showTest(alert, s.monevUrl, remaining)
        } else {
            notifications.cancelTest()
        }
    }

    suspend fun stopTest() {
        settings.setTestNotificationUntil(policy.now().toInstant())
        notifications.cancelTest()
    }

    private companion object {
        val TEST_DURATION: Duration = Duration.ofMinutes(1)
    }
}
