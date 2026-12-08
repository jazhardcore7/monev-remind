package id.magang.absenmonev.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.magang.absenmonev.ServiceLocator
import kotlinx.coroutines.launch

private const val STEP_COUNT = 5

/** F7: satu layar per langkah. Langkah URL wajib; langkah izin boleh dilewati. */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val scope = rememberCoroutineScope()
    val permissions = rememberPermissionController()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var url by rememberSaveable { mutableStateOf("") }

    fun next() {
        if (step < STEP_COUNT - 1) {
            step++
        } else {
            scope.launch {
                ServiceLocator.settings.setOnboardingDone()
                ServiceLocator.engine.run()
                onFinished()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Langkah ${step + 1} dari $STEP_COUNT", style = MaterialTheme.typography.labelLarge)
        val snap = permissions.snapshot
        when (step) {
            0 -> {
                StepTitle("Isi URL Monev")
                Text("Masukkan alamat website Monev Kemnaker yang kamu pakai untuk absen. URL ini bisa diubah nanti di Pengaturan.")
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL Monev") },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    isError = url.isNotBlank() && !isValidMonevUrl(url),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (url.isNotBlank() && !isValidMonevUrl(url)) {
                    Text("URL harus diawali https:// atau http://", color = StatusRed)
                }
            }
            1 -> {
                StepTitle("Izin notifikasi")
                Text("Aplikasi perlu izin notifikasi untuk menampilkan pengingat absen.")
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    Text("Di versi Android ini izin notifikasi aktif secara bawaan.")
                }
                StepStatus(snap.notifications)
                if (!snap.notifications) {
                    Button(onClick = permissions.requestNotifications) { Text("Izinkan notifikasi") }
                }
            }
            2 -> {
                StepTitle("Izin alarm tepat waktu")
                Text("Supaya pengingat muncul tepat pukul 15:00, 18:00, 21:00, dan 23:00.")
                StepStatus(snap.exactAlarm)
                if (!snap.exactAlarm) {
                    Button(onClick = permissions.openExactAlarmSettings) { Text("Buka pengaturan alarm") }
                }
            }
            3 -> {
                StepTitle("Optimasi baterai")
                Text(BATTERY_EXPLANATION)
                StepStatus(snap.battery)
                if (!snap.battery) {
                    Button(onClick = permissions.requestIgnoreBattery) { Text("Kecualikan dari optimasi") }
                }
            }
            else -> {
                StepTitle("Autostart")
                Text(AUTOSTART_HINT)
            }
        }

        Spacer(Modifier.padding(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }) { Text("Kembali") }
            }
            if (step in 1..3) {
                TextButton(onClick = ::next) { Text("Lewati") }
            }
            Button(
                onClick = {
                    if (step == 0) {
                        scope.launch {
                            ServiceLocator.settings.setMonevUrl(url)
                            next()
                        }
                    } else {
                        next()
                    }
                },
                enabled = step != 0 || isValidMonevUrl(url),
            ) { Text(if (step == STEP_COUNT - 1) "Selesai" else "Lanjut") }
        }
    }
}

@Composable
private fun StepTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun StepStatus(granted: Boolean) {
    Text(
        if (granted) "Status: diizinkan" else "Status: belum diizinkan",
        color = if (granted) StatusGreen else StatusRed,
    )
}
