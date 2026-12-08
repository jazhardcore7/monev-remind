package id.magang.absenmonev.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Settings(
    val monevUrl: String,
    val activeDays: Set<DayOfWeek>,
    val onboardingDone: Boolean,
    val trackingSince: LocalDate?,
    val lastAlertSlot: LocalDateTime?,
    val testNotificationUntil: Instant?,
)

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<Settings> = dataStore.data.map { p ->
        Settings(
            monevUrl = p[MONEV_URL].orEmpty(),
            activeDays = p[ACTIVE_DAYS]?.mapNotNull { name ->
                DayOfWeek.entries.firstOrNull { it.name == name }
            }?.toSet() ?: DayOfWeek.entries.toSet(),
            onboardingDone = p[ONBOARDING_DONE] ?: false,
            trackingSince = p[TRACKING_SINCE]?.let(LocalDate::parse),
            lastAlertSlot = p[LAST_ALERT_SLOT]?.let(LocalDateTime::parse),
            testNotificationUntil = p[TEST_UNTIL]?.let(Instant::ofEpochMilli),
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setMonevUrl(url: String) = dataStore.edit { it[MONEV_URL] = url.trim() }

    suspend fun setActiveDays(days: Set<DayOfWeek>) =
        dataStore.edit { p -> p[ACTIVE_DAYS] = days.map { it.name }.toSet() }

    suspend fun setOnboardingDone() = dataStore.edit { it[ONBOARDING_DONE] = true }

    suspend fun ensureTrackingSince(date: LocalDate) = dataStore.edit {
        if (it[TRACKING_SINCE] == null) it[TRACKING_SINCE] = date.toString()
    }

    suspend fun setLastAlertSlot(slot: LocalDateTime) =
        dataStore.edit { it[LAST_ALERT_SLOT] = slot.toString() }

    suspend fun setTestNotificationUntil(until: Instant) =
        dataStore.edit { it[TEST_UNTIL] = until.toEpochMilli() }

    private companion object {
        val MONEV_URL = stringPreferencesKey("monev_url")
        val ACTIVE_DAYS = stringSetPreferencesKey("active_days")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val TRACKING_SINCE = stringPreferencesKey("tracking_since")
        val LAST_ALERT_SLOT = stringPreferencesKey("last_alert_slot")
        val TEST_UNTIL = longPreferencesKey("test_notification_until")
    }
}
