package id.magang.absenmonev.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

data class PermissionSnapshot(
    val notifications: Boolean,
    val exactAlarm: Boolean,
    val battery: Boolean,
)

class PermissionController(
    val snapshot: PermissionSnapshot,
    val requestNotifications: () -> Unit,
    val openExactAlarmSettings: () -> Unit,
    val requestIgnoreBattery: () -> Unit,
)

/** Status izin yang diperbarui setiap kali layar kembali aktif (mis. pulang dari layar sistem). */
@Composable
fun rememberPermissionController(): PermissionController {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) startActivitySafely(context, PermissionIntents.appNotificationSettings(context))
        refresh++
    }
    val snapshot = remember(refresh) {
        PermissionSnapshot(
            notifications = PermissionStatus.notificationsAllowed(context),
            exactAlarm = PermissionStatus.exactAlarmAllowed(),
            battery = PermissionStatus.batteryOptimizationIgnored(context),
        )
    }
    return PermissionController(
        snapshot = snapshot,
        requestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startActivitySafely(context, PermissionIntents.appNotificationSettings(context))
            }
        },
        openExactAlarmSettings = {
            startActivitySafely(context, PermissionIntents.exactAlarmSettings(context))
        },
        requestIgnoreBattery = {
            startActivitySafely(context, PermissionIntents.ignoreBatteryOptimization(context))
        },
    )
}
