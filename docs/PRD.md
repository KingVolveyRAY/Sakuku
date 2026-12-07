# PRD: SakuKu - Aplikasi Pencatatan Uang Pribadi (Android APK)

**Status Dokumen:** Final / Confirmed v1.1 (Siap Eksekusi)  
**Nama Aplikasi:** **SakuKu** (`com.sakuku.app`)  
**Target Platform:** Android Native APK (siap unduh dan pasang di HP pribadi)  
**Pendekatan Engineering:** Ponytail Mode (scope minimal yang tuntas, cepat dibangun, zero bloat) + Anti-Slop Mode: **DURING** (diterapkan langsung saat membangun UI)

---

## 1. Ringkasan Eksekutif & Tujuan Produk

Membangun aplikasi pencatatan keuangan pribadi berbasis Android yang ringan, cepat, berjalan 100% offline-first di perangkat pengguna, dan dapat dikompilasi menjadi file `.apk` untuk langsung dipasang di HP Anda sendiri tanpa ketergantungan server berbayar atau langganan pihak ketiga.

### Masalah yang Diselesaikan
1. Banyak aplikasi pencatatan keuangan penuh iklan, wajib login cloud, atau terlalu banyak menu sehingga pengguna malas mencatat pengeluaran harian.
2. Pengguna butuh pencatatan harian yang selesai dalam **kurang dari 3 detik** dari membuka aplikasi hingga transaksi tersimpan, dengan saldo per dompet yang selalu akurat.

### Prinsip Produk (Ponytail Guardrails)
- **Local-First & Zero Server Overhead (v1):** Semua data keuangan tersimpan aman di database SQLite lokal pada HP. Tidak ada registrasi akun, tidak ada biaya hosting, dan privasi penuh.
- **Anti-Bloat:** Hanya membangun fitur inti yang benar-benar dipakai setiap hari. Fitur kompleks diletakkan sebagai rekomendasi opsional agar waktu pengerjaan singkat dan kualitas kode terjaga.
- **Data Integrity First:** Nominal uang wajib disimpan sebagai bilangan bulat (`Long` / `INTEGER`, tanpa floating-point) dan mutasi saldo berjalan dalam transaksi database atomik.

---

## 2. Target Pengguna & Alur Utama (Core User Journey)

- **Pengguna Utama:** Individu (single user) yang ingin memantau arus kas harian (pemasukan, pengeluaran, pindah saldo) serta batas anggaran bulanan dari satu HP Android.
- **Alur Emas (< 3 Detik Catat Pengeluaran):**
  1. Buka aplikasi -> tap tombol aksi utama **`+ Catat`** di area ibu jari bawah.
  2. Ketik nominal pada keypad/input angka (otomatis terformat pemisah ribuan, misal `Rp 25.000`).
  3. Tap 1 kali untuk pilih kategori (misal `Makan & Minum`), dompet default sudah terpilih otomatis (`Tunai` / dompet terakhir).
  4. Tap **`Simpan`** -> saldo dompet langsung terbarui dan snackbar konfirmasi muncul dengan opsi **`Urungkan`**.

---

## 3. Ruang Lingkup Fitur MVP (Scope Lock)

### F1. Pencatatan Transaksi Cepat (Core CRUD)
- **Tipe Transaksi:**
  - `EXPENSE` (Pengeluaran): mengurangi saldo dompet asal.
  - `INCOME` (Pemasukan): menambah saldo dompet tujuan.
  - `TRANSFER` (Pindah Saldo): memindahkan dana antar dompet (misal Bank ke E-Wallet/Tunai) tanpa dihitung sebagai pengeluaran atau pemasukan pada laporan bulanan.
- **Field Data:** Nominal (wajib `> 0`), Kategori (wajib untuk pemasukan/pengeluaran), Dompet (wajib), Dompet Tujuan (khusus transfer, wajib berbeda dari dompet asal), Tanggal & Waktu (default waktu saat ini, bisa diubah untuk catatan susulan), Catatan singkat (opsional, maks 120 karakter).
- **Edit & Hapus:** Mendukung ubah nominal/kategori/tanggal serta hapus dengan dialog konfirmasi atau `Undo` sementara agar tidak terjadi kehilangan data tidak disengaja.

### F2. Manajemen Dompet (Multi-Wallet)
- Seed awal otomatis saat pertama kali dibuka: **Tunai**, **Rekening Bank**, **E-Wallet** (pengguna bebas tambah, ubah nama/saldo awal, atau arsipkan dompet yang tidak dipakai).
- **Kalkulasi Saldo:** Saldo dompet dihitung konsisten dari `saldo_awal + total_income - total_expense + transfer_masuk - transfer_keluar`.
- Menghapus/mengarsipkan dompet yang sudah punya riwayat transaksi tidak boleh menghilangkan histori transaksi lama (gunakan soft-archive `is_archived`).

### F3. Kategori & Anggaran Bulanan (Budgeting Ringan)
- **Kategori Default:**
  - Pengeluaran: Makan & Minum, Transportasi, Belanja, Tagihan & Utilitas, Kesehatan, Hiburan, Lainnya.
  - Pemasukan: Gaji, Usaha/Sampingan, Bonus/Hadiah, Lainnya.
  - Pengguna bisa menambah/mengubah kategori kustom.
- **Batas Anggaran Bulanan (Per Kategori):**
  - Pengguna dapat memasang batas nominal bulanan untuk kategori pengeluaran tertentu.
  - Indikator status menggunakan progress bar + angka persentase eksplisit (tidak mengandalkan warna saja):
    - Aman: `< 80%`
    - Peringatan: `80% - 99%`
    - Melebihi Batas: `>= 100%`

### F4. Ringkasan Dashboard & Riwayat Terfilter
- **Beranda:**
  - Kartu/blok fokus utama: **Total Saldo Gabungan** + ringkasan arus kas bulan berjalan (**Masuk**, **Keluar**, **Selisih Bersih**).
  - Daftar saldo cepat per dompet aktif.
  - 5 transaksi terakhir dengan akses langsung ke riwayat lengkap.
- **Analisis Ringkas:**
  - Grafik proporsi pengeluaran bulan terpilih (maksimal 5 kategori terbesar + kategori gabungan `Lainnya`, dipadukan dengan daftar persentase & nominal agar terbaca presisi).
  - Perbandingan total pemasukan vs pengeluaran per bulan.
- **Riwayat & Pencarian:**
  - Daftar transaksi dikelompokkan per tanggal, menggunakan virtualized list (`LazyColumn` atau `FlatList`) agar tetap lancar untuk ribuan transaksi.
  - Filter berdasarkan: Bulan/Periode, Tipe transaksi, Dompet, Kategori, dan pencarian teks catatan.

### F5. Backup, Export/Import & Privasi Lokal
- **Export CSV:** Menghasilkan file `.csv` berisi riwayat transaksi agar mudah dibuka di Excel atau Google Sheets.
- **Backup & Restore JSON:** Ekspor seluruh database (`wallets`, `categories`, `transactions`, `budgets`) ke 1 file `.json` melalui Android Storage Picker (bisa disimpan ke folder Downloads atau Google Drive) serta fitur Restore dengan validasi struktur file dan ringkasan pratinjau sebelum memulihkan data.
- **Kunci Privasi (Opsional Ringan):** Opsi mengaktifkan kunci aplikasi saat dibuka menggunakan Biometrik perangkat (`BiometricPrompt`) atau PIN lokal.

### Fitur Tambahan Terkonfirmasi Masuk v1 (Paket Praktis)
Selain F1 sampai F5 di atas, 3 fitur berikut resmi dikunci ke dalam rilis v1:
- **F6 (R4) Template Catatan Cepat (Quick Presets):** Tombol pintas 1-tap di lembar `+ Catat` untuk pengeluaran rutin yang nominal/kategorinya sering berulang (pengguna bisa tambah/hapus preset sendiri).
- **F7 (R5) Tanggal Awal Siklus Gajian Custom:** Pengaturan tanggal mulai siklus bulanan (`1..28`, default `1`), sehingga ringkasan Beranda, Riwayat periode berjalan, dan Anggaran otomatis menghitung dari tanggal siklus gajian pengguna.
- **F8 (R7) Privacy Blur Saldo (Mode Samarkan):** Tombol ikon mata di kartu saldo Beranda (dan tersimpan di preferensi lokal) untuk menyamarkan angka saldo (`Rp ••••••`) saat membuka aplikasi di tempat umum.

### Out-of-Scope di v1 (Sengaja Dipangkas Sesuai Ponytail)
- Server cloud, autentikasi email/OTP, dan sinkronisasi multi-user.
- Transaksi berulang terjadwal (R1), pengingat notifikasi harian (R2), target tabungan/sinking fund (R3), home screen widget (R6), dan parser teks lokal (R8) ditunda ke v1.1+.
- Scan struk OCR AI atau pembacaan notifikasi SMS/M-Banking otomatis (rawan gagal format antar bank dan butuh izin sistem sensitif).
- Pelacakan portofolio saham/kripto dan multi-mata uang live FX.

---

## 4. Arsitektur Teknis: Frontend, Backend & Build APK

### 4.1 Hasil Pengecekan Lingkungan Laptop Anda Saat Ini
Sebelum memilih stack, lingkungan lokal sudah diverifikasi:
- **Node.js, npm, npx:** Sudah terpasang.
- **Java JDK 24:** Sudah terpasang (`C:\Program Files\Java\jdk-24`). *Catatan teknis kritis: Gradle Wrapper wajib memakai versi **>= 8.14** agar kompatibel berjalan di atas JDK 24.*
- **Android SDK:** Sudah terpasang di `%LOCALAPPDATA%\Android\Sdk` lengkap dengan `platforms/android-36`, `android-37.0`, `build-tools/36.0.0` & `36.1.0`, dan `platform-tools/adb.exe`.
- **`android` CLI & Gradle global:** Belum terpasang (opsional; proyek Android menggunakan `./gradlew` mandiri dan `adb.exe` sudah tersedia).

### 4.2 Stack Implementasi Terkonfirmasi: Opsi A (Native Android)

Dipilih oleh pengguna untuk rilis v1 agar menghasilkan `.apk` Android paling ringan, cepat, dan terintegrasi langsung dengan Android SDK 36 yang sudah terpasang:
- **Frontend (FE):** Kotlin + Jetpack Compose + Material 3 + Navigation Compose + Vector Icons (`material-icons-extended` / custom SVG vectors).
- **Backend Lokal (BE):** Clean Repository/UseCase + **Room (SQLite)** (mutasi atomik `@Transaction`) + **Jetpack DataStore Preferences** (tema, privacy blur, tanggal siklus gajian, toggle kunci biometrik) + AndroidX Biometric.
- **Distribusi APK:** `./gradlew assembleDebug` (uji cepat) dan `./gradlew assembleRelease` (signed keystore lokal) menghasilkan file `.apk` mandiri (~5-12 MB).

| Aspek | Pilihan Terkonfirmasi (Opsi A) | Catatan |
|---|---|---|
| **Frontend (FE)** | Kotlin + Jetpack Compose + Material 3 | Native UI, tanpa overhead WebView |
| **Backend Lokal (BE)** | Repository + Room (SQLite) + DataStore | 100% offline-first di HP |
| **Kunci Privasi** | AndroidX BiometricPrompt (opsional di Pengaturan) | Menggunakan sidik jari / kunci layar HP |
| **Build APK Lokal** | Gradle Wrapper (`>= 8.14`) + Android SDK 36 | Kompatibel dengan JDK 24 di laptop |

### 4.3 Skema Database Lokal (Kontrak Backend)

Berlaku identik untuk Room SQLite (Opsi A) maupun SQLite/Capacitor (Opsi B):

1. **`wallets`**
   - `id` (TEXT/UUID, PK), `name` (TEXT, NOT NULL), `type` (TEXT: `CASH` | `BANK` | `EWALLET`), `initial_balance` (INTEGER, default `0`), `color_token` (TEXT), `icon_key` (TEXT), `is_archived` (INTEGER/BOOLEAN, default `0`), `created_at` (INTEGER), `updated_at` (INTEGER).
2. **`categories`**
   - `id` (TEXT/UUID, PK), `name` (TEXT, NOT NULL), `type` (TEXT: `INCOME` | `EXPENSE`), `icon_key` (TEXT), `color_token` (TEXT), `sort_order` (INTEGER), `is_default` (INTEGER/BOOLEAN).
3. **`transactions`**
   - `id` (TEXT/UUID, PK), `type` (TEXT: `INCOME` | `EXPENSE` | `TRANSFER`), `amount` (INTEGER, NOT NULL, `CHECK(amount > 0)`), `wallet_id` (TEXT, FK -> `wallets.id`), `target_wallet_id` (TEXT, nullable, FK -> `wallets.id`), `category_id` (TEXT, nullable saat `TRANSFER`, FK -> `categories.id`), `note` (TEXT, max 120), `occurred_at` (INTEGER epoch ms), `created_at` (INTEGER), `updated_at` (INTEGER), `deleted_at` (INTEGER nullable untuk soft-delete).
   - Index wajib: `(occurred_at DESC)`, `(wallet_id)`, `(category_id)`.
4. **`budgets`**
   - `id` (TEXT/UUID, PK), `category_id` (TEXT, FK -> `categories.id`), `month_key` (TEXT format `YYYY-MM`), `limit_amount` (INTEGER, `CHECK(limit_amount > 0)`), `created_at` (INTEGER), `updated_at` (INTEGER).
   - Unique constraint: `(category_id, month_key)`.

**Validasi Batas Sistem (Trust Boundaries):**
- Nominal harus bilangan bulat positif (`> 0`).
- Untuk `TRANSFER`: `target_wallet_id` wajib ada dan `target_wallet_id != wallet_id`.
- Untuk `INCOME` / `EXPENSE`: `category_id` wajib ada dan tipenya harus sesuai dengan tipe transaksi.
- File JSON import harus melewati validasi tipe data dan batas ukuran sebelum menulis ke database dalam 1 transaksi atomik (rollback otomatis jika ada baris rusak).

---

## 5. Spesifikasi UI/UX & Design System

Disusun mengikuti gabungan skill `ui-ux-pro-max`, `design-system`, `ui-styling`, dan `antislop`:

### 5.1 Design Read & Dials (Anti-Slop)
> *Reading this as: Personal Finance Mobile Utility for a single daily user on Android, in a Crisp Minimalist Fintech style, dial `ENERGY 1 / RHYTHM 2 / MOTION 1`.*

- **ENERGY 1 (Tenang & Terpercaya):** Fokus pada kejelasan angka dan kenyamanan mata saat mencatat setiap hari, bukan gaya promo agresif.
- **RHYTHM 2 (Konsisten dengan Variasi Terarah):** Kartu saldo utama di atas berbeda secara hierarki dari grid dompet horizontal dan daftar transaksi vertikal di bawahnya.
- **MOTION 1 (Fungsional Ringan):** Transisi state 150ms saat tab berpindah atau sheet tambah transaksi terbuka; tanpa animasi melayang atau memantul yang mengganggu kecepatan input, serta menghormati pengaturan `reduced-motion` OS.

### 5.2 Sistem Token Warna (3-Layer Architecture: Primitive -> Semantic -> Component)
Batas maksimal 3 warna inti + 1 aksen + netral. Mendukung **Light Mode & Dark Mode** penuh dengan uji kontras minimal **WCAG AA 4.5:1** untuk teks normal dan **3:1** untuk ikon/teks besar pada kedua tema:

| Token Semantik | Light Mode | Dark Mode (OLED-friendly) | Tujuan Hierarki |
|---|---|---|---|
| `color.background` | `#F8FAFC` | `#0B1120` | Kanvas dasar layar |
| `color.surface` | `#FFFFFF` | `#151E2E` | Kartu saldo, item dompet, bottom sheet |
| `color.border` | `#E2E8F0` | `#243247` | Pemisah baris dan batas kartu |
| `color.text.primary` | `#0F172A` | `#F8FAFC` | Nominal utama dan judul |
| `color.text.muted` | `#475569` | `#94A3B8` | Tanggal, label sekunder, catatan |
| `color.primary` | `#047857` | `#34D399` | CTA utama (`+ Catat`), arus masuk, status aman |
| `color.destructive` | `#B91C1C` | `#F87171` | Arus keluar, hapus data, budget over-limit |
| `color.accent.warning` | `#B45309` | `#FBBF24` | Peringatan anggaran mendekati batas (>= 80%) |

### 5.3 Tipografi & Keterbacaan Angka
- **Font:** `Plus Jakarta Sans` atau `Inter` (sans-serif geometris modern dengan keterbacaan angka tinggi).
- **Wajib `tabular-nums` (`tnum`):** Semua nominal Rupiah wajib memakai angka tabular agar digit ratusan ribu dan jutaan sejajar vertikal saat memindai daftar transaksi.
- **Format Lokalisasi Indonesia:** `Rp 150.000` (titik sebagai pemisah ribuan). Pemasukan diawali tanda `+` dan ikon panah masuk; pengeluaran diawali tanda `-` dan ikon panah keluar (tidak pernah mengandalkan warna hijau/merah saja).

### 5.4 Ergonomi Layar HP & Navigasi
- **Bottom Navigation (Maksimal 4 Tab):**
  1. `Beranda` (Saldo, ringkasan bulan, transaksi terbaru)
  2. `Riwayat` (Semua transaksi, pencarian, filter)
  3. `Anggaran` (Progress budget & grafik breakdown kategori)
  4. `Pengaturan` (Dompet, kategori, export/import, tema, kunci keamanan)
- **Aksi Utama:** Tombol **`+ Catat`** menonjol dan mudah dijangkau satu tangan.
- **Aturan Sentuh & Safe Area:**
  - Ukuran target sentuh minimum **`48x48dp`** dengan jarak antar tombol minimal **`8dp`**.
  - Mematuhi `WindowInsets` / Safe Area untuk status bar, kamera poni (notch), dan gesture navigation bar di bawah.

### 5.5 Ketahanan State UI (Anti-Slop Hard Gate)
Setiap layar dan formulir wajib memiliki 4 kondisi lengkap:
1. **Empty State:** Tampilan informatif saat belum ada transaksi atau filter tidak menemukan hasil, dilengkapi 1 tombol aksi jelas (misal `Catat Transaksi Pertama` atau `Reset Filter`).
2. **Loading State:** Indikator jelas saat memproses export/import file atau memuat ulang rekap data besar.
3. **Error State:** Pesan kesalahan yang spesifik beserta tombol aksi pemulihan (`Coba Lagi`).
4. **Form Preservation:** Jika validasi input gagal (misal nominal `0` atau dompet tujuan sama dengan asal), nilai field lain yang sudah diketik **tidak boleh di-reset**, dan pesan error tampil tepat di bawah field terkait.

### 5.6 Aturan Larangan Visual (Anti-Slop Guard)
- Dilarang memakai emoji (seperti `🍔`, `💰`, `🚀`) sebagai ikon navigasi atau sistem; gunakan ikon vektor konsisten (stroke seragam).
- Dilarang memakai karakter em dash (`—`) di teks antarmuka.
- Dilarang memasang label pemasaran kosong atau angka statistik tiruan.

---

## 6. Alur Build & Cara Download ke HP Sendiri

Setelah aplikasi selesai dibangun dan diuji:
1. **Generate Signed APK:**
   - Dibuatkan keystore lokal (`release.keystore` disimpan terpisah dari source control) agar versi APK berikutnya bisa menimpa aplikasi lama di HP tanpa menghapus data SQLite Anda.
   - Output file siap pakai: `app-release.apk` (atau `app-debug.apk` untuk uji coba cepat).
2. **Cara Install di HP Anda:**
   - **Opsi 1 (Kabel USB langsung):** Jalankan `adb install -r app-release.apk` menggunakan `adb.exe` yang sudah tersedia di Android SDK laptop Anda.
   - **Opsi 2 (Download langsung dari HP):** Kirim `.apk` ke HP lewat kabel/Drive/Telegram, atau jalankan server lokal sementara di Wi-Fi rumah (`python -m http.server`) lalu buka link dari browser HP untuk mengunduh dan install file `.apk`.

---

## 7. Acceptance Criteria (Definition of Done)

Aplikasi dinyatakan siap pasang di HP hanya jika seluruh poin berikut lulus:
1. Catat transaksi `INCOME`, `EXPENSE`, dan `TRANSFER` berhasil memperbarui saldo dompet secara akurat dalam transaksi atomik.
2. Edit dan hapus transaksi otomatis mengembalikan/menyesuaikan saldo dompet dengan benar.
3. Pencarian, filter periode/dompet/kategori, dan ringkasan budget bulanan menghitung total sesuai data mentah.
4. Export CSV dapat dibuka rapi, dan Export -> Hapus Data -> Import JSON mengembalikan 100% data tanpa duplikasi atau error.
5. Light Mode dan Dark Mode sama-sama terbaca jelas (kontras >= 4.5:1), layout aman di layar HP kecil maupun besar tanpa teks terpotong atau tertutup gesture bar.
6. Seluruh unit test logika kalkulasi saldo/validasi + build APK berjalan sukses tanpa error.

---

## 8. Kandidat Rekomendasi Tambahan (Opsional untuk Dipilih)

Fitur berikut **sengaja tidak dimasukkan ke MVP** demi kecepatan rilis, namun bisa ditambahkan jika Anda memilihnya saat konfirmasi PRD:

1. **R1. Transaksi Berulang Otomatis (Recurring):** Gaji bulanan, kos/kontrakan, cicilan, atau langganan internet otomatis tercatat/diingatkan tiap tanggal tertentu.
2. **R2. Pengingat Harian (Local Notification):** Notifikasi lokal ringan jam 20.00 atau 21.00 jika hari itu belum ada catatan transaksi.
3. **R3. Target Tabungan / Sinking Fund (Goals):** Pemisahan target dana khusus (misal Dana Darurat, Beli Gadget, Liburan) lengkap dengan progress tabungan.
4. **R4. Template Catatan Cepat (Quick Presets):** Tombol pintas 1-tap untuk pengeluaran rutin yang nominalnya sama (misal `Kopi 18rb`, `Parkir 5rb`, `Makan Siang 25rb`).
5. **R5. Tanggal Awal Siklus Gajian Custom:** Laporan bulanan dimulai dari tanggal gajian (misal tanggal 25 s/d 24 bulan berikutnya), bukan selalu tanggal 1 s/d 30.
6. **R6. Home Screen Widget Android:** Widget kecil di layar utama HP untuk melihat sisa saldo hari/bulan ini + tombol langsung buka form `+ Catat` (khusus Opsi A Native Kotlin).
7. **R7. Mode Samarkan Saldo (Privacy Blur):** Tombol ikon mata di Beranda untuk menyembunyikan angka saldo (`Rp ••••••`) saat membuka aplikasi di tempat umum.
8. **R8. Catat Suara / Smart Text Parser Lokal (On-Device, Tanpa AI Berbayar):** Ketik atau tempel teks singkat seperti `"makan siang 25rb bca"` lalu otomatis terisi nominal `25000`, kategori `Makan & Minum`, dompet `BCA`.
