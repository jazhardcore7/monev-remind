package id.magang.absenmonev

import android.app.Application
import id.magang.absenmonev.scheduling.ReminderWorker

class MonevApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
        ServiceLocator.notifications.ensureChannel()
        ReminderWorker.enqueue(this)
    }
}
