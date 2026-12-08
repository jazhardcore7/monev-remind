package id.magang.absenmonev.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.magang.absenmonev.ServiceLocator

/** Dipicu AlarmManager pada 15:00, 18:00, 21:00, 23:00, 23:59:59. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync { ServiceLocator.engine.run() }
    }
}
