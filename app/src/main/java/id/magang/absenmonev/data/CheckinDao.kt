package id.magang.absenmonev.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckinDao {
    @Query("SELECT * FROM checkin_log WHERE date = :date")
    suspend fun get(date: String): CheckinLog?

    @Query("SELECT * FROM checkin_log WHERE date = :date")
    fun observe(date: String): Flow<CheckinLog?>

    @Query("SELECT * FROM checkin_log ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CheckinLog>>

    @Query("SELECT date FROM checkin_log WHERE date >= :from")
    suspend fun datesSince(from: String): List<String>

    /** Catatan yang sudah ada untuk tanggal itu tidak ditimpa. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(log: CheckinLog): Long
}
