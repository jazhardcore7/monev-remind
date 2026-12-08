package id.magang.absenmonev

import android.content.Context
import androidx.room.Room
import id.magang.absenmonev.data.AppDatabase
import id.magang.absenmonev.data.CheckinRepository
import id.magang.absenmonev.data.SettingsRepository
import id.magang.absenmonev.data.settingsDataStore
import id.magang.absenmonev.domain.ReminderPolicy
import id.magang.absenmonev.domain.TimeRules
import id.magang.absenmonev.notification.NotificationHelper
import id.magang.absenmonev.scheduling.AlarmScheduler
import id.magang.absenmonev.scheduling.ReminderEngine
import java.time.Clock

/** DI manual (§9 PRD). Diinisialisasi sekali di [MonevApp.onCreate]. */
object ServiceLocator {
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val clock: Clock = Clock.system(TimeRules.ZONE)

    val policy: ReminderPolicy by lazy { ReminderPolicy(clock) }

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "absen_monev.db").build()
    }

    val settings: SettingsRepository by lazy { SettingsRepository(appContext.settingsDataStore) }

    val checkins: CheckinRepository by lazy {
        CheckinRepository(database.checkinDao(), settings, policy)
    }

    val notifications: NotificationHelper by lazy { NotificationHelper(appContext) }

    val alarms: AlarmScheduler by lazy { AlarmScheduler(appContext) }

    val engine: ReminderEngine by lazy {
        ReminderEngine(settings, checkins, policy, notifications, alarms)
    }
}
