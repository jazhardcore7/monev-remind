# Absen Monev Reminder

Aplikasi Android pribadi yang mengingatkan pengisian absen harian Monev Kemnaker. Spesifikasi lengkap: [PRD.md](PRD.md).

Ringkasnya: pada hari aktif pukul 15:00–23:59:59 WIB, selama kamu belum check-in (membuka aplikasi atau menekan **Selesai**), notifikasi menetap di layar. Jika di-swipe, notifikasi langsung muncul lagi. Pukul 18:00, 21:00, dan 23:00 notifikasi berbunyi lagi. Pukul 23:59:59 notifikasi hilang dan hari itu tercatat **Terlewat**.

## Kebutuhan build

- JDK 17 (`JAVA_HOME` mengarah ke JDK 17)
- Android SDK dengan platform **android-36** (compileSdk/targetSdk 36, minSdk 26)
- Koneksi internet saat build pertama (Gradle 8.13 dan dependency diunduh otomatis)

Lokasi SDK dibaca dari `local.properties` (tidak ikut di-commit). Jika SDK kamu di tempat lain, ubah isinya:

```
sdk.dir=C\:/Users/<nama>/AppData/Local/Android/Sdk
```

## Cara build

Dari folder proyek (PowerShell):

```powershell
.\gradlew.bat testDebugUnitTest
```

```powershell
.\gradlew.bat assembleDebug
```

```powershell
.\gradlew.bat lint
```

APK debug ada di:

```
app\build\outputs\apk\debug\app-debug.apk
```

(ukuran ±11 MB)

### APK release (ditandatangani)

APK siap pasang juga tersedia di halaman **Releases** repo GitHub ini.

Untuk membangunnya sendiri, buat file `keystore.properties` di root proyek (file ini dan folder `keystore/` tidak di-commit):

```
storeFile=keystore/absen-monev-release.jks
storePassword=<password>
keyAlias=absenmonev
keyPassword=<password>
```

Lalu jalankan:

```powershell
.\gradlew.bat assembleRelease
```

Hasilnya: `app\build\outputs\apk\release\app-release.apk` (±8 MB). Simpan keystore dan password-nya baik-baik: pembaruan aplikasi harus ditandatangani dengan kunci yang sama, kalau tidak aplikasi lama harus dihapus dulu (riwayat ikut hilang). Tanpa `keystore.properties`, `assembleRelease` menghasilkan APK tanpa tanda tangan yang tidak bisa dipasang.

## Cara pasang di ponsel

**Lewat kabel (adb):**
1. Di ponsel aktifkan *Opsi pengembang* → *USB debugging*.
2. Sambungkan ke laptop, lalu jalankan:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

**Tanpa kabel:** unduh APK dari halaman Releases langsung di ponsel, atau salin `app-debug.apk` ke ponsel (Google Drive, WhatsApp ke diri sendiri, dll.), buka file-nya, lalu izinkan "Instal aplikasi tidak dikenal" untuk aplikasi pengelola file tersebut.

Setelah terpasang, buka aplikasi dan ikuti 5 langkah onboarding: URL Monev (wajib), izin notifikasi, izin alarm tepat waktu, pengecualian optimasi baterai, dan petunjuk Autostart. Langkah izin boleh dilewati; statusnya tampil merah di Pengaturan.

## Cara kerja singkat

| Komponen | Tugas |
|---|---|
| `domain/ReminderPolicy` | Fungsi murni (dengan `Clock` yang di-inject) yang memutuskan `ShouldShow` / `ShouldAlert` / `ShouldHide`, waktu alarm berikutnya, dan tanggal yang dicatat Terlewat. |
| `scheduling/ReminderEngine` | Membaca data, memanggil policy, lalu menjalankan hasilnya. Dipanggil oleh semua receiver, worker, dan saat aplikasi dibuka. |
| `scheduling/AlarmScheduler` | Satu alarm `setExactAndAllowWhileIdle` (fallback `setAndAllowWhileIdle` jika izin alarm tepat tidak ada). |
| `scheduling/ReminderWorker` | WorkManager periodik 15 menit sebagai cadangan. |
| `notification/*Receiver`, `scheduling/BootReceiver` | Alarm, swipe (`deleteIntent`), tombol Selesai, boot/update/ubah jam. |

Catatan perilaku:
- Check-in sebelum 15:00 tetap dihitung (konstanta `CHECKIN_COUNTS_FROM` di `domain/TimeRules.kt`, default `00:00`). Ubah ke `LocalTime.of(15, 0)` jika hanya check-in setelah 15:00 yang dihitung.
- Notifikasi berbunyi pada 15:00, 18:00, 21:00, 23:00, masing-masing sekali. Jika alarm terlambat (optimasi baterai), bunyi masih terjadi asalkan dalam 15 menit setelah jam tersebut. Di luar itu notifikasi dipasang diam.
- Pada hari aktif, membuka aplikasi langsung tercatat sebagai check-in. Pada hari nonaktif tidak ada yang dicatat.
- Tombol **Selesai** pada *notifikasi uji* hanya menutup notifikasi uji dan tidak mencatat check-in.

## Checklist uji manual (AC1–AC9)

Persiapan: selesaikan onboarding dan beri semua izin. Untuk mensimulasikan jam, matikan *Tanggal & waktu otomatis* di Pengaturan ponsel lalu ubah jam manual. Ingat: **membuka aplikasi = check-in**, jadi untuk menguji notifikasi jangan buka aplikasi pada hari uji. Cara termudah: uji pada hari yang belum ada check-in (mis. majukan tanggal ke besok).

- [ ] **AC1** — Hari aktif, belum check-in. Set jam ke 14:58, tunggu sampai 15:00. Notifikasi "Jangan lupa absen Monev!" muncul dan berbunyi, dengan aksi **Buka Monev** dan **Selesai**.
- [ ] **AC2** — Swipe notifikasi tersebut, lalu coba juga "Hapus semua". Notifikasi muncul lagi dalam ≤ 2 detik (tanpa bunyi).
- [ ] **AC3** — Tekan **Selesai** di notifikasi. Notifikasi hilang dan tidak kembali sampai hari aktif berikutnya. Buka Riwayat: tanggal hari itu berstatus Check-in dengan sumber "Notifikasi".
- [ ] **AC4** — Di hari lain (belum check-in), saat notifikasi tampil set jam ke 16:30 lalu buka aplikasi. Notifikasi hilang; layar utama menampilkan "Sudah check-in pukul 16:30".
- [ ] **AC5** — Di hari baru, buka aplikasi pukul 09:00 (check-in). Majukan jam ke 15:00, 18:00, 21:00, 23:00: tidak ada notifikasi.
- [ ] **AC6** — Di hari aktif tanpa check-in, pukul 17:00 (notifikasi tampil), restart ponsel. Setelah boot (dan layar dibuka kuncinya), notifikasi muncul lagi tanpa membuka aplikasi.
- [ ] **AC7** — Di hari aktif tanpa check-in, set jam 23:59:00 dan tunggu lewat 23:59:59. Notifikasi hilang. Besoknya buka aplikasi → Riwayat menampilkan hari itu "Terlewat" dan streak mulai lagi dari 1 (check-in hari ini).
- [ ] **AC8** — Di Pengaturan, hilangkan centang hari besok pada Hari aktif, tutup aplikasi, lalu majukan tanggal ke besok dan jam melewati 15:00 dan 18:00: tidak ada notifikasi. Buka aplikasi: layar utama menampilkan "Hari ini bukan hari aktif" (abu-abu).
- [ ] **AC9** — Tekan **Buka Website Monev** di layar utama. Browser (Custom Tab) membuka URL yang tersimpan di Pengaturan. Ulangi lewat aksi **Buka Monev** di notifikasi.

Tambahan: tombol **Uji notifikasi** di Pengaturan menampilkan notifikasi persisten selama 1 menit (bisa dipakai untuk mencoba swipe/AC2 tanpa mengubah jam). Setelah selesai menguji, nyalakan lagi *Tanggal & waktu otomatis*.

AC10 (unit test `ReminderPolicy`) dijalankan dengan `.\gradlew.bat testDebugUnitTest`.
