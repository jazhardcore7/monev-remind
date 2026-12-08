package id.magang.absenmonev.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.magang.absenmonev.ServiceLocator
import id.magang.absenmonev.data.CheckinLog
import id.magang.absenmonev.domain.CheckinSource
import id.magang.absenmonev.domain.CheckinStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateLabel = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.forLanguageTag("id-ID"))

private fun sourceLabel(source: String?): String = when (source) {
    CheckinSource.APP_OPEN.name -> "Buka aplikasi"
    CheckinSource.BUTTON.name -> "Tombol Selesai"
    CheckinSource.NOTIFICATION_ACTION.name -> "Notifikasi"
    else -> "-"
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val history by remember { ServiceLocator.checkins.observeHistory() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        ScreenHeader("Riwayat 30 hari aktif", onBack)
        if (history.isEmpty()) {
            Text("Belum ada riwayat.", modifier = Modifier.padding(12.dp))
        }
        LazyColumn {
            items(history, key = { it.date }) { log ->
                HistoryRow(log)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun HistoryRow(log: CheckinLog) {
    val checkedIn = log.status == CheckinStatus.CHECKED_IN.name
    Row(Modifier.fillMaxWidth().padding(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                LocalDate.parse(log.date).format(dateLabel),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (checkedIn) {
                Text(
                    "Pukul ${log.checkinTime?.take(5) ?: "-"} · ${sourceLabel(log.source)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Text(
            if (checkedIn) "Check-in" else "Terlewat",
            color = if (checkedIn) StatusGreen else StatusRed,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}
