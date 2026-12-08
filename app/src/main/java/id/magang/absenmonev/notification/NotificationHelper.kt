package id.magang.absenmonev.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import id.magang.absenmonev.MainActivity
import id.magang.absenmonev.R

class NotificationHelper(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat absen Monev",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notifikasi menetap sampai kamu check-in hari ini"
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canPost(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun isShowing(id: Int): Boolean =
        context.getSystemService(NotificationManager::class.java)
            .activeNotifications.any { it.id == id }

    /**
     * @param alert true = bunyi/getar (heads-up); false = dipasang diam.
     * Pemasangan diam dilewati jika notifikasi sudah tampil, agar tidak berkedip tiap 15 menit.
     */
    fun showReminder(alert: Boolean, monevUrl: String) {
        if (!alert && isShowing(REMINDER_ID)) return
        post(REMINDER_ID, build(alert, monevUrl, isTest = false))
    }

    fun cancelReminder() = manager.cancel(REMINDER_ID)

    fun showTest(alert: Boolean, monevUrl: String, remainingMillis: Long) {
        val notification = build(alert, monevUrl, isTest = true)
            .setTimeoutAfter(remainingMillis)
            .setSubText("Notifikasi uji")
        post(TEST_ID, notification)
    }

    fun cancelTest() = manager.cancel(TEST_ID)

    private fun post(id: Int, builder: NotificationCompat.Builder) {
        if (!canPost()) return
        try {
            manager.notify(id, builder.build())
        } catch (_: SecurityException) {
            // Izin notifikasi dicabut di antara pemeriksaan dan pemasangan.
        }
    }

    private fun build(alert: Boolean, monevUrl: String, isTest: Boolean): NotificationCompat.Builder {
        val requestBase = if (isTest) 100 else 0

        val openApp = PendingIntent.getActivity(
            context, requestBase + 1,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )
        val openMonev = if (monevUrl.isBlank()) openApp else PendingIntent.getActivity(
            context, requestBase + 2,
            Intent(Intent.ACTION_VIEW, monevUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            FLAGS,
        )
        val done = PendingIntent.getBroadcast(
            context, requestBase + 3,
            Intent(context, NotificationActionReceiver::class.java)
                .setAction(NotificationActionReceiver.ACTION_DONE)
                .putExtra(EXTRA_TEST, isTest),
            FLAGS,
        )
        val deleted = PendingIntent.getBroadcast(
            context, requestBase + 4,
            Intent(context, NotificationDeletedReceiver::class.java)
                .setAction(NotificationDeletedReceiver.ACTION_DELETED)
                .putExtra(EXTRA_TEST, isTest),
            FLAGS,
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Jangan lupa absen Monev!")
            .setContentText("Kamu belum check-in hari ini. Buka aplikasi atau tekan Selesai.")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(!alert)
            .setSilent(!alert)
            .setContentIntent(openApp)
            .setDeleteIntent(deleted)
            .addAction(0, "Buka Monev", openMonev)
            .addAction(0, "Selesai", done)
    }

    companion object {
        const val CHANNEL_ID = "absen_reminder"
        const val REMINDER_ID = 1001
        const val TEST_ID = 1002
        const val EXTRA_TEST = "test"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}
