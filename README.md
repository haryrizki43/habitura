# Habitura

Habitura adalah aplikasi Android untuk mencatat, menjadwalkan, dan memantau habit harian secara pribadi. Aplikasi dibuat dengan Kotlin dan Jetpack Compose, menyimpan seluruh data di perangkat, dan dapat digunakan sepenuhnya offline.

**Versi aplikasi:** `1.0.0`

**Paket:** `app.project.habitura`

## Daftar Isi

- [Fitur Utama](#fitur-utama)
- [Cara Menggunakan](#cara-menggunakan)
- [Arsitektur dan Teknologi](#arsitektur-dan-teknologi)
- [Model Data dan Aturan Jadwal](#model-data-dan-aturan-jadwal)
- [Struktur Folder](#struktur-folder)
- [Persyaratan](#persyaratan)
- [Menjalankan Proyek](#menjalankan-proyek)
- [Build dan Pengujian](#build-dan-pengujian)
- [Backup dan Restore](#backup-dan-restore)
- [Izin Android](#izin-android)
- [Privasi dan Penyimpanan](#privasi-dan-penyimpanan)
- [Keterbatasan dan Catatan](#keterbatasan-dan-catatan)
- [Pemecahan Masalah](#pemecahan-masalah)

## Fitur Utama

### Pengelolaan Habit

- Menambah habit baru dengan nama, deskripsi, kategori, ikon, dan warna.
- Mendukung dua tipe jadwal:
  - **Hari tertentu:** habit dijadwalkan pada hari yang dipilih.
  - **Target mingguan:** habit bebas dikerjakan pada hari apa pun hingga mencapai target mingguan.
- Menentukan target numerik beserta satuannya, misalnya `8 gelas`, `30 menit`, atau `5 km`.
- Mengubah atau menghapus habit.
- Mengarsipkan habit tanpa menghapus riwayatnya.
- Mengaktifkan kembali habit yang diarsipkan.
- Memilih beberapa habit sekaligus untuk diarsipkan, diaktifkan, atau dihapus.

### Pencatatan Aktivitas

- Menandai habit selesai atau batal selesai pada tanggal tertentu.
- Melihat daftar aktivitas untuk hari ini.
- Melihat daftar habit aktif dan arsip.
- Membuka detail habit beserta deskripsi, jadwal, target, pengingat, streak, dan 15 riwayat terakhir.
- Mencatat riwayat tanggal lama melalui kalender.
- Membatasi pencatatan ke satu status selesai per habit per tanggal.

### Kalender

- Navigasi antarbulan.
- Menandai tanggal yang memiliki riwayat selesai.
- Menampilkan status terjadwal, selesai, atau belum selesai untuk setiap tanggal.
- Membuka detail habit dari kalender.
- Mengubah status selesai pada tanggal masa lalu maupun masa kini.

### Statistik

- Menampilkan completion rate mingguan atau bulanan.
- Menampilkan jumlah jadwal, jumlah jadwal selesai, dan total catatan selesai.
- Menampilkan grafik batang jumlah penyelesaian per hari.
- Menghitung streak berjalan dan streak terbaik untuk setiap habit aktif.
- Menggunakan aturan perhitungan mingguan yang berbeda untuk habit harian dan habit target mingguan.

### Pengingat

- Mengaktifkan atau menonaktifkan pengingat global.
- Mengatur jam dan menit pengingat untuk setiap habit.
- Mendukung notifikasi biasa.
- Mendukung alarm suara melalui foreground service.
- Mendukung pilihan suara alarm dari Android.
- Mendukung getar pada alarm.
- Meminta izin notifikasi pada Android 13 ke atas.
- Mendukung izin alarm presisi dan pengecualian penghemat baterai.
- Menjadwalkan ulang pengingat saat boot, pembaruan aplikasi, perubahan zona waktu, perubahan jam, atau perubahan izin alarm presisi.

### Tampilan

- Jetpack Compose dengan Material 3.
- Dukungan tema terang dan tema gelap.
- Edge-to-edge layout.
- Font Plus Jakarta Sans.
- Navigasi bawah untuk Home, Habits, Kalender, dan Statistik.
- Desain yang menyesuaikan keyboard dan area notifikasi/pergerakan Android.

### Backup dan Data

- Backup JSON terenkripsi.
- Restore dengan passphrase.
- Backup manual ke folder pilihan pengguna melalui Storage Access Framework.
- Backup otomatis berkala ke folder pilihan pengguna.
- Retensi otomatis untuk backup otomatis maksimal 30 hari.
- Ekspor riwayat selesai ke CSV.
- Pemisahan data lokal dari pengaturan aplikasi.

## Cara Menggunakan

### 1. Menyelesaikan Onboarding

Saat pertama dijalankan, aplikasi menampilkan layar onboarding dan meminta nama pengguna. Setelah onboarding diselesaikan, nama pengguna ditampilkan pada sapaan di Home dan dapat diubah melalui ikon pensil.

### 2. Menambah Habit

1. Ketuk **Tambah habit** pada Home atau tombol **Tambah** pada halaman Habits.
2. Isi nama habit dan informasi opsional lain.
3. Pilih ikon dan warna.
4. Pilih jadwal harian atau target mingguan.
5. Tentukan hari pengingat jika diperlukan.
6. Isi target dan satuan jika habit memiliki pengukuran.
7. Aktifkan pengingat dan pilih jenis notifikasi/alarm.
8. Ketuk **Simpan habit**.

### 3. Menandai Penyelesaian

- Pada Home, ketuk checkbox pada kartu habit untuk hari ini.
- Pada Kalender, pilih tanggal, lalu ubah status selesai habit pada tanggal tersebut.
- Habit masa depan ditampilkan sebagai terjadwal dan belum dapat dicentang sebagai selesai.

### 4. Mengelola Habit

Buka halaman **Habits** untuk melihat habit aktif atau arsip. Ketuk habit untuk membuka detail. Dari detail pengguna dapat mengedit, mengarsipkan, mengaktifkan kembali, atau menghapus permanen.

Untuk tindakan massal, aktifkan mode pilihan dengan ikon checklist atau tekan lama kartu habit. Kemudian pilih beberapa habit dan gunakan tindakan arsip, aktifkan, atau hapus.

### 5. Melihat Statistik

Halaman **Statistik** menyediakan filter Minggu Ini dan Bulan Ini. Completion rate dihitung berdasarkan jadwal yang benar-benar berlaku, sementara total selesai dihitung dari log pada rentang tanggal.

### 6. Mengelola Pengaturan

Buka ikon pengaturan pada Home untuk mengatur:

- Pengingat global.
- Tema gelap.
- Izin notifikasi dan alarm presisi.
- Pengecualian penghemat baterai.
- Folder backup.
- Backup otomatis.
- Backup manual.
- Restore data.
- Ekspor CSV.

## Arsitektur dan Teknologi

### Teknologi Utama

| Area | Teknologi |
| --- | --- |
| Bahasa | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigasi | Navigation Compose |
| State | StateFlow, Flow, ViewModel |
| Database | Room 2.6.1 |
| Pengaturan | DataStore Preferences |
| Alarm dan notifikasi | AlarmManager, BroadcastReceiver, Foreground Service |
| Backup berkala | WorkManager |
| Penyimpanan file | Storage Access Framework |
| Enkripsi | PBKDF2-SHA256, AES-GCM 256-bit, HMAC-SHA256 |
| Asinkron | Kotlin Coroutines |
| Pengujian | JUnit 4 |

### Versi SDK dan Build

- Application ID: `app.project.habitura`
- Versi: `1.0.0`
- `minSdk`: 27 (Android 8.1 atau lebih baru)
- `targetSdk`: 36
- `compileSdk`: 36
- JDK target: 17
- Gradle Wrapper: 8.13
- Android Gradle Plugin: 8.5.0
- Kotlin: 2.0.21
- Compose BOM: 2024.12.01

### Pola Arsitektur

Aplikasi menggunakan pemisahan lapisan yang mendekati pola MVVM dengan Repository:

```text
UI/Compose
  -> ViewModel
  -> Repository
  -> Room Database

Domain Use Case
  -> Aturan jadwal
  -> Statistik dan streak
  -> Ekspor CSV
  -> Backup/restore

Android Services
  -> AlarmManager
  -> BroadcastReceiver
  -> ForegroundService
  -> WorkManager
```

Flow data utama adalah:

1. Room dan DAO mengamati tabel habit serta log.
2. Repository menggabungkannya menjadi `HabitData`.
3. ViewModel mempertahankan state UI.
4. Composable membaca state dan memanggil fungsi ViewModel.
5. Perubahan disimpan kembali ke Room dan memicu pembaruan UI secara reaktif.

## Model Data dan Aturan Jadwal

### Habit

Setiap habit memiliki:

- Identitas, judul, deskripsi, dan kategori.
- Ikon dan warna.
- Frekuensi harian atau mingguan.
- Hari terjadwal.
- Target mingguan.
- Target numerik dan satuan.
- Pengaturan pengingat.
- Status aktif atau arsip.
- Tanggal pembuatan dan pembaruan.

### Habit Log

Setiap log menyimpan:

- ID habit.
- Tanggal lokal penyelesaian.
- Waktu penyelesaian dalam timestamp.
- Catatan opsional.

Room menggunakan migrasi database dari versi 1 ke 3 untuk menambahkan pengaturan alarm, getar, dan suara alarm.

### Aturan Jadwal Harian

Habit harian dijadwalkan pada hari dalam seminggu yang dipilih. Riwayat yang sudah disimpan tetap terlihat meskipun jadwal berubah di kemudian hari.

### Aturan Jadwal Mingguan

Habit mingguan dapat diselesaikan pada hari bebas apa pun dalam satu minggu. Setelah jumlah penyelesaian mencapai target mingguan, habit tidak lagi dihitung sebagai jadwal untuk hari berikutnya pada minggu tersebut.

Hari yang dipilih pada habit mingguan dipakai sebagai hari pengingat, bukan sebagai pembatas penyelesaian.

### Completion Rate

Completion rate dihitung sebagai:

```text
completion rate = jumlah penyelesaian / jumlah jadwal
```

Untuk habit mingguan, jadwal dihitung dari target mingguan dan dibatasi oleh jumlah hari yang tersedia pada rentang statistik.

### Streak

- Habit harian menghitung streak berdasarkan jadwal berturut-turut.
- Hari ini yang belum selesai tidak langsung memutus streak.
- Habit mingguan menghitung streak dari jumlah minggu yang memenuhi target.
- Minggu berjalan dan minggu pertama yang tidak penuh memiliki perlakuan khusus agar tidak langsung dianggap gagal.
- Streak saat ini dan streak terbaik ditampilkan pada Detail dan Statistik.

## Struktur Folder

```text
Habitura/
|-- app/
|   |-- src/
|   |   |-- main/
|   |   |   |-- AndroidManifest.xml
|   |   |   |-- java/app/project/habitura/
|   |   |   |   |-- data/
|   |   |   |   |   |-- backup/
|   |   |   |   |   |-- local/
|   |   |   |   |   |-- preferences/
|   |   |   |   |   `-- repository/
|   |   |   |   |-- domain/
|   |   |   |   |   |-- model/
|   |   |   |   |   |-- repository/
|   |   |   |   |   `-- usecase/
|   |   |   |   |-- notification/
|   |   |   |   `-- ui/
|   |   |   `-- res/
|   |   `-- test/
|   |       `-- java/app/project/habitura/
|   |-- build.gradle.kts
|   `-- proguard-rules.pro
|-- gradle/wrapper/
|-- build.gradle.kts
|-- settings.gradle.kts
|-- gradle.properties
|-- local.properties
|-- gradlew
|-- gradlew.bat
`-- README.md
```

Lapisan penting:

- `data/local`: Room database, entity, DAO, dan migrasi.
- `data/preferences`: tema, onboarding, notifikasi, dan konfigurasi backup.
- `data/backup`: enkripsi, scheduler, worker, dan keamanan Android Keystore.
- `data/repository`: implementasi repository.
- `domain/usecase`: logika jadwal, statistik, streak, CSV, backup, dan restore.
- `notification`: jadwal alarm, receiver, foreground service, dan kanal notifikasi.
- `ui`: layar Compose dan ViewModel.

## Persyaratan

- Windows, Linux, atau macOS.
- Android Studio versi yang mendukung AGP 8.5.0.
- JDK 17.
- Android SDK Platform 36.
- Android Emulator atau perangkat fisik dengan Android 8.1/API 27 ke atas.
- Internet saat sinkronisasi Gradle pertama kali atau saat dependency belum tersedia.

Catatan: folder `local.properties` berisi lokasi SDK lokal dan seharusnya tidak dibagikan atau disimpan sebagai konfigurasi lintas mesin.

## Menjalankan Proyek

### Melalui Android Studio

1. Buka Android Studio.
2. Pilih **Open** dan pilih folder `Habitura`.
3. Pastikan JDK yang dipakai adalah JDK 17.
4. Pastikan SDK Platform 36 sudah terpasang.
5. Jalankan **Gradle Sync**.
6. Hubungkan perangkat atau jalankan emulator API 27 atau lebih baru.
7. Pilih konfigurasi `app`, lalu tekan **Run**.

### Melalui Terminal Windows

Dari folder proyek:

```bat
gradlew.bat assembleDebug
```

Kemudian pasang output APK:

```bat
gradlew.bat installDebug
```

Menggunakan Gradle langsung:

```bat
gradlew.bat app:installDebug
```

## Build dan Pengujian

### Menjalankan Unit Test

```bat
gradlew.bat test
```

Atau hanya unit test varian debug:

```bat
gradlew.bat testDebugUnitTest
```

### Membuat APK Debug

```bat
gradlew.bat assembleDebug
```

APK hasil build berada di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Membuat APK Release

Konfigurasi signing release belum disediakan di proyek. Untuk build release, tambahkan keystore dan konfigurasi signing pada `app/build.gradle.kts` atau Gradle properties secara aman:

```bat
gradlew.bat assembleRelease
```

### Unit Test yang Tersedia

Proyek memiliki empat kelas unit test:

- `AlarmCycleTest`: siklus dan penjadwalan alarm.
- `BackupCryptoTest`: enkripsi/dekripsi backup.
- `CsvExportTest`: format dan keamanan CSV.
- `HabitRulesTest`: jadwal, completion, dan streak.

## Backup dan Restore

### Backup Manual

1. Buka **Pengaturan**.
2. Pilih folder tujuan melalui **Pilih Ulang Folder Backup** atau **Backup Sekarang**.
3. Masukkan passphrase.
4. Habitura membuat file backup `.hab` berisi JSON yang dienkripsi.

Nama file manual dibuat berdasarkan tanggal dan waktu.

### Backup Otomatis

1. Aktifkan switch **Backup: Automatic**.
2. Pilih folder backup.
3. Masukkan dan konfirmasi passphrase.
4. WorkManager menjadwalkan backup berkala setiap 24 jam dengan syarat baterai tidak lemah.

Backup otomatis:

- Menggunakan nama `habitura-auto-YYYY-MM-DD.hab`.
- Menimpa file backup dengan nama tanggal yang sama.
- Menghapus file otomatis yang lebih lama dari 30 hari.
- Mengunci kunci enkripsi menggunakan Android Keystore.

### Restore

1. Buka **Pengaturan**.
2. Pilih **Restore Data**.
3. Pilih file backup `.hab`.
4. Masukkan passphrase yang digunakan saat backup.
5. Data hanya dipulihkan setelah file berhasil dibaca, diverifikasi, dan didekripsi.

Isi backup mencakup:

- Tema gelap.
- Status notifikasi.
- Semua habit.
- Semua riwayat penyelesaian.

Restore mengganti isi data habit dan log yang ada.

### Mekanisme Enkripsi

Data backup menggunakan:

- PBKDF2-HMAC-SHA256 untuk turunan kunci.
- AES-256-GCM untuk enkripsi.
- HMAC-SHA256 sebagai pemeriksaan integritas tambahan.
- 100.000 iterasi secara default.
- Ukuran maksimum file backup 10 MB.

Passphrase tidak disimpan sebagai teks biasa dalam backup manual. Untuk restore, passphrase harus diingat atau disimpan dengan aman oleh pengguna.

### Ekspor CSV

Ekspor CSV menghasilkan satu baris per catatan penyelesaian dengan kolom:

```text
date,habit,category,note
```

File menggunakan BOM UTF-8 agar dapat dibaca lebih baik oleh Excel dan karakter yang berpotensi dianggap formula diberi prefiks apostrof untuk mitigasi risiko.

## Izin Android

| Izin | Tujuan |
| --- | --- |
| `POST_NOTIFICATIONS` | Menampilkan notifikasi pengingat |
| `SCHEDULE_EXACT_ALARM` | Menjadwalkan alarm presisi |
| `USE_EXACT_ALARM` | Menggunakan alarm tepat waktu |
| `RECEIVE_BOOT_COMPLETED` | Menjadwalkan ulang pengingat setelah boot |
| `WAKE_LOCK` | Menjaga proses alarm/notifikasi tetap berjalan |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Mengurangi gangguan pengingat saat aplikasi ditutup |
| `FOREGROUND_SERVICE` | Menjalankan alarm suara sebagai foreground service |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Pemutaran suara alarm |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Menjaga pengingat dan alarm habit aktif |

Izin notifikasi bersifat dinamis pada Android 13 ke atas. Alarm presisi dapat menurun menjadi jadwal biasa jika izin tidak diberikan; hasilnya dapat terlambat beberapa menit.

## Privasi dan Penyimpanan

- Data habit disimpan lokal dalam database Room `habitura.db`.
- Preferensi disimpan dalam DataStore Preferences.
- Nama pengguna untuk sapaan Home juga disimpan dalam DataStore Preferences.
- Aplikasi tidak mengirim data habit ke server.
- Aplikasi tidak membutuhkan akun atau login.
- Android backup bawaan dinonaktifkan melalui `android:allowBackup="false"`.
- Backup terenkripsi hanya ditulis ke lokasi yang dipilih pengguna.
- Kunci backup otomatis dilindungi oleh Android Keystore.

Menghapus data aplikasi atau melakukan uninstall dapat menghapus database, preferensi, dan akses ke backup dalam penyimpanan aplikasi. Backup yang sudah dipindahkan ke folder pengguna tetap berada di folder tersebut.

## Keterbatasan dan Catatan

- Tidak ada sinkronisasi cloud atau akun lintas perangkat.
- Tidak ada PDF export, tantangan, atau sistem badge pada versi ini.
- Teks antarmuka belum dipindahkan seluruhnya ke `strings.xml`.
- Mengubah jadwal dapat memengaruhi perhitungan riwayat lama dan statistik.
- Mengaktifkan kembali habit yang diarsipkan dapat membuat masa arsip ikut dipertimbangkan pada perhitungan jadwal tertentu.
- Tanpa izin alarm presisi, pengingat dapat terlambat atau terlewat saat aplikasi ditutup.
- Efektivitas pengingat bergantung pada pengaturan penghemat baterai, mode tidur, pembatasan latar belakang, OEM, dan status izin perangkat.
- Alarm foreground dan pengingat perlu diuji pada perangkat fisik karena hasil Android Emulator bisa berbeda.
- Backup otomatis WorkManager dapat menunggu constraint baterai atau jadwal OS.

## Pemecahan Masalah

### Gradle Sync Gagal

1. Pastikan JDK 17 dipilih pada Android Studio.
2. Pastikan SDK Platform 36 tersedia.
3. Aktifkan internet untuk dependency pertama kali.
4. Jalankan:

   ```bat
   gradlew.bat --stop
   gradlew.bat clean
   gradlew.bat assembleDebug
   ```

### `local.properties` Tidak Ditemukan atau SDK Tidak Terbaca

Buat atau ubah `local.properties` pada root proyek:

```properties
sdk.dir=C:\\Users\\NamaPengguna\\AppData\\Local\\Android\\Sdk
```

Ganti `NamaPengguna` dengan nama pengguna Windows yang digunakan.

### Pengingat Tidak Berbunyi

- Pastikan pengingat global aktif.
- Pastikan pengingat habit aktif.
- Berikan izin notifikasi.
- Aktifkan alarm presisi jika ingin jadwal lebih akurat.
- Pilih **Abaikan penghemat baterai** pada pengaturan aplikasi.
- Periksa pengaturan alarm/notifikasi Android dan mode Jangan Ganggu.
- Pada beberapa perangkat, batasi aplikasi hanya saat diperlukan untuk melihat apakah pembatas OEM memengaruhi alarm.

### Restore Gagal

- Pastikan file berasal dari backup Habitura.
- Pastikan passphrase benar.
- Pastikan file tidak rusak atau dimodifikasi.
- Pastikan ukuran file tidak melebihi 10 MB.
- Restore tidak mengubah database sebelum file berhasil didekripsi dan divalidasi.

### Build Berhasil tetapi Aplikasi Tidak Terpasang

Periksa apakah versi lama terpasang dengan application ID dan signing berbeda. Setelah memastikan tidak ada kebutuhan data lama, hapus versi lama dari perangkat lalu pasang kembali `app-debug.apk`.
