package id.magang.absenmonev.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import id.magang.absenmonev.ServiceLocator

fun isValidMonevUrl(url: String): Boolean {
    val u = url.trim()
    return (u.startsWith("https://") || u.startsWith("http://")) &&
        android.util.Patterns.WEB_URL.matcher(u).matches()
}

/** F3.1: buka URL Monev, memakai Custom Tabs jika browser mendukung. */
fun openMonev(context: Context, url: String) {
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, url.trim().toUri())
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada browser untuk membuka URL", Toast.LENGTH_LONG).show()
    }
}

fun startActivitySafely(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Layar pengaturan tidak tersedia di ponsel ini", Toast.LENGTH_LONG).show()
    }
}

object PermissionStatus {
    fun notificationsAllowed(context: Context): Boolean =
        ServiceLocator.notifications.canPost() &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun exactAlarmAllowed(): Boolean = ServiceLocator.alarms.canScheduleExact()

    fun batteryOptimizationIgnored(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
}

object PermissionIntents {
    fun appNotificationSettings(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    fun exactAlarmSettings(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        }

    @android.annotation.SuppressLint("BatteryLife")
    fun ignoreBatteryOptimization(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())
}

const val AUTOSTART_HINT =
    "Di ponsel Xiaomi, Oppo, Vivo, Realme, atau Samsung, aktifkan juga \"Autostart\" / " +
        "\"Mulai otomatis\" untuk aplikasi ini secara manual: buka Pengaturan ponsel → Aplikasi → " +
        "Absen Monev → Autostart (nama menu berbeda tiap merek). Tanpa ini, alarm bisa tidak berjalan " +
        "setelah ponsel restart atau aplikasi ditutup dari daftar aplikasi terbaru."

const val BATTERY_EXPLANATION =
    "Tanpa pengecualian optimasi baterai, notifikasi bisa terlambat atau tidak muncul di ponsel " +
        "Xiaomi/Oppo/Vivo/Samsung."
