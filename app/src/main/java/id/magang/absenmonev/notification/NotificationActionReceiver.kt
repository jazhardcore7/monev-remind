package id.magang.absenmonev.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.magang.absenmonev.ServiceLocator
import id.magang.absenmonev.domain.CheckinSource

/** Tombol "Selesai" di notifikasi (F1.3). */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DONE) return
        val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_TEST, false)
        runAsync {
            if (isTest) {
                ServiceLocator.engine.stopTest()
            } else {
                ServiceLocator.checkins.checkIn(CheckinSource.NOTIFICATION_ACTION)
                ServiceLocator.engine.run()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "id.magang.absenmonev.action.DONE"
    }
}
