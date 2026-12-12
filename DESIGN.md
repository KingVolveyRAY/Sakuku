# DESIGN.md - SakuKu

## Brand Identity
- **Product Name:** SakuKu (`v2.0.0`)
- **Mascot Character:** **Kuku** — translucent emerald-to-sapphire Liquid Glass pocket companion with glowing cyan eyes and an emerald-gold leaf charm (`docs/media/sakuku-mascot-hero.png`, `docs/media/sakuku-mascot-explain.png`)
- **Audience:** Daily personal user on Android (native APK, optimized for Xiaomi / POCO flagships like POCO F8 Pro) and iOS/macOS/Desktop (PWA) managing personal finances, work/bill schedules, savings goals, and Dynamic Island reminders
- **Visual Language:** Midnight Indigo & Cobalt Sky Liquid Glass (true backdrop blur on floating pill dock & circular action buttons, atmospheric sunlit sky top wash on Beranda, 2x2 Bento metric cards with donut progress rings, rounded square date badges, colored rounded-square icon tiles in Profil, Light & Dark Mode parity)
- **Dial (v2.0.0 User Direction):** ENERGY 2 / RHYTHM 3 / MOTION 2 (Haze hardware backdrop blur on Android 12+ + GSAP ScrollTrigger word reveals + Motion spring card entrances/hover + Lenis smooth scroll on PWA)

## Purpose & Liveliness Levers
1. **One Focal Point per Screen:**
   - **Beranda:** Atmospheric sunlit greeting + Featured Cobalt Hero Glass Card with crisp white pill CTA (`Tampilkan di Island` / `+ Tambah jadwal`) followed by 2x2 Bento Glass summary cards with live donut ring
   - **Jadwal:** Interactive monthly calendar grid (`Sen-Min`) with Indonesian national holiday markers (`2025-2027`) + Completion Ratio donut ring card
   - **Riwayat:** Top 3-segment frosted glass pill switch (`Transaksi` | `Anggaran` | `Jadwal`) + grouped cards with square date badges and colored status pills
   - **Profil:** Hero SakuKu ID Glass Card featuring Kuku mascot avatar & watermark + Dynamic Island / HyperOS Super Island test controls + grouped settings with colored icon tiles
2. **Identity Motif:** Floating frosted pill bottom navigation dock paired with a detached circular glass `+` quick-action button, interactive top **Dynamic Island** pill bar, tabular numerals (`tnum`), and directional top-left specular rim borders.
3. **Accessibility & Performance Guardrails:**
   - Normal text contrast strictly >= 4.5:1 in both Light and Dark Mode.
   - Zero emojis as UI icons (uniform vector SVGs on PWA, Material Outlined vectors on Android).
   - No em dashes in UI copy.
   - Honors `prefers-reduced-motion: reduce`; maintains legible frosted translucency when Windows reports `prefers-reduced-transparency: reduce`.

## 3-Layer Token Architecture

### Layer 1: Primitives
- `NightBgTop / Bottom`: `#070C1B` / `#0B1328`
- `NightSkyTop / Mid`: `#18499C` / `#102A62`
- `NightSurface / Hi`: `#111A30` / `#182442`
- `LightBgTop / Bottom`: `#EDF4FF` / `#F6F9FF`
- `LightSkyTop / Mid`: `#BED8FF` / `#DCEBFF`
- `Emerald700 / 500 / 400`: `#047857` / `#10B981` / `#34D399`
- `Cobalt700 / 600 / Sky400`: `#1D4ED8` / `#2563EB` / `#38BDF8`
- `Purple600 / 400`: `#7C3AED` / `#A78BFA`
- `Red700 / 400`: `#B91C1C` / `#F87171`
- `Amber700 / 400`: `#B45309` / `#FBBF24`

### Layer 2: Semantic & Liquid Glass Tokens (Light / Dark)
- `background`: `#EDF4FF -> #F6F9FF` / `#070C1B -> #0B1328`
- `glassFill`: `rgba(255,255,255,0.88 -> 0.72)` / `rgba(24,36,66,0.76 -> 14,22,42,0.64)`
- `glassHero`: `#2563EB -> #1D4ED8`
- `dockFill`: `rgba(255,255,255,0.76)` / `rgba(16,24,46,0.64)` + real Haze / CSS `backdrop-filter: blur(24px-28px)`
- `textPrimary`: `#0F172A` / `#F8FAFC`
- `textMuted`: `#475569` / `#94A6C4`
- `primary`: `#047857` / `#34D399`
- `accentBlue`: `#2563EB` / `#38BDF8`

### Layer 3: Component, Spacing & Motion Tokens
- Spacing scale (4/8dp rhythm): `xs=4dp`, `sm=8dp`, `md=16dp`, `lg=24dp`, `xl=32dp`
- Minimum touch target: `48dp` x `48dp` (`44px+` web/iOS)
- Radius hierarchy: `card=24dp`, `bento=22dp`, `input=16dp`, `chip=14dp`, `dockPill=32dp`
- Blur & Motion Architecture:
  - **Android (`app/`):** `dev.chrisbanes.haze:haze:1.6.10` (`Modifier.hazeSource` + `Modifier.hazeEffect`) hardware backdrop blur on Android 12+ with translucent scrim fallback on API 26-30; Compose spring animations & `WordRevealHeading`.
  - **PWA (`pwa/`):** Vendored offline **GSAP `3.15.1` + ScrollTrigger**, **Motion `15.0.2`** (`animate`, `inView`, `hover`), and **Lenis `1.3.30`** synced with GSAP ticker.
