package id.magang.absenmonev.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CheckinLog::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun checkinDao(): CheckinDao
}
