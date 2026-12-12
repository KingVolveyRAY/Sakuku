<div align="center">

<img src="docs/media/sakuku-mascot-hero.png" alt="Kuku - Maskot SakuKu v2.0.0" width="112" style="border-radius:24px;" />

# SakuKu `v2.0.0`

**Asisten Keuangan Pribadi, Jadwal Kerja, Target Tabungan & Dynamic Island — Liquid Glass, 100% Offline-First, Tanpa Iklan**

<p>
  <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/releases/SakuKu-v2.0.0.apk">
    <img src="https://img.shields.io/badge/Download_APK-v2.0.0_(2.52_MB)-047857?style=for-the-badge&logo=android&logoColor=white" alt="Download SakuKu v2.0.0 APK" />
  </a>
  <a href="https://kingvolveyray.github.io/Sakuku/">
    <img src="https://img.shields.io/badge/Buka_Web_PWA-v2.0.0_Liquid_Glass-2563EB?style=for-the-badge&logo=apple&logoColor=white" alt="Buka SakuKu Web PWA v2.0.0" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B_(API_26--36)-0F172A?style=for-the-badge&logo=android&logoColor=34D399" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Dynamic_Island-Android_16_%2B_HyperOS-1D4ED8?style=for-the-badge&logo=xiaomi&logoColor=white" alt="Dynamic Island Android 16 + HyperOS" />
  <img src="https://img.shields.io/badge/GSAP_%2B_Motion_%2B_Lenis-PWA_v2.0.0-059669?style=for-the-badge&logo=greensock&logoColor=white" alt="GSAP Motion Lenis" />
</p>

<p>
  <a href="#video-penjelasan-bersuara-oleh-kuku">Video Demo Bersuara (Kuku)</a> ·
  <a href="#galeri-tampilan-v200-liquid-glass">Galeri Layar v2.0.0</a> ·
  <a href="#fitur-baru-di-v200">Fitur v2.0.0</a> ·
  <a href="#dukungan-dynamic-island--hyperos-poco--xiaomi">Dynamic Island (POCO/Xiaomi)</a> ·
  <a href="#tech-stack--dependensi">Tech Stack</a> ·
  <a href="#download--instalasi-apk">Download APK</a> ·
  <a href="#versi-web--pwa-macos-ios--desktop">PWA (macOS & iOS)</a>
</p>

<br />

<img src="docs/media/sakuku-hero-showcase.png" alt="SakuKu v2.0.0 Liquid Glass Hero Showcase bersama Maskot Kuku" width="100%" />

</div>

---

**SakuKu v2.0.0** (`com.sakuku.app`) menghadirkan lompatan besar dari pencatat uang sederhana menjadi asisten harian lengkap dengan desain **Liquid Glass** sejati (hardware backdrop blur via **Haze** di Android & frosted glass + **GSAP / Motion / Lenis** di Web PWA), **Jadwal Kerja & Pengingat Kalender + Libur Nasional Indonesia**, **Target Tabungan**, **Kartu Profil Maskot Kuku**, serta dukungan **Dynamic Island / Android 16 Live Updates / HyperOS Super Island** — semuanya tetap **100% offline lokal di SQLite & IndexedDB** tanpa cloud dan tanpa iklan.

---

## Video Penjelasan Bersuara oleh Kuku

Kenalan dengan **Kuku**, maskot Liquid Glass resmi SakuKu! Berikut 3 video demo `v2.0.0` yang dijelaskan langsung oleh Kuku dengan **narasi suara bahasa Indonesia** dan pratinjau layar interaktif. Klik pratinjau atau tautan di bawah untuk memutar video HD (`.mp4` dengan suara):

<table>
  <thead>
    <tr>
      <th align="center" width="33%">Part 1 · Liquid Glass &amp; Beranda Bento</th>
      <th align="center" width="33%">Part 2 · Jadwal &amp; Dynamic Island</th>
      <th align="center" width="33%">Part 3 · Target, Profil &amp; Offline</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center">
        <a href="docs/media/videos/part-1-liquid-glass-beranda.mp4">
          <img src="docs/media/part-1-liquid-glass-beranda.gif" alt="Part 1 - Kuku menjelaskan Liquid Glass & Beranda Bento SakuKu v2.0.0" width="260" />
        </a>
      </td>
      <td align="center">
        <a href="docs/media/videos/part-2-jadwal-dynamic-island.mp4">
          <img src="docs/media/part-2-jadwal-dynamic-island.gif" alt="Part 2 - Kuku menjelaskan Jadwal, Libur Nasional & Dynamic Island SakuKu v2.0.0" width="260" />
        </a>
      </td>
      <td align="center">
        <a href="docs/media/videos/part-3-anggaran-profil-offline.mp4">
          <img src="docs/media/part-3-anggaran-profil-offline.gif" alt="Part 3 - Kuku menjelaskan Target Tabungan, Profil & Offline SQLite SakuKu v2.0.0" width="260" />
        </a>
      </td>
    </tr>
    <tr>
      <td valign="top">
        <strong>Kuku perkenalkan desain baru v2.0.0:</strong><br />
        Liquid Glass buram asli, header atmosfer langit + matahari, Bento 2x2 ringkasan saldo &amp; rasio ketepatan, mode Gelap &amp; Terang, serta floating pill dock.<br /><br />
        <a href="docs/media/videos/part-1-liquid-glass-beranda.mp4"><strong>Putar Part 1 (.mp4 + Suara)</strong></a> ·
        <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/docs/media/videos/part-1-liquid-glass-beranda.mp4">Unduh</a>
      </td>
      <td valign="top">
        <strong>Kuku jelaskan Jadwal &amp; Super Island:</strong><br />
        Kalender bulanan interaktif + libur nasional Indonesia 2025-2027, riwayat tepat waktu/terlambat, dan pengingat Dynamic Island (Android 16 Live Update + HyperOS).<br /><br />
        <a href="docs/media/videos/part-2-jadwal-dynamic-island.mp4"><strong>Putar Part 2 (.mp4 + Suara)</strong></a> ·
        <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/docs/media/videos/part-2-jadwal-dynamic-island.mp4">Unduh</a>
      </td>
      <td valign="top">
        <strong>Kuku bahas Target, Profil &amp; Privasi:</strong><br />
        Target Tabungan, Anggaran per kategori, Kartu Profil maskot Kuku, tes Dynamic Island instan, kunci biometrik, dan Backup JSON v2 100% offline.<br /><br />
        <a href="docs/media/videos/part-3-anggaran-profil-offline.mp4"><strong>Putar Part 3 (.mp4 + Suara)</strong></a> ·
        <a href="https://github.com/KingVolveyRAY/Sakuku/raw/main/docs/media/videos/part-3-anggaran-profil-offline.mp4">Unduh</a>
      </td>
    </tr>
  </tbody>
</table>

---

## Galeri Tampilan `v2.0.0` (Liquid Glass)

Seluruh layar dirancang dengan kontras WCAG AA (>= 4.5:1), angka tabular (`tnum`), floating pill dock kaca mengambang, dan tombol aksi cepat melingkar terpisah:

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/media/screen-beranda-v2.png" alt="Beranda Liquid Glass Dark & Dynamic Island" width="205" /><br />
      <sub><strong>Beranda &amp; Dynamic Island</strong><br />Greeting, Hero jadwal, Bento 2x2</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-jadwal-v2.png" alt="Tab Jadwal Kalender & Libur Nasional" width="205" /><br />
      <sub><strong>Jadwal &amp; Libur Nasional</strong><br />Kalender interaktif + dataset 2025-2027</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-riwayat-v2.png" alt="Tab Riwayat Transaksi Liquid Glass" width="205" /><br />
      <sub><strong>Riwayat Transaksi</strong><br />Pill switch 3 segmen &amp; filter cepat</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-profil-v2.png" alt="Tab Profil Kartu Kuku & Dynamic Island" width="205" /><br />
      <sub><strong>Profil &amp; Kontrol Island</strong><br />Kartu maskot Kuku &amp; tes Super Island</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="docs/media/screen-riwayat-jadwal-v2.png" alt="Riwayat Jadwal Tepat Waktu & Terlambat" width="205" /><br />
      <sub><strong>Riwayat Jadwal Kerja</strong><br />Badge tanggal &amp; status Tepat/Terlambat</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-anggaran-v2.png" alt="Anggaran Kategori & Target Tabungan" width="205" /><br />
      <sub><strong>Anggaran &amp; Target Tabungan</strong><br />Celengan progres &amp; batas belanja</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/screen-beranda-light-v2.png" alt="Beranda Liquid Glass Mode Terang" width="205" /><br />
      <sub><strong>Mode Terang Liquid Glass</strong><br />Tetap tajam &amp; kontras di siang hari</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/media/sakuku-mascot-explain.png" alt="Maskot Kuku SakuKu" width="205" style="border-radius:20px;" /><br />
      <sub><strong>Maskot Resmi: Kuku</strong><br />Karakter pendamping SakuKu v2.0.0</sub>
    </td>
  </tr>
</table>

> *Catatan ilustrasi: nama, nominal saldo, dan jadwal contoh pada pratinjau visual merupakan data simulasi untuk demonstrasi antarmuka.*

---

## Fitur Baru di `v2.0.0`

- **Antarmuka Liquid Glass Generasi Baru:**
  - **Android Native (`app/`):** Menggunakan library **Haze (`dev.chrisbanes.haze:haze:1.6.10`)** untuk *hardware-accelerated backdrop blur* nyata pada Android 12+ (termasuk POCO F8 Pro) dengan fallback translucent otomatis untuk Android 8–11. Dilengkapi floating pill dock kaca 4 tab (`Beranda`, `Jadwal`, `Riwayat`, `Profil`) + tombol `+` kaca melingkar terpisah, header atmosfer langit, dan kartu Bento 2x2 dengan donut ring progres.
  - **Web / PWA (`pwa/`):** Ditenagai **GSAP `3.15.1` + ScrollTrigger** (animasi judul muncul per kata saat scroll), **Motion `15.0.2`** (spring masuk kartu & specular hover), serta **Lenis `1.3.30`** (smooth scrolling tersinkronisasi penuh dengan GSAP ticker).
- **Tab Jadwal Kerja, Tagihan & Hari Libur Nasional:**
  - Kalender bulanan interaktif (`Sen–Min`) dengan indikator titik berwarna untuk jadwal (`biru`), libur nasional / cuti bersama (`merah`), dan perayaan (`ungu`).
  - Dataset **Hari Libur Nasional Indonesia `2025–2027`** tertanam 100% offline dengan tombol toggle cepat.
  - Catat jadwal kerja, rapat, pengingat tagihan rutin, maupun agenda pribadi lengkap dengan jam mulai/selesai, lokasi, nominal honor/tagihan opsional, waktu pengingat (`0 / 10 / 15 / 30 / 60 menit sebelum`), serta kartu **Rasio Selesai & Sesi Selesai**.
  - Saat menandai jadwal bernominal selesai (**Selesai + Catat**), transaksi pemasukan/tagihan dapat langsung tercatat otomatis ke dompet aktif!
- **Target Tabungan (Savings Goals):**
  - Buat target dana seperti Dana Darurat, Gadget, atau Liburan, pantau persentase progres & sisa target, dan lakukan top-up tabungan langsung dari Beranda atau tab `Riwayat → Anggaran`.
- **Riwayat 3 Segmen (`Transaksi` · `Anggaran` · `Jadwal`):**
  - Semua transaksi keuangan, anggaran per kategori + target tabungan, dan riwayat jadwal kerja (filter `Semua`, `Tepat waktu`, `Terlambat`) tersusun dalam satu halaman bersih.
- **Kartu Profil Lokal & Maskot Kuku:**
  - Personalisasi nama panggilan (otomatis menyapa *"Selamat pagi/siang/sore/malam, &lt;Nama&gt;"* di Beranda), peran, mode gelap / ikuti tema sistem, Privacy Blur saldo, Biometric Lock, dan Backup JSON v2 (sepenuhnya kompatibel mundur untuk memulihkan Backup JSON v1 lama!).

---

## Dukungan Dynamic Island & HyperOS (POCO / Xiaomi)

SakuKu `v2.0.0` memakai arsitektur pengingat **3 lapis** yang dirancang khusus agar pengalaman Dynamic Island tetap terasa hidup di HP flagship Xiaomi / POCO (seperti **POCO F8 Pro** dengan HyperOS 3 / Android 16) maupun perangkat lain:

1. **Android 16 Live Updates (Native API 36):** Menggunakan `POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing(true)`, `Notification.ProgressStyle`, `setShortCriticalText()`, dan countdown chronometer (`AlarmManager` + `ReminderReceiver` + `BootReceiver`) agar pengingat jadwal dapat dipromosikan OS sebagai kapsul Live Update di status bar & lockscreen.
2. **Xiaomi HyperOS Focus / Super Island Payload (`miui.focus.param`):** Setiap notifikasi pengingat menyertakan payload JSON `param_v2` + `param_island` (`bigIslandArea`, `smallIslandArea`, `timerInfo`, `progressInfo`) untuk ekosistem HyperOS Focus Notification.
3. **In-App Interactive Dynamic Island Pill (Semua Perangkat):** Kapsul Dynamic Island interaktif langsung di bagian atas layar SakuKu (Android & PWA) dengan live countdown, tombol ekspansi, dan aksi cepat `Selesai`, `+10 mnt`, serta `Tutup`.

> **Catatan transparan untuk pengguna POCO / Xiaomi (POCO F8 Pro):** Xiaomi membatasi rendering native `miui.focus.param` di luar aplikasi yang terdaftar pada portal whitelist HyperOS Developer. Karena SakuKu didistribusikan sebagai APK independen, tampilan kapsul status bar di HyperOS dapat aktif melalui jalur **Android 16 Live Updates** atau aplikasi jembatan pihak ketiga seperti **HyperBridge** — dan kapsul Dynamic Island interaktif di dalam aplikasi selalu aktif 100%. Anda bisa langsung mengujinya dari **Profil → Tes Dynamic Island sekarang** atau ikon lonceng di Beranda.

---

## Tech Stack & Dependensi

| Lapisan | Teknologi & Versi | Peran di SakuKu v2.0.0 |
|---|---|---|
| **Bahasa** | `Kotlin 2.1.21` (JVM 17) | Bahasa utama seluruh layer Android & domain |
| **UI & Liquid Glass** | `Jetpack Compose` (BOM `2025.05.00`) · `Material 3` · `Haze 1.6.10` (`haze`, `haze-materials`) | Antarmuka deklaratif edge-to-edge + hardware backdrop blur nyata |
| **Notifikasi & Island** | `Android 16 Live Updates (API 36)` · `HyperOS miui.focus.param` · `AlarmManager` | Pengingat terjadwal, live countdown pill, & reschedule saat boot |
| **Database Lokal** | `Room 2.7.1` (SQLite, **Schema v2 + `MIGRATION_1_2`**) · `KSP 2.1.21-2.0.1` | 7 tabel SQLite lokal dengan migrasi non-destruktif dari v1 ke v2 |
| **Preferensi & Keamanan** | `DataStore Preferences 1.1.7` · `AndroidX Biometric 1.1.0` | Profil lokal, tema, siklus gajian, Dynamic Island, & kunci sidik jari/PIN |
| **Serialisasi** | `Kotlinx Serialization JSON 1.8.1` | Backup & Restore JSON v2 (kompatibel v1) + payload JSON HyperOS |
| **Testing** | `JUnit 4.13.2` · `Coroutines Test 1.10.2` · `Node Test Runner` · `Playwright` | Unit test domain Android & PWA + E2E headless Chrome offline |
| **Web / PWA (`pwa/`)** | `HTML5` · `CSS3 Liquid Glass` · `Vanilla ES Modules` · `IndexedDB v2` · `Service Worker` | Aplikasi offline-first untuk macOS, iOS Safari, & browser desktop |
| **Animasi & Scroll PWA** | `GSAP 3.15.1` (`ScrollTrigger`) · `Motion 15.0.2` · `Lenis 1.3.30` (lokal di `pwa/vendor/`) | Word-by-word heading reveal, spring card enter/hover, & smooth scroll |

---

## Arsitektur & Skema Database (`sakuku.db` - Room v2)

Upgrade dari `v1.x` ke `v2.0.0` menggunakan **`MIGRATION_1_2` non-destruktif** sehingga seluruh dompet, transaksi, anggaran, dan preset lama Anda di perangkat tetap utuh 100%:

| Tabel | Kegunaan | Catatan Integritas |
|---|---|---|
| `wallets` | Daftar dompet (`CASH`, `BANK`, `EWALLET`) | Mendukung `is_archived` agar riwayat lama tetap aman |
| `categories` | Kategori pemasukan & pengeluaran default maupun kustom | 11 kategori seed bawaan + kategori kustom pengguna |
| `transactions` | Catatan `INCOME`, `EXPENSE`, dan `TRANSFER` | Nominal `INTEGER` (`Long`), indeks `occurred_at`, `soft-delete` |
| `budgets` | Batas anggaran bulanan per kategori | Unique constraint per `(category_id, month_key)` |
| `quick_presets` | Daftar tombol pintas 1-tap untuk catat cepat | Terhubung ke kategori & dompet default |
| `schedules` *(baru v2)* | Jadwal kerja, rapat, tagihan rutin & pengingat | Indeks `date_epoch_day` & `status`, terhubung ke `AlarmManager` & Island |
| `savings_goals` *(baru v2)* | Target tabungan & celengan tujuan | Menyimpan `target_amount`, `current_amount`, dan progres |

---

## Download & Instalasi APK

File APK rilis terbaru (`v2.0.0`, `versionCode 3`) sudah ditandatangani (*signed release*) dan siap dipasang di Android (`Android 8.0 / API 26` sampai `Android 16 / API 36`):

- **[Download SakuKu v2.0.0 (.apk)](https://github.com/KingVolveyRAY/Sakuku/raw/main/releases/SakuKu-v2.0.0.apk)** (~2,52 MB)
- File rilis tersimpan di repositori pada [`releases/SakuKu-v2.0.0.apk`](releases/SakuKu-v2.0.0.apk).

### Cara Memasang di HP Android (termasuk POCO F8 Pro)
1. **Langsung dari HP:** Unduh file `.apk` di atas, buka dari File Manager, izinkan *Install unknown apps*, lalu pasang (data dari v1.x akan termigrasi otomatis).
2. **Aktifkan izin notifikasi:** Buka tab **Profil → Tes Dynamic Island sekarang** untuk memberi izin notifikasi dan langsung mencoba kapsul Dynamic Island.
3. **Lewat USB / ADB (dari PC):**
   ```powershell
   adb install -r releases/SakuKu-v2.0.0.apk
   ```

---

## Versi Web / PWA (macOS, iOS & Desktop)

SakuKu `v2.0.0` juga tersedia sebagai **Progressive Web App (PWA)** offline-first di folder [`pwa/`](pwa/) dengan fitur & tampilan Liquid Glass yang sejajar penuh dengan versi Android:
- **Live URL:** `https://kingvolveyray.github.io/Sakuku/` (dipublikasikan otomatis oleh [`.github/workflows/deploy-pages.yml`](.github/workflows/deploy-pages.yml)).
- **Di macOS (Safari):** Klik **File → Add to Dock** (atau *Install* di Chrome/Edge) untuk memasangnya sebagai aplikasi desktop standalone.
- **Di iPhone / iPad (Safari):** Tap **Bagikan (Share)** → **Tambah ke Layar Utama (Add to Home Screen)**.

---

## Build Lokal & Pengujian

```powershell
# Unit test + build release APK Android
./gradlew testDebugUnitTest assembleRelease

# Unit test domain PWA (Node 20+)
node --test pwa/tests/finance.test.mjs
```

---

## Dokumen Terkait

- [Product Requirements Document (PRD)](docs/PRD.md)
- [Panduan Desain & Token Liquid Glass (DESIGN.md)](DESIGN.md)
