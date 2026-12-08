package id.magang.absenmonev.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "checkin_log")
data class CheckinLog(
    /** yyyy-MM-dd (WIB) */
    @PrimaryKey @ColumnInfo(name = "date") val date: String,
    /** CHECKED_IN | MISSED */
    @ColumnInfo(name = "status") val status: String,
    /** HH:mm:ss */
    @ColumnInfo(name = "checkin_time") val checkinTime: String?,
    /** APP_OPEN | BUTTON | NOTIFICATION_ACTION */
    @ColumnInfo(name = "source") val source: String?,
)
