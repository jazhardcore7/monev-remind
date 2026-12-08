package id.magang.absenmonev.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import id.magang.absenmonev.ServiceLocator
import kotlinx.coroutines.launch
import java.time.DayOfWeek

val DAY_LABELS: Map<DayOfWeek, String> = mapOf(
    DayOfWeek.MONDAY to "Senin",
    DayOfWeek.TUESDAY to "Selasa",
    DayOfWeek.WEDNESDAY to "Rabu",
    DayOfWeek.THURSDAY to "Kamis",
    DayOfWeek.FRIDAY to "Jumat",
    DayOfWeek.SATURDAY to "Sabtu",
    DayOfWeek.SUNDAY to "Minggu",
)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by ServiceLocator.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val permissions = rememberPermissionController()
    val s = settings ?: return

    var urlInput by rememberSaveable { mutableStateOf(s.monevUrl) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Pengaturan", onBack)

        Text("URL Monev", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text("Alamat website Monev") },
            placeholder = { Text("https://…") },
            singleLine = true,
            isError = urlInput.isNotBlank() && !isValidMonevUrl(urlInput),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        if (s.monevUrl.isBlank()) Text("URL Monev belum diisi.", color = StatusRed)
        Button(
            onClick = {
                scope.launch {
                    ServiceLocator.settings.setMonevUrl(urlInput)
                    Toast.makeText(context, "URL disimpan", Toast.LENGTH_SHORT).show()
                }
            },
            enabled = isValidMonevUrl(urlInput) && urlInput.trim() != s.monevUrl,
        ) { Text("Simpan URL") }

        HorizontalDivider()
        Text("Hari aktif", style = MaterialTheme.typography.titleMedium)
        DAY_LABELS.forEach { (day, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = day in s.activeDays,
                    onCheckedChange = { checked ->
                        scope.launch {
                            val days = if (checked) s.activeDays + day else s.activeDays - day
                            ServiceLocator.settings.setActiveDays(days)
                            ServiceLocator.engine.run()
                        }
                    },
                )
                Text(label)
            }
        }

        HorizontalDivider()
        Text("Izin", style = MaterialTheme.typography.titleMedium)
        val snap = permissions.snapshot
        PermissionRow("Notifikasi", snap.notifications, "Izinkan", permissions.requestNotifications)
        PermissionRow("Alarm tepat waktu", snap.exactAlarm, "Buka", permissions.openExactAlarmSettings)
        if (!snap.exactAlarm) {
            Text(
                "Tanpa izin ini, pengingat memakai alarm tidak tepat dan bisa terlambat beberapa menit.",
                color = StatusRed,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        PermissionRow("Pengecualian optimasi baterai", snap.battery, "Buka", permissions.requestIgnoreBattery)
        if (!snap.battery) {
            Text(BATTERY_EXPLANATION, color = StatusRed, style = MaterialTheme.typography.bodySmall)
        }
        Text("Autostart", style = MaterialTheme.typography.bodyLarge)
        Text(AUTOSTART_HINT, style = MaterialTheme.typography.bodySmall)

        HorizontalDivider()
        OutlinedButton(
            onClick = {
                scope.launch { ServiceLocator.engine.startTest() }
                if (!snap.notifications) {
                    Toast.makeText(context, "Izin notifikasi belum diberikan", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Uji notifikasi") }
        Text(
            "Menampilkan notifikasi persisten selama 1 menit. Tombol Selesai di notifikasi uji " +
                "hanya menutupnya dan tidak mencatat check-in.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
