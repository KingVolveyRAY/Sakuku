<div align="center">

<img src="docs/media/sakuku-logo.png" alt="Logo SakuKu" width="96" />

# SakuKu

**Aplikasi Pencatatan Uang Pribadi Android yang Cepat (< 3 Detik), 100% Offline-First, & Tanpa Iklan**

<p>
  <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/releases/SakuKu-v1.1.0.apk">
    <img src="https://img.shields.io/badge/Download_APK-v1.1.0_(2.31_MB)-047857?style=for-the-badge&logo=android&logoColor=white" alt="Download SakuKu v1.1.0 APK" />
  </a>
  <a href="#versi-web--pwa-macos-ios--desktop">
    <img src="https://img.shields.io/badge/Web_PWA-v1.1.0_Liquid_Glass-0F172A?style=for-the-badge&logo=apple&logoColor=34D399" alt="SakuKu PWA v1.1.0 Liquid Glass untuk macOS & iOS" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B_(API_26--36)-0F172A?style=for-the-badge&logo=android&logoColor=34D399" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.21" />
  <img src="https://img.shields.io/badge/GSAP_%2B_Motion_%2B_Lenis-PWA_v1.1.0-059669?style=for-the-badge&logo=greensock&logoColor=white" alt="GSAP Motion Lenis" />
</p>

<p>
  <a href="#hasil-jadi--video-demo">Hasil Jadi & Video</a> ·
  <a href="#galeri-tampilan-aplikasi">Galeri Layar</a> ·
  <a href="#fitur-utama">Fitur Utama</a> ·
  <a href="#tech-stack--dependensi">Tech Stack</a> ·
  <a href="#arsitektur--skema-database">Arsitektur</a> ·
  <a href="#download--instalasi-apk">Download APK</a> ·
  <a href="#versi-web--pwa-macos-ios--desktop">PWA (macOS & iOS)</a> ·
  <a href="#build-lokal--pengujian">Build Lokal</a>
</p>

<br />

<img src="docs/media/sakuku-hero-showcase.png" alt="SakuKu UI Showcase - Light & OLED Dark Mode" width="100%" />

</div>

---

**SakuKu** (`com.sakuku.app`) adalah aplikasi pencatatan keuangan pribadi berbasis Android native yang dirancang agar pencatatan arus kas harian (pengeluaran, pemasukan, dan pindah saldo antar dompet) selesai dalam hitungan detik. Seluruh data tersimpan aman di perangkat pengguna lewat **Room SQLite** tanpa akun cloud, tanpa iklan, dan tanpa pelacakan eksternal.

---

## Hasil Jadi & Video Demo

Berikut pratinjau langsung hasil jadi aplikasi SakuKu yang dibagi menjadi 3 bagian fitur utama. Klik tautan di bawah masing-masing pratinjau untuk memutar video HD (`.mp4` dengan audio):

<table>
  <thead>
    <tr>
      <th align="center" width="33%">Part 1 · Catat Cepat (&lt; 3 Detik)</th>
      <th align="center" width="33%">Part 2 · Siklus Gajian & Anggaran</th>
      <th align="center" width="33%">Part 3 · Offline, Biometrik & Backup</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center">
        <a href="docs/media/videos/part-1-catat-cepat.mp4">
          <img src="docs/media/part-1-catat-cepat.gif" alt="Demo Part 1 - Catat Cepat SakuKu" width="260" />
        </a>
      </td>
      <td align="center">
        <a href="docs/media/videos/part-2-siklus-gajian.mp4">
          <img src="docs/media/part-2-siklus-gajian.gif" alt="Demo Part 2 - Siklus Gajian & Anggaran SakuKu" width="260" />
        </a>
      </td>
      <td align="center">
        <a href="docs/media/videos/part-3-offline-privasi.mp4">
          <img src="docs/media/part-3-offline-privasi.gif" alt="Demo Part 3 - Offline, Biometrik & Backup SakuKu" width="260" />
        </a>
      </td>
    </tr>
    <tr>
      <td valign="top">
        <strong>Alur Utama &lt; 3 Detik:</strong><br />
        Tap <code>+ Catat</code>, pilih preset 1-tap (<code>Kopi · Rp 18.000</code>), simpan transaksi atomik, saldo langsung terbarui dengan opsi <code>Urungkan</code>.<br /><br />
        <a href="docs/media/videos/part-1-catat-cepat.mp4"><strong>Putar Part 1 (.mp4)</strong></a> ·
        <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/docs/media/videos/part-1-catat-cepat.mp4">Unduh</a>
      </td>
      <td valign="top">
        <strong>Kontrol Siklus & Anggaran:</strong><br />
        Atur tanggal gajian custom (<code>1..28</code>), pantau proporsi pengeluaran kategori, peringatan otomatis <code>80%</code>, dan <code>Privacy Blur</code> sekali tap.<br /><br />
        <a href="docs/media/videos/part-2-siklus-gajian.mp4"><strong>Putar Part 2 (.mp4)</strong></a> ·
        <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/docs/media/videos/part-2-siklus-gajian.mp4">Unduh</a>
      </td>
      <td valign="top">
        <strong>Privasi & Portabilitas Lokal:</strong><br />
        Tampilan OLED Dark Mode, kunci sidik jari / PIN perangkat (<code>BiometricPrompt</code>), Export CSV, serta Backup & Restore JSON tervalidasi.<br /><br />
        <a href="docs/media/videos/part-3-offline-privasi.mp4"><strong>Putar Part 3 (.mp4)</strong></a> ·
        <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/docs/media/videos/part-3-offline-privasi.mp4">Unduh</a>
      </td>
    </tr>
  </tbody>
</table>

---

## Galeri Tampilan Aplikasi

Tersedia dalam **Light Mode** (`#F8FAFC`) dan **OLED Dark Mode** (`#0B1120`) dengan kontras tinggi (WCAG AA >= 4.5:1) dan angka tabular (`tnum`) agar nominal Rupiah selalu sejajar vertikal.

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/media/screen-beranda-light.png" alt="Beranda Light Mode" width="200" /><br />
      <sub><strong>Beranda & Multi-Dompet</strong><br />Ringkasan saldo & arus kas siklus</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-catat-cepat.png" alt="Sheet Catat Transaksi Cepat" width="200" /><br />
      <sub><strong>Catat Transaksi Cepat</strong><br />Template 1-tap & validasi inline</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-siklus-gajian.png" alt="Pengaturan Siklus Gajian Custom" width="200" /><br />
      <sub><strong>Siklus Gajian Custom</strong><br />Pilih tanggal awal siklus 1..28</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-anggaran.png" alt="Anggaran dan Proporsi Pengeluaran" width="200" /><br />
      <sub><strong>Anggaran & Proporsi</strong><br />Peringatan 80% & sisa limit</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="docs/media/screen-privacy-blur.png" alt="Mode Privacy Blur Saldo" width="200" /><br />
      <sub><strong>Privacy Blur Saldo</strong><br />Samarkan nominal di tempat umum</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-lock-biometrik.png" alt="Kunci Biometrik Android" width="200" /><br />
      <sub><strong>Kunci Biometrik / PIN</strong><br />Proteksi akses saat app dibuka</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-dark-beranda.png" alt="Beranda OLED Dark Mode" width="200" /><br />
      <sub><strong>OLED Dark Mode</strong><br />Nyaman dipakai malam hari</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-backup-restore.png" alt="Validasi Restore Backup JSON" width="200" /><br />
      <sub><strong>Backup & Restore JSON</strong><br />Pratinjau skema sebelum pulihkan</sub>
    </td>
  </tr>
</table>

> *Catatan ilustrasi: nominal saldo, transaksi contoh, dan jumlah data pada pratinjau visual merupakan data simulasi untuk keperluan demonstrasi antarmuka.*

---

## Fitur Utama (`v1.1.0`)

- **Desain Liquid Glass & Interaksi Halus (Baru di `v1.1.0`):**
  - Seluruh komponen antarmuka (topbar, kartu saldo, kartu dompet, baris transaksi, anggaran, pengaturan, modal, dan dock navigasi bawah mengambang) menggunakan material **Liquid Glass** adaptif di tema **Terang** dan **Gelap OLED** dengan kontras tetap >= 4.5:1.
  - Di versi **PWA (`pwa/`)**: ditenagai **GSAP `3.15.1` + ScrollTrigger** untuk animasi judul muncul per kata saat di-scroll, **Motion `15.0.2`** untuk animasi spring masuk kartu & hover tilt/sheen, serta **Lenis `1.3.30`** untuk smooth scrolling yang tersinkronisasi penuh dengan GSAP ticker.
  - Di versi **Android Native (`app/`)**: dilengkapi `LiquidGlassBackdrop`, `LiquidGlassCard` (animasi spring masuk & tekan), serta `WordRevealHeading` di Jetpack Compose.
- **Catat Transaksi Cepat (`< 3 Detik`):** Mendukung pengeluaran (`EXPENSE`), pemasukan (`INCOME`), dan pindah saldo antar dompet (`TRANSFER`) menggunakan tipe data integer `Long` Rupiah yang presisi tanpa error pembulatan floating-point.
- **Template Catat Cepat (Quick Presets):** Tombol pintas 1-tap pada lembar `+ Catat` untuk pengeluaran rutin (bawaan: `Kopi`, `Makan Siang`, `Parkir`, dapat ditambah atau dihapus bebas).
- **Manajemen Multi-Dompet:** Seed awal `Tunai`, `Rekening Bank`, dan `E-Wallet` lengkap dengan kalkulasi saldo konsisten dan fitur `soft-archive` agar riwayat transaksi lama tetap utuh.
- **Riwayat & Filter Lengkap:** Pengelompokan transaksi per tanggal (`Hari Ini`, `Kemarin`, tanggal lengkap), pencarian teks catatan/kategori/dompet, serta filter tipe dan dompet.
- **Siklus Gajian Custom (`1..28`) & Anggaran:** Laporan Beranda, Riwayat, dan Anggaran otomatis mengikuti tanggal gajian pengguna, disertai grafik proporsi pengeluaran dan indikator status eksplisit (`Aman < 80%`, `Peringatan 80–99%`, `Melebihi Batas >= 100%`).
- **Privasi & Keamanan Lokal:**
  - **Privacy Blur (`Rp ••••••`):** Samarkan seluruh nominal saldo hanya dengan satu ketukan ikon mata.
  - **Biometric Lock:** Perlindungan opsional memakai sidik jari atau kunci layar perangkat melalui `BiometricPrompt`.
  - **Portabilitas Data:** `Export CSV` (dilengkapi proteksi formula injection) serta `Backup & Restore JSON` skema v1 dengan validasi integritas sebelum menimpa database.

---

## Tech Stack & Dependensi

Seluruh aplikasi dibangun native Android tanpa WebView atau layanan cloud pihak ketiga:

| Lapisan | Teknologi & Versi | Peran di SakuKu |
|---|---|---|
| **Bahasa** | `Kotlin 2.1.21` (JVM 17) | Bahasa utama seluruh layer aplikasi & domain |
| **UI & Desain** | `Jetpack Compose` (BOM `2025.05.00`) · `Material 3` · `Material Icons Extended` | Antarmuka deklaratif edge-to-edge dengan tema Light & OLED Dark |
| **State & Lifecycle** | `Lifecycle Runtime & ViewModel Compose 2.9.0` · `Activity Compose 1.10.1` · `Navigation Compose 2.9.0` | Unidirectional Data Flow (`StateFlow` + `Channel` one-off UI events) |
| **Database Lokal** | `Room 2.7.1` (SQLite) · `KSP 2.1.21-2.0.1` | Penyimpanan lokal offline-first, ekspor skema v1, dan mutasi `@Transaction` atomik |
| **Preferensi** | `Jetpack DataStore Preferences 1.1.7` | Menyimpan tema, tanggal mulai gajian, privacy blur, lock, dan dompet terakhir |
| **Keamanan Lokal** | `AndroidX Biometric 1.1.0` · `Fragment KTX 1.8.6` | Autentikasi `BIOMETRIC_STRONG` / `DEVICE_CREDENTIAL` saat membuka aplikasi |
| **Serialisasi** | `Kotlinx Serialization JSON 1.8.1` | Encoding & validasi struktur Backup JSON v1 (batas proteksi 10 MB) |
| **Testing** | `JUnit 4.13.2` · `Kotlinx Coroutines Test 1.10.2` | Unit test kalkulasi saldo, siklus gajian, validasi form, CSV & round-trip JSON |
| **Build & SDK** | `AGP 8.10.0` · `Gradle 8.14.3` · `Compile SDK 36` · `Target SDK 35` · `Min SDK 26` | Build release dengan R8 minify & resource shrinking (~2,31 MB APK) |
| **Web / PWA (`pwa/`)** | `HTML5` · `CSS3 Liquid Glass` · `Vanilla ES Modules` · `IndexedDB` · `Service Worker` | Aplikasi offline-first untuk macOS, iOS Safari, dan browser desktop (kompatibel JSON v1) |
| **Animasi & Scroll PWA** | `GSAP 3.15.1` (`ScrollTrigger`) · `Motion 15.0.2` · `Lenis 1.3.30` (lokal di `pwa/vendor/`) | Word-by-word title reveal saat scroll, spring card enter/hover, & smooth scroll 100% offline |

---

## Arsitektur & Skema Database

SakuKu menerapkan arsitektur **Single-Activity + UDF (Unidirectional Data Flow)** dengan pemisahan antara lapisan data lokal, kalkulasi domain murni yang mudah diuji, dan layar Compose:

```text
app/src/main/java/com/sakuku/app/
├── MainActivity.kt                  # Host FragmentActivity, BiometricPrompt, Storage Access Picker
├── SakuKuApp.kt                     # Dependency wiring (Database, DataStore, Repository)
├── data/
│   ├── local/                       # Room Database (v1), DAO, dan 5 Entity SQLite
│   ├── preferences/                 # UserPreferencesRepository (Jetpack DataStore)
│   ├── backup/                      # BackupModels & BackupService (JSON v1 + Export CSV)
│   └── repository/                  # SakuKuRepository (validasi batas sistem & mutasi atomik)
├── domain/
│   ├── FinanceCalculator.kt         # Kalkulasi saldo dompet, breakdown kategori, & status anggaran
│   ├── PaydayCycle.kt               # Perhitungan rentang periode siklus gajian (tgl 1..28)
│   └── MoneyFormatter.kt            # Format Rupiah tabular, parsing aman, & mode samarkan
└── ui/
    ├── MainViewModel.kt             # StateFlow gabungan & channel aksi UI
    ├── theme/                       # 3-layer Design Tokens (Light/Dark, Radius, Spacing, tnum)
    ├── components/                  # TransactionRow, CategoryBreakdownCard, StateViews, IconCatalog
    └── screens/                     # Beranda, Riwayat, Anggaran, Pengaturan, TransactionSheet, LockScreen
```

### Skema Database Lokal (`sakuku.db` - Room v1)

| Tabel | Kegunaan | Catatan Integritas |
|---|---|---|
| `wallets` | Menyimpan daftar dompet (`CASH`, `BANK`, `EWALLET`) | Mendukung `is_archived` agar riwayat lama tetap aman |
| `categories` | Kategori pemasukan & pengeluaran default maupun kustom | Terdiri dari 11 kategori seed awal + kategori kustom pengguna |
| `transactions` | Catatan `INCOME`, `EXPENSE`, dan `TRANSFER` | Nominal `INTEGER` (`Long`), indeks `occurred_at`, `soft-delete` (`deleted_at`) |
| `budgets` | Batas anggaran bulanan per kategori | Unique constraint per `(category_id, month_key)` |
| `quick_presets` | Daftar tombol pintas 1-tap untuk catat cepat | Terhubung ke kategori & dompet default untuk input instan |

---

## Download & Instalasi APK

File APK rilis terbaru (`v1.1.0`, `versionCode 2`) sudah ditandatangani dan siap langsung dipasang di perangkat Android (`Android 8.0 / API 26` ke atas):

- **[Download SakuKu v1.1.0 (.apk)](https://github.com/KingVolveyRAY/Sakuku/raw/main/releases/SakuKu-v1.1.0.apk)** (~2,31 MB)
- File rilis juga tersimpan di repositori pada [`releases/SakuKu-v1.1.0.apk`](releases/SakuKu-v1.1.0.apk).

### Cara Memasang di HP Android
1. **Langsung dari HP:** Unduh file `.apk` di atas, buka file dari notifikasi atau File Manager, lalu izinkan pemasangan dari sumber tidak dikenal (*Install unknown apps*).
2. **Lewat USB / ADB (dari PC):**
   ```powershell
   adb install -r releases/SakuKu-v1.1.0.apk
   ```

---

## Versi Web / PWA (macOS, iOS & Desktop)

SakuKu juga tersedia sebagai **Progressive Web App (PWA)** offline-first di folder [`pwa/`](pwa/) tanpa ketergantungan build atau server backend:
- Penyimpanan lokal di **IndexedDB**, cache offline lewat **Service Worker** (`pwa/sw.js`), kunci **PIN lokal**, mode **Terang & Gelap OLED**, serta **Export CSV & Backup/Restore JSON v1** yang formatnya kompatibel penuh dengan versi Android.
- Workflow otomatis [`.github/workflows/deploy-pages.yml`](.github/workflows/deploy-pages.yml) siap mempublikasikan folder `pwa/` ke **GitHub Pages** (`https://kingvolveyray.github.io/Sakuku/`). *(Pastikan di GitHub repository **Settings → Pages → Source** diset ke **GitHub Actions**).*

### Cara Memasang di macOS & iPhone / iPad
1. Buka URL GitHub Pages (`https://kingvolveyray.github.io/Sakuku/`) atau jalankan secara lokal:
   ```powershell
   python -m http.server 8080 --directory pwa
   ```
2. **Di macOS (Safari):** Klik menu **File → Add to Dock** (atau tombol *Install* di Chrome/Edge) untuk membuka SakuKu sebagai aplikasi desktop tersendiri.
3. **Di iPhone / iPad (Safari):** Tap tombol **Bagikan (Share)** → **Tambah ke Layar Utama (Add to Home Screen)** agar muncul sebagai ikon aplikasi di layar utama dan tetap berjalan saat offline.

---

## Build Lokal & Pengujian

### Prasyarat
- **JDK:** 17+ (teruji berjalan di JDK 24 dengan Gradle Wrapper `8.14.3`)
- **Android SDK:** Compile SDK `36`, Min SDK `26`, Target SDK `35`
- **Node.js (opsional untuk test PWA):** 20+ (teruji pada Node `24.15.0`)

### Menjalankan Unit Test & Build APK Debug (Android)
```powershell
./gradlew testDebugUnitTest assembleDebug
```

### Menjalankan Unit Test Domain PWA
```powershell
node --test pwa/tests/finance.test.mjs
```

### Menjalankan Build Release
```powershell
./gradlew assembleRelease
```

---

## Dokumen Terkait

- [Product Requirements Document (PRD)](docs/PRD.md) - Cakupan fitur MVP, batas validasi, dan spesifikasi lokal-first
- [Panduan Desain & Token UI (DESIGN.md)](DESIGN.md) - Token warna 3-lapis, tipografi tabular, dan standar Anti-Slop UI
