# DESIGN.md - SakuKu

## Brand Identity
- **Product Name:** SakuKu
- **Audience:** Single daily Android user tracking personal cashflow (income, expenses, wallet transfers, monthly budgets)
- **Visual Language:** Minimalist Editorial Fintech (high-contrast numeric clarity, calm surfaces, zero marketing fluff)
- **Dial:** ENERGY 1 / RHYTHM 2 / MOTION 1

## Purpose & Liveliness Levers
1. **One Focal Point per Screen:**
   - Beranda: Total Balance Hero Card (with instant Privacy Blur toggle)
   - Riwayat: Active period total bar + grouped date list
   - Anggaran: Monthly overall budget pace bar
   - Pengaturan: Backup/Restore data safety block
2. **Identity Motif:** Tabular numerals (`fontFeatureSettings = "tnum"`) paired with explicit directional sign (`+` / `-` / `<>`) and crisp 1dp structural hairlines instead of heavy drop shadows.
3. **One Deliberate Accent:** Emerald (`#047857` light / `#34D399` dark) reserved for the primary `+ Catat` action, active nav state, healthy budget progress, and income cues.
4. **No AI Slop:** No purple-blue gradients, no glassmorphism blur stacks, no emojis as UI icons, no em dashes (`—`) in UI copy, no floating/bouncing animations.

## 3-Layer Token Architecture

### Layer 1: Primitives
- `Emerald700`: `#047857`
- `Emerald400`: `#34D399`
- `EmeraldSoftLight`: `#ECFDF5`
- `EmeraldSoftDark`: `#064E3B`
- `Slate50`: `#F8FAFC`
- `Slate900`: `#0F172A`
- `Slate600`: `#475569`
- `Slate200`: `#E2E8F0`
- `NightBg`: `#0B1120`
- `NightSurface`: `#151E2E`
- `NightBorder`: `#243247`
- `NightMuted`: `#94A3B8`
- `Red700`: `#B91C1C`
- `Red400`: `#F87171`
- `Amber700`: `#B45309`
- `Amber400`: `#FBBF24`

### Layer 2: Semantic Tokens (Light / Dark)
- `background`: `#F8FAFC` / `#0B1120`
- `surface`: `#FFFFFF` / `#151E2E`
- `surfaceVariant`: `#F1F5F9` / `#1E293B`
- `border`: `#E2E8F0` / `#243247`
- `textPrimary`: `#0F172A` / `#F8FAFC`
- `textMuted`: `#475569` / `#94A3B8`
- `primary`: `#047857` / `#34D399`
- `onPrimary`: `#FFFFFF` / `#052E16`
- `income`: `#047857` / `#34D399`
- `expense`: `#B91C1C` / `#F87171`
- `warning`: `#B45309` / `#FBBF24`

### Layer 3: Component & Spacing Tokens
- Spacing scale (4/8dp rhythm): `xs=4dp`, `sm=8dp`, `md=16dp`, `lg=24dp`, `xl=32dp`
- Minimum touch target: `48dp` x `48dp` with >= `8dp` gap
- Radius hierarchy: `card=16dp`, `input=12dp`, `chip=10dp`, `fab=16dp` (no uniform pill-everything)
- Typography: Clean geometric sans (`SansSerif` / `Plus Jakarta Sans` feel) with `fontFeatureSettings = "tnum"` on all currency text.

## Written Decision Reasons (Anti-Slop R-31)
- **Why Emerald + Slate:** High-contrast calm financial readability without generic fintech blue-purple gradients; emerald clearly communicates healthy balance while slate anchors daily legibility.
- **Why 1dp hairlines over heavy shadows:** Reduces visual noise on dense financial lists and keeps light/dark mode elevation parity crisp.
- **Why 4 Bottom Tabs + 1 FAB:** Respects mobile thumb ergonomics and keeps max 5 primary destinations (`ui-ux-pro-max`).
- **Why MOTION 1 (150ms subtle transitions only):** Personal finance entry is speed-critical (< 3s logging); elaborate bounce/parallax animations slow daily use.
