# PRD — "Absen Monev Reminder" (Aplikasi Android Pengingat Absen Monev Kemnaker)

| Item | Isi |
|---|---|
| Versi dokumen | 1.0 |
| Tanggal | 8 Desember 2026 |
| Pemilik | Peserta Magang Nasional — Asisten Pranata Komputer, Biro SDM, BPS RI Pusat |
| Status | Siap dikembangkan |
| Platform | Android (penggunaan pribadi, dipasang lewat APK / sideload) |

---

## 1. Latar Belakang

Sebagai peserta Magang Nasional, saya wajib mengisi absen harian di website Monev Kemnaker. Saya sering hampir lupa mengisinya. Pengingat biasa (alarm atau kalender) mudah digeser dan dilupakan. Saya butuh pengingat yang **tidak bisa diabaikan**: notifikasi tetap menempel di layar sampai saya benar-benar membuka aplikasi atau menandai absen selesai.

## 2. Tujuan

1. Tidak ada lagi hari yang terlewat mengisi absen Monev.
2. Saya harus berinteraksi dengan aplikasi minimal 1 kali per hari (membuka aplikasi atau menekan "Selesai").
3. Mulai pukul **15:00 sampai 23:59 WIB**, selama belum ada interaksi hari itu, tampil notifikasi yang **tidak bisa dihapus** (swipe/clear all tidak menghilangkannya).
4. Dari aplikasi, saya bisa langsung membuka website Monev dengan satu ketukan.

## 3. Di Luar Cakupan (Non-Goals)

- Aplikasi **tidak** login ke Monev, **tidak** menyimpan username/password Monev, dan **tidak** mengisi absen secara otomatis.
- Tidak ada akun, server, backend, atau sinkronisasi cloud. Semua data disimpan lokal di perangkat.
- Tidak dirilis ke Play Store, tidak untuk iOS, tidak ada versi web.
- Tidak ada dark mode khusus, analitik, iklan, atau fitur multi-user.

## 4. Mengapa Android Native

Notifikasi yang tidak bisa dihapus hanya bisa dibuat secara andal di Android. iOS dan aplikasi web/PWA tidak mengizinkan notifikasi yang menetap. Catatan penting: sejak Android 14, notifikasi `ongoing` **tetap bisa di-swipe** oleh pengguna. Karena itu aplikasi memakai dua lapis:

1. `setOngoing(true)` + `setAutoCancel(false)` — mencegah penghapusan di versi Android lama dan saat layar terkunci.
2. `setDeleteIntent(...)` — jika notifikasi tetap terhapus (swipe / "Hapus semua"), aplikasi **langsung memasang ulang** notifikasi tersebut selama syarat aktif masih terpenuhi.

Hasil yang diharapkan: dari sudut pandang pengguna, notifikasi "tidak bisa dihapus" karena selalu muncul kembali dalam ≤ 2 detik.

## 5. Pengguna

Satu pengguna: saya sendiri. Perangkat: ponsel Android pribadi (minSdk 26 / Android 8.0, targetSdk terbaru yang stabil).

## 6. Definisi Istilah

| Istilah | Arti |
|---|---|
| **Check-in** | Interaksi harian yang membebaskan saya dari notifikasi hari itu: (a) membuka aplikasi, atau (b) menekan tombol **"Selesai"** di aplikasi atau di notifikasi. |
| **Jendela aktif** | Pukul 15:00:00 – 23:59:59 WIB (zona waktu `Asia/Jakarta`) pada hari aktif. |
| **Hari aktif** | Hari yang dipilih di Pengaturan. Default: setiap hari (Senin–Minggu). |
| **Terlewat** | Hari aktif yang berakhir (lewat 23:59:59) tanpa check-in. |

> **Asumsi yang perlu dikonfirmasi:** check-in yang dilakukan kapan pun pada hari itu (termasuk sebelum 15:00) dihitung, sehingga notifikasi tidak muncul. Aturan ini dikendalikan oleh satu konstanta `CHECKIN_COUNTS_FROM` (default `00:00`). Jika ingin hanya interaksi setelah 15:00 yang dihitung, ubah nilainya ke `15:00`.

## 7. Kebutuhan Fungsional

### F1 — Check-in harian
- F1.1 Saat aplikasi dibuka (Activity utama masuk `onResume`) pada hari aktif, sistem mencatat check-in untuk tanggal hari ini (WIB) jika belum ada.
- F1.2 Tombol besar **"Selesai — Saya sudah absen"** di layar utama juga mencatat check-in.
- F1.3 Notifikasi memiliki action button **"Selesai"** yang mencatat check-in tanpa membuka aplikasi.
- F1.4 Setelah check-in tercatat, notifikasi hari itu langsung dibatalkan dan tidak muncul lagi sampai hari aktif berikutnya.
- F1.5 Check-in disimpan per tanggal (format `yyyy-MM-dd`, WIB) beserta jam dan sumbernya (`APP_OPEN`, `BUTTON`, `NOTIFICATION_ACTION`).

### F2 — Notifikasi persisten (fitur inti)
- F2.1 Pada hari aktif pukul 15:00 WIB, jika belum ada check-in, tampilkan notifikasi:
  - Judul: "Jangan lupa absen Monev!"
  - Isi: "Kamu belum check-in hari ini. Buka aplikasi atau tekan Selesai."
  - Action: **"Buka Monev"** (membuka URL Monev di browser) dan **"Selesai"**.
  - Ketuk badan notifikasi → membuka aplikasi (dan otomatis check-in sesuai F1.1).
- F2.2 Notifikasi bersifat `ongoing`, `autoCancel=false`, kategori `CATEGORY_REMINDER`, prioritas tinggi, channel importance `HIGH`.
- F2.3 Jika notifikasi dihapus oleh pengguna dan masih dalam jendela aktif tanpa check-in, notifikasi dipasang ulang segera melalui `deleteIntent`.
- F2.4 Notifikasi juga harus muncul kembali setelah: ponsel restart (`BOOT_COMPLETED`), aplikasi di-update (`MY_PACKAGE_REPLACED`), perubahan jam/zona waktu (`TIME_SET`, `TIMEZONE_CHANGED`), jika saat itu masih dalam jendela aktif tanpa check-in.
- F2.5 Pengingat ulang bersuara/bergetar (heads-up) pada pukul **18:00, 21:00, dan 23:00** jika belum check-in. Di luar jam-jam ini, pembaruan notifikasi dibuat diam (`setOnlyAlertOnce(true)`) agar tidak mengganggu.
- F2.6 Pukul 23:59:59 notifikasi dihapus oleh sistem. Jika belum ada check-in, hari itu dicatat sebagai **Terlewat**.
- F2.7 Mekanisme cadangan: pekerjaan periodik (WorkManager, setiap 15 menit) memeriksa ulang kondisi dan memasang notifikasi bila seharusnya tampil tetapi tidak ada (misalnya alarm terlewat karena optimasi baterai).

### F3 — Tombol buka Monev
- F3.1 Layar utama memiliki tombol **"Buka Website Monev"** yang membuka URL di browser default (Custom Tabs jika tersedia).
- F3.2 URL Monev disimpan di Pengaturan dan bisa diubah. Nilai default diisi pengguna saat pertama kali membuka aplikasi (jangan mengarang URL; kolom wajib diisi pada onboarding).

### F4 — Layar utama
- Status hari ini: "Sudah check-in pukul HH:mm" (hijau) / "Belum check-in" (merah) / "Hari ini bukan hari aktif" (abu-abu).
- Tombol "Selesai — Saya sudah absen" dan "Buka Website Monev".
- Ringkasan streak: jumlah hari aktif berturut-turut tanpa terlewat.

### F5 — Riwayat
- Daftar 30 hari aktif terakhir: tanggal, status (Check-in / Terlewat), jam check-in, sumber.

### F6 — Pengaturan
- URL Monev.
- Hari aktif (checklist Senin–Minggu, default semua).
- Tombol pemeriksaan izin (lihat F7) dengan status masing-masing.
- Tombol **"Uji notifikasi"** yang menampilkan notifikasi persisten selama 1 menit untuk pengujian.

### F7 — Onboarding & izin
Saat pertama dibuka, pandu pengguna (satu layar per langkah, bisa dilewati tetapi statusnya tampil merah di Pengaturan):
1. Isi URL Monev.
2. Izin `POST_NOTIFICATIONS` (Android 13+).
3. Izin alarm tepat waktu (`SCHEDULE_EXACT_ALARM`; buka layar sistem jika belum diizinkan).
4. Pengecualian optimasi baterai (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) — dengan penjelasan singkat bahwa tanpa ini notifikasi bisa terlambat di ponsel Xiaomi/Oppo/Vivo/Samsung.
5. Info: untuk merek tertentu, aktifkan "Autostart" secara manual (tampilkan teks petunjuk, tidak perlu otomatis).

## 8. Kebutuhan Non-Fungsional

| Kode | Kebutuhan |
|---|---|
| NF1 | Notifikasi pertama muncul paling lambat 1 menit setelah 15:00 WIB (dengan izin alarm tepat + pengecualian baterai). |
| NF2 | Notifikasi yang dihapus muncul kembali ≤ 2 detik. |
| NF3 | Semua perhitungan tanggal/jam memakai `java.time` dengan `ZoneId.of("Asia/Jakarta")` dan `Clock` yang bisa di-inject (untuk pengujian). |
| NF4 | Tidak ada izin `INTERNET` yang dipakai aplikasi selain membuka browser (aplikasi tidak melakukan request jaringan sendiri). |
| NF5 | Tidak ada foreground service berjalan terus 9 jam; gunakan AlarmManager + WorkManager agar hemat baterai. |
| NF6 | Seluruh teks UI dalam Bahasa Indonesia. |
| NF7 | Ukuran APK debug < 15 MB. |

## 9. Arsitektur & Stack Teknis

- **Bahasa/UI:** Kotlin, Jetpack Compose (Material 3), satu Activity.
- **Penyimpanan:** Room (tabel `checkin_log`) + DataStore Preferences (pengaturan).
- **Penjadwalan:** `AlarmManager.setExactAndAllowWhileIdle` untuk 15:00, 18:00, 21:00, 23:00, 23:59:59; WorkManager `PeriodicWorkRequest` 15 menit sebagai cadangan.
- **Receivers:** `ReminderAlarmReceiver`, `NotificationDeletedReceiver`, `NotificationActionReceiver` (Selesai), `BootReceiver` (BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED).
- **Logika inti terpisah dan murni:** `ReminderPolicy` — fungsi tanpa efek samping yang menerima `(now, activeDays, checkinToday)` dan mengembalikan `ShouldShow | ShouldHide | ShouldAlert` serta waktu alarm berikutnya. Semua receiver/worker hanya memanggil policy ini lalu mengeksekusi hasilnya.
- **DI:** manual (object/service locator sederhana). Tidak memakai Hilt/Koin.
- **Struktur paket:**
  ```
  app/src/main/java/<package>/
    data/        (Room entity, DAO, DataStore, Repository)
    domain/      (ReminderPolicy, model, time utils)
    notification/(NotificationHelper, channel, receivers)
    scheduling/  (AlarmScheduler, ReminderWorker, BootReceiver)
    ui/          (MainScreen, HistoryScreen, SettingsScreen, Onboarding)
  ```

### Model data
```
checkin_log(
  date TEXT PRIMARY KEY,        -- yyyy-MM-dd (WIB)
  status TEXT NOT NULL,         -- CHECKED_IN | MISSED
  checkin_time TEXT NULL,       -- HH:mm:ss
  source TEXT NULL              -- APP_OPEN | BUTTON | NOTIFICATION_ACTION
)
```

## 10. Alur Utama

```
15:00 alarm ──► ReminderPolicy: hari aktif & belum check-in?
                   ├─ ya  ► tampilkan notifikasi persisten (heads-up)
                   └─ tidak ► tidak melakukan apa-apa
Pengguna swipe notifikasi ──► deleteIntent ──► policy masih "tampil"? ► pasang ulang (diam)
Pengguna buka app / tekan Selesai ──► simpan check-in ──► batalkan notifikasi
18:00 / 21:00 / 23:00 ──► belum check-in? ► perbarui notifikasi dengan suara/getar
23:59:59 ──► hapus notifikasi; jika belum check-in ► simpan MISSED ──► jadwalkan hari berikutnya
```

## 11. Kriteria Penerimaan

| # | Skenario | Hasil yang diharapkan |
|---|---|---|
| AC1 | Hari aktif, belum check-in, jam menjadi 15:00 | Notifikasi persisten muncul dengan aksi "Buka Monev" & "Selesai". |
| AC2 | Notifikasi di-swipe atau "Hapus semua" | Notifikasi muncul lagi ≤ 2 detik. |
| AC3 | Tekan "Selesai" di notifikasi | Notifikasi hilang permanen hari itu; riwayat mencatat sumber `NOTIFICATION_ACTION`. |
| AC4 | Buka aplikasi pukul 16:30 | Notifikasi hilang; status "Sudah check-in pukul 16:30". |
| AC5 | Sudah check-in pukul 09:00 | Tidak ada notifikasi sepanjang hari (sesuai asumsi default di §6). |
| AC6 | Ponsel restart pukul 17:00 tanpa check-in | Notifikasi muncul kembali setelah boot. |
| AC7 | Lewat 23:59:59 tanpa check-in | Notifikasi hilang; riwayat menampilkan "Terlewat". |
| AC8 | Hari tidak aktif (dinonaktifkan di Pengaturan) | Tidak ada notifikasi. |
| AC9 | Tombol "Buka Website Monev" | Browser membuka URL dari Pengaturan. |
| AC10 | Unit test `ReminderPolicy` | Semua kasus batas lulus: 14:59:59, 15:00:00, 23:59:59, 00:00:00, pergantian hari, hari nonaktif. |

## 12. Pengujian

- **Unit test** (JUnit, tanpa emulator) untuk `ReminderPolicy` dan utilitas waktu memakai `Clock.fixed(...)`.
- **Build:** `./gradlew assembleDebug` harus sukses tanpa error.
- **Lint:** `./gradlew lint` tanpa error (warning boleh).
- **Uji manual** di ponsel: ikuti tabel AC1–AC9; gunakan tombol "Uji notifikasi" dan ubah jam perangkat untuk mensimulasikan 15:00.

## 13. Risiko & Mitigasi

| Risiko | Mitigasi |
|---|---|
| Android 14+ mengizinkan swipe notifikasi ongoing | Pasang ulang via `deleteIntent` (F2.3). |
| OEM (Xiaomi, Oppo, Vivo) mematikan alarm di background | Pengecualian baterai, petunjuk Autostart, WorkManager cadangan 15 menit. |
| Izin alarm tepat ditolak | Fallback ke `setAndAllowWhileIdle` + WorkManager; tampilkan peringatan merah di Pengaturan. |
| Pengguna lupa mengisi absen walau sudah membuka aplikasi | Layar utama menonjolkan tombol "Buka Website Monev" sebagai aksi pertama. |

## 14. Rencana Rilis

1. **M1 — Fondasi:** proyek Gradle, Room, DataStore, `ReminderPolicy` + unit test.
2. **M2 — Notifikasi & penjadwalan:** channel, notifikasi persisten, receivers, alarm, WorkManager, boot.
3. **M3 — UI:** layar utama, riwayat, pengaturan, onboarding izin.
4. **M4 — Verifikasi:** build, lint, test, daftar uji manual, README cara build & pasang APK.
