package id.magang.absenmonev.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.magang.absenmonev.ServiceLocator
import id.magang.absenmonev.domain.CheckinSource
import id.magang.absenmonev.domain.CheckinStatus
import id.magang.absenmonev.domain.TimeRules
import id.magang.absenmonev.domain.streakOf
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun MainScreen(onOpenHistory: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val policy = ServiceLocator.policy

    var today by remember { mutableStateOf(policy.today()) }
    LifecycleResumeEffect(Unit) {
        today = policy.today()
        onPauseOrDispose { }
    }

    val settings by ServiceLocator.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val todayLog by remember(today) { ServiceLocator.checkins.observeDay(today) }
        .collectAsStateWithLifecycle(initialValue = null)
    val history by remember { ServiceLocator.checkins.observeHistory() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val s = settings ?: return
    val isActive = policy.isActiveDay(today, s.activeDays)
    val checkinTime = todayLog
        ?.takeIf { it.status == CheckinStatus.CHECKED_IN.name }
        ?.checkinTime?.let { LocalTime.parse(it, TimeRules.TIME_FORMAT) }

    val (statusText, statusColor) = when {
        !isActive -> "Hari ini bukan hari aktif" to StatusGray
        checkinTime != null -> "Sudah check-in pukul %02d:%02d".format(checkinTime.hour, checkinTime.minute) to StatusGreen
        else -> "Belum check-in" to StatusRed
    }
    val streak = streakOf(history.map { CheckinStatus.valueOf(it.status) })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Absen Monev", style = MaterialTheme.typography.headlineMedium)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.12f)),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Status hari ini", style = MaterialTheme.typography.labelLarge)
                Text(
                    statusText,
                    color = statusColor,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        val urlSet = s.monevUrl.isNotBlank()
        Button(
            onClick = { openMonev(context, s.monevUrl) },
            enabled = urlSet,
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) { Text("Buka Website Monev", style = MaterialTheme.typography.titleMedium) }
        if (!urlSet) {
            Text("URL Monev belum diisi. Isi di Pengaturan.", color = StatusRed)
        }

        FilledTonalButton(
            onClick = {
                scope.launch {
                    ServiceLocator.checkins.checkIn(CheckinSource.BUTTON)
                    ServiceLocator.engine.run()
                }
            },
            enabled = isActive && checkinTime == null,
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) { Text("Selesai — Saya sudah absen", style = MaterialTheme.typography.titleMedium) }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Streak", style = MaterialTheme.typography.labelLarge)
                Text("$streak hari aktif berturut-turut", style = MaterialTheme.typography.titleLarge)
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onOpenHistory) { Text("Riwayat") }
            TextButton(onClick = onOpenSettings) { Text("Pengaturan") }
        }
        if (!PermissionStatus.notificationsAllowed(context)) {
            Text(
                "Notifikasi belum diizinkan — pengingat tidak akan muncul. Buka Pengaturan.",
                color = StatusRed,
            )
        }
    }
}

