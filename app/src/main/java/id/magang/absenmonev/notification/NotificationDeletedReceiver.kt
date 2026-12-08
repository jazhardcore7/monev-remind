package id.magang.absenmonev.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.magang.absenmonev.ServiceLocator

/** deleteIntent: notifikasi di-swipe / "Hapus semua" → pasang ulang jika policy masih mengharuskan (F2.3). */
class NotificationDeletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DELETED) return
        val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_TEST, false)
        runAsync {
            if (isTest) ServiceLocator.engine.runTest(alert = false)
            else ServiceLocator.engine.run()
        }
    }

    companion object {
        const val ACTION_DELETED = "id.magang.absenmonev.action.NOTIFICATION_DELETED"
    }
}
