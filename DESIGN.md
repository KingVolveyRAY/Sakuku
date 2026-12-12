# DESIGN.md - SakuKu

## Brand Identity
- **Product Name:** SakuKu (`v3.0.0`)
- **Mascot Character:** **Kuku** — translucent emerald-to-sapphire Crystal Liquid Glass pocket companion with glowing cyan eyes and an emerald-gold leaf charm (`docs/media/sakuku-mascot-hero.png`, `docs/media/sakuku-mascot-explain.png`)
- **Audience:** Daily personal user on Android (native APK, compatible with Android 16 Live Updates & any Dynamic Island-capable device) and iOS/macOS/Desktop (PWA) managing personal finances, satset 1-tap logging, work/bill schedules, savings goals, and Dynamic Island reminders
- **Visual Language:** **Crystal Liquid Glass & Living Real-Time Atmosphere** — true ultra-translucent glass (`alpha 0.14–0.24` dark, `0.30–0.58` light) backed by Dual-Layer Haze hardware blur on Android 12+ and CSS `backdrop-filter: blur(26px–34px) saturate(210%)` on PWA; living real-time sky canvas adapting automatically to **Pagi Cerah**, **Siang Terang**, **Senja Sore**, and **Malam Terang Bulan** (glowing crescent Moon, twinkling stars, flowing Night Wind ribbons) plus selectable weather moods (`Cerah`, `Berangin`, `Hujan`, `Berawan`).
- **Dial (v3.0.0 User Direction):** ENERGY 3 / RHYTHM 3 / MOTION 3 (Dual-Layer Haze backdrop blur + continuous crystal shimmer sweeps on Hero & Profil ID cards + scroll-reactive sinking/shrinking floating bottom dock + synchronized Crystal Liquid Glass bottom sheets + GSAP ScrollTrigger + Motion spring physics + Lenis smooth scroll on PWA)

## Purpose & Liveliness Levers
1. **One Focal Point per Screen:**
   - **Beranda:** Live interactive Weather/Time glass pill (`Malam · Terang Bulan`, `Pagi Cerah`, etc.) + atmospheric real-time greeting + Shimmering Crystal Hero Card + 2x2 Bento Glass summary cards + **"Catat Satset 1-Tap"** strip (1-tap instant log + Undo + inline Edit icon) + compact unified **"Transaksi Terbaru"** card (top 3 inside one glass container).
   - **Jadwal:** Interactive monthly calendar grid (`Sen-Min`) with Indonesian national holiday markers (`2025-2027`) + Completion Ratio donut ring card + synchronized Crystal Liquid Glass schedule sheet.
   - **Riwayat:** Top 3-segment frosted glass pill switch (`Transaksi` | `Anggaran` | `Jadwal`) + compact unified daily glass cards with chunked pagination (`"Tampilkan lebih banyak"`) eliminating long scroll fatigue.
   - **Profil:** Shimmering Crystal SakuKu ID Glass Card (`v3.0.0 Lokal`) featuring Kuku mascot avatar & watermark + universal Dynamic Island / Live Updates test controls + editable Quick Presets + **"Suasana Cuaca Langit"** mood chips.
2. **Identity Motif:**
   - **Scroll-Reactive Sinking Floating Dock:** On scroll down, the 4-tab crystal glass pill dock (`Beranda`, `Jadwal`, `Riwayat`, `Profil`) smoothly sinks and shrinks (`64dp/px -> 48dp/px`) while keeping all 4 crisp navigation icons visibly centered and tappable alongside the compacted circular `+` FAB; scrolling up restores it with spring physics.
   - **Synchronized Crystal Glass Sheets:** `Catat Transaksi` and `Tambah Jadwal` render inside translucent blurred crystal glass overlays (`LiquidGlassBottomSheetOverlay` on Android / `.sheet-panel` on PWA) with glowing pill drag handles, frosted inputs, and quick nominal pills (`+10rb/+25rb/+50rb/+100rb`).
3. **Accessibility & Performance Guardrails:**
   - Normal text contrast strictly >= 4.5:1 in both Light and Dark Mode.
   - Zero emojis as UI icons (uniform 2px-stroke vector SVGs on PWA, Material Outlined vectors on Android).
   - No em dashes in UI copy.
   - Honors `prefers-reduced-motion: reduce`; maintains crisp translucent blur when Windows reports `prefers-reduced-transparency: reduce`.

## 3-Layer Token Architecture

### Layer 1: Primitives
- `NightCosmosTop / Mid / Bottom`: `#07122E` / `#0C1E4B` / `#050916`
- `MorningSkyTop / Mid / Bottom`: `#89C2FF` / `#C4E0FF` / `#EDF4FF`
- `EveningTwilightTop / Mid`: `#4C2368` / `#8B3A62`
- `Emerald700 / 500 / 400`: `#047857` / `#10B981` / `#34D399`
- `Cobalt700 / 600 / Sky400`: `#1D4ED8` / `#2563EB` / `#38BDF8`
- `Purple600 / 400`: `#6D28D9` / `#C4B5FD`
- `Red700 / 400`: `#B91C1C` / `#FB7185`
- `Amber700 / 400`: `#B45309` / `#FBBF24`

### Layer 2: Semantic & Crystal Liquid Glass Tokens (Light / Dark)
- `glassFill`: `rgba(255,255,255,0.58 -> 0.30)` / `rgba(186,230,253,0.13 -> 15,28,60,0.22)`
- `glassSheet`: `rgba(255,255,255,0.72 -> 0.50)` / `rgba(28,48,92,0.56 -> 10,18,40,0.68)`
- `glassHero`: `rgba(37,99,235,0.72 -> 14,165,233,0.50)` / `rgba(56,130,246,0.42 -> 14,165,233,0.24)`
- `dockFill`: `rgba(255,255,255,0.64 -> 0.42)` / `rgba(186,230,253,0.16 -> 12,22,48,0.38)` + real Dual-Layer Haze / CSS `backdrop-filter: blur(26px–34px) saturate(210%)`
- `textPrimary`: `#0B1324` / `#F8FAFC`
- `textMuted`: `#3F526D` / `#B6C8E2`
- `primary`: `#047857` / `#34D399`
- `accentBlue`: `#1D4ED8` / `#38BDF8`

### Layer 3: Component, Spacing & Motion Tokens
- Spacing scale (4/8dp rhythm): `xs=4dp`, `sm=8dp`, `md=16dp`, `lg=24dp`, `xl=32dp`
- Minimum touch target: `48dp` x `48dp` (`44px+` web/iOS)
- Radius hierarchy: `card=24dp`, `bento=22dp`, `sheet=30dp`, `input=15dp`, `chip=16dp`, `dockPill=32dp`
- Blur & Motion Architecture:
  - **Android (`app/`):** Dual-Layer `dev.chrisbanes.haze:haze:1.6.10` (`LocalBackdropHazeState` for cards blurring `LivingAtmosphereBackdrop` + `LocalContentHazeState` for dock & `LiquidGlassBottomSheetOverlay` blurring scrolled content), `ObserveScrollForDock`, continuous crystal shimmer sweeps, and Compose spring physics.
  - **PWA (`pwa/`):** 60fps HTML5 `<canvas>` `skyEngine.js` living atmosphere, vendored offline **GSAP `3.15.1` + ScrollTrigger**, **Motion `15.0.2`** (`animate`, `inView`, `hover`), and **Lenis `1.3.30`** synced with scroll-sinking dock observer.
