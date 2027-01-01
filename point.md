# Catatan Diskusi: Habitura

## Cara melanjutkan di akun lain
Unggah `point.md`, `Habitura.zip`, dan blueprint, lalu tulis: "Baca point.md dan lanjutkan proyek. Perbarui point.md di setiap balasan."

## Sesi 1 (22 Des 2026)
### Point 1: Permintaan
- Baca blueprint, pahami, dan eksekusi.
- Aturan: setiap point diskusi dicatat di point.md, terutama sebelum limit token. Sisa token tidak bisa dipantau, jadi file diperbarui di setiap balasan.

### Point 2: Yang sudah dibuat (Habitura.zip)
- Gradle Kotlin DSL, wrapper 8.13, font Plus Jakarta Sans.
- Room (habits, habit_logs, unique index), DataStore, repository, MVVM.
- Layar: splash, onboarding, home, daftar (aktif/arsip), detail, form tambah/edit, kalender, statistik, pengaturan.
- Pengingat AlarmManager + penjadwalan ulang setelah boot.
- Backup/restore JSON, tema gelap.
- Unit test aturan jadwal, streak, completion rate.

### Point 3: Keputusan / asumsi
- AGP 8.13.0, Kotlin 2.0.21, KSP 2.0.21-1.0.28, Compose BOM 2024.12.01, compileSdk/targetSdk 36 (syarat Google Play), minSdk 27.
- Harian = hari terpilih. Mingguan = N kali per minggu di hari bebas; hari terpilih hanya untuk pengingat; streak dihitung per minggu.
- Hari ini yang belum selesai tidak memutus streak. Riwayat tanggal lalu (sejak habit dibuat) boleh dicentang.
- Alarm presisi jika diizinkan; jika tidak, alarm biasa (bisa terlambat). WorkManager tidak dipakai.
- Grafik digambar dengan Compose (tanpa Vico). Perhitungan statistik di `domain/usecase/HabitRules.kt` (tanpa StatisticsRepositoryImpl).

### Point 4: Status verifikasi
- 7 tes logika LULUS (dikompilasi dengan kotlinc dan pengganti JUnit sederhana).
- BELUM: build Android (tidak ada Android SDK di lingkungan Claude), uji di perangkat, tes DAO, tes ViewModel, instrumented test.

### Point 5: Keterbatasan
- Mengubah jadwal ikut mengubah perhitungan riwayat lama.
- Mengaktifkan kembali arsip membuat masa arsip ikut terhitung.
- Teks UI masih ditulis langsung di Kotlin (belum strings.xml).
- Ekspor CSV/PDF, tantangan, dan badge belum dibuat.

### Point 6: Langkah berikutnya
1. Buka di Android Studio, Gradle Sync, Run. Kirim pesan error bila ada.
2. Jalankan skenario uji bagian 13 blueprint di perangkat (terutama notifikasi dan restart).
3. Screenshot untuk penyempurnaan tampilan.

## Sesi 2 (22 Des 2026)
### Point 7: Permintaan "lanjutkan"
- Android SDK tetap tidak tersedia, jadi dikerjakan hal yang bisa diperiksa tanpa SDK. Kode ditinjau ulang dengan membacanya (bukan build).

### Point 8: Perubahan
- Baru: ekspor riwayat ke CSV (Pengaturan > Ekspor CSV). Logika di `domain/usecase/CsvExport.kt`, tes di `CsvExportTest.kt`. Ekspor PDF belum ada.
- Perbaikan: restore kini menolak jam/menit pengingat dan target mingguan di luar rentang (sebelumnya bisa membuat crash).

### Point 9: Verifikasi
- 9 tes logika LULUS (kotlinc 2.0.21, pengganti JUnit sederhana).
- Kode UI dan data yang diubah BELUM dikompilasi. Build Android dan uji perangkat masih BELUM.

### Point 10: Masalah yang ditemukan, belum diperbaiki
- Tanpa izin alarm presisi, pengingat yang tertunda bisa hilang untuk hari itu jika aplikasi dibuka setelah jamnya tetapi sebelum notifikasi muncul (penjadwalan ulang menimpa alarm lama). Uji di perangkat dulu.

### Point 11: Langkah berikutnya
1. Gradle Sync, `gradlew test`, lalu Run. Kirim pesan error bila ada.
2. Uji: skenario bagian 13 blueprint, Ekspor CSV, pengingat tanpa alarm presisi (Point 10).
3. Setelah build berhasil: strings.xml, tes DAO dan ViewModel, ekspor PDF/tantangan/badge bila diinginkan.
