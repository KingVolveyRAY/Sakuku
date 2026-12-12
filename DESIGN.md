# DESIGN.md - SakuKu

## Brand Identity
- **Product Name:** SakuKu (`v1.1.0`)
- **Audience:** Single daily user on Android (APK) and iOS/macOS/Desktop (PWA) tracking personal cashflow (income, expenses, wallet transfers, monthly budgets)
- **Visual Language:** Liquid Glass Editorial Fintech (adaptive translucent optical glass across all components, high-contrast numeric clarity, crisp specular rim borders, Light & OLED Dark Mode parity)
- **Dial (v1.1.0 User Override):** ENERGY 2 / RHYTHM 2 / MOTION 2 (requested Liquid Glass material + GSAP ScrollTrigger word reveals + Motion spring card entrances/hover + Lenis smooth scroll)

## Purpose & Liveliness Levers
1. **One Focal Point per Screen:**
   - Beranda: Liquid Glass Total Balance Hero Card (emerald-tinted optical surface + instant Privacy Blur toggle)
   - Riwayat: Active period total bar + grouped date list
   - Anggaran: Monthly overall budget pace card + category breakdown
   - Pengaturan: Backup/Restore JSON & local privacy safety block
2. **Identity Motif:** Tabular numerals (`fontFeatureSettings = "tnum"` / `font-variant-numeric: tabular-nums`) paired with explicit directional sign (`+` / `-`), translucent Liquid Glass cards over a subtle emerald/aqua ambient backdrop, and directional top-edge specular rim borders.
3. **One Deliberate Accent:** Emerald (`#047857` light / `#34D399` dark) reserved for the primary `+ Catat` action, active dock state, healthy budget progress, and income cues.
4. **Accessibility & Performance Guardrails:**
   - Normal text contrast strictly >= 4.5:1 in both Light and OLED Dark Mode.
   - No emojis as UI icons (uniform 2px vector SVGs on PWA, Material Outlined vectors on Android).
   - No em dashes (`—`) in UI copy.
   - Honors `prefers-reduced-motion: reduce` and `prefers-reduced-transparency: reduce`.

## 3-Layer Token Architecture

### Layer 1: Primitives
- `Emerald700`: `#047857`
- `Emerald500`: `#10B981`
- `Emerald400`: `#34D399`
- `EmeraldSoftLight`: `#ECFDF5`
- `EmeraldSoftDark`: `#064E3B`
- `LightBgTop / Bottom`: `#F4FAF8` / `#E7F2F4`
- `Slate900`: `#0F172A`
- `Slate600`: `#475569`
- `Slate200`: `#E2E8F0`
- `NightBgTop / Bottom`: `#070D19` / `#0B1526`
- `NightSurface / Hi`: `#151E2E` / `#1C293F`
- `NightBorder`: `#243247`
- `NightMuted`: `#94A3B8`
- `Red700 / Red400`: `#B91C1C` / `#F87171`
- `Amber700 / Amber400`: `#B45309` / `#FBBF24`
- `Sky500 / Blue600 / Blue400`: `#0EA5E9` / `#2563EB` / `#60A5FA`

### Layer 2: Semantic & Liquid Glass Tokens (Light / Dark)
- `background`: `#F4FAF8 -> #E7F2F4` / `#070D19 -> #0B1526` + ambient emerald/aqua radial orbs
- `glassFill`: `rgba(255,255,255,0.80 -> 0.56)` / `rgba(28,41,63,0.68 -> 15,23,42,0.50)` + `backdrop-filter: blur(22px) saturate(185%)`
- `glassRim`: `rgba(255,255,255,0.92)` top specular / `rgba(255,255,255,0.18)` dark specular
- `textPrimary`: `#0F172A` / `#F8FAFC`
- `textMuted`: `#475569` / `#94A3B8`
- `primary`: `#047857` / `#34D399`
- `onPrimary`: `#FFFFFF` / `#052E16`
- `income`: `#047857` / `#34D399`
- `expense`: `#B91C1C` / `#F87171`
- `warning`: `#B45309` / `#FBBF24`

### Layer 3: Component, Spacing & Motion Tokens
- Spacing scale (4/8dp rhythm): `xs=4dp`, `sm=8dp`, `md=16dp`, `lg=24dp`, `xl=32dp`
- Minimum touch target: `48dp` x `48dp` (`44px+` web/iOS) with >= `8dp` gap
- Radius hierarchy: `card=20dp`, `input=14dp`, `chip=12dp`, `fab=18dp`, `dock=24dp`
- Motion Architecture:
  - **PWA (`pwa/src/ui/motionEngine.js`):** Lenis `1.3.30` smooth scrolling synced to GSAP `3.15.1` ticker, GSAP `ScrollTrigger` word-by-word heading reveals (`[data-word-reveal]`), and Motion `15.0.2` (`animate`, `inView`, `hover`) spring card entrances and specular hover lift (`[data-motion-card]`).
  - **Android (`LiquidGlass.kt`):** Compose `LiquidGlassBackdrop`, `LiquidGlassCard` with spring entrance & press scale, and `WordRevealHeading` staggered word entrance.
