# SakuKu

Aplikasi pencatatan uang pribadi berbasis Android (offline-first) yang dibangun dengan Kotlin, Jetpack Compose, Material 3, dan Room SQLite.

## Download Aplikasi (Android APK)
- **[Download SakuKu v1.0.0 (.apk)](https://github.com/KingVolveyRAY/SakuKu/raw/main/releases/SakuKu-v1.0.0.apk)** (~2,31 MB, minimal Android 8.0 / API 26)
- File APK juga tersedia langsung di folder [`releases/SakuKu-v1.0.0.apk`](releases/SakuKu-v1.0.0.apk).
- Setelah file `.apk` selesai diunduh di HP Android, buka file tersebut dan izinkan pemasangan dari sumber tidak dikenal (*Install unknown apps*).

## Fitur v1.0.0
- **Catat Transaksi Cepat:** Pengeluaran, pemasukan, dan pindah saldo antar dompet (`TRANSFER`) dengan nominal integer Rupiah yang presisi.
- **Template Catat Cepat (Quick Presets):** Tombol pintas 1-tap untuk pengeluaran harian berulang.
- **Multi-Dompet:** Kelola Tunai, Rekening Bank, dan E-Wallet lengkap dengan opsi arsip.
- **Siklus Gajian Custom & Anggaran:** Atur tanggal mulai siklus bulanan (`1..28`), pantau batas anggaran per kategori, dan lihat proporsi pengeluaran.
- **Privasi & Backup Lokal:** Mode Samarkan Saldo (`Privacy Blur`), kunci Biometrik / PIN perangkat, Export CSV, serta Backup & Restore JSON dengan validasi skema.

## Build Lokal
- **JDK:** 17+ (teruji pada JDK 24 dengan Gradle 8.14.3)
- **Android SDK:** Compile SDK 36, Min SDK 26, Target SDK 35
- Jalankan unit test dan build APK:
  ```powershell
  ./gradlew testDebugUnitTest assembleDebug
  ```

## Dokumen Terkait
- [PRD Aplikasi](docs/PRD.md)
- [Panduan Desain](DESIGN.md)
