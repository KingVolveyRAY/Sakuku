// Pure HTML view templates for SakuKu v3.0.0 PWA (Crystal Liquid Glass + Living Atmosphere + Satset 1-Tap)

import {
  AtmosphereCalculator,
  BudgetAlertLevel,
  DateFormatter,
  IndonesianHolidays,
  MoneyFormatter,
  ScheduleCalculator,
  ScheduleCategory,
  ScheduleStatus,
  ThemeMode,
  TransactionType,
  WEATHER_MOOD_OPTIONS,
  WalletType,
  WeatherMood,
} from "../domain/finance.js";
import {
  CATEGORY_ICON_OPTIONS,
  COLOR_TOKEN_OPTIONS,
  escapeHtml,
  iconSvg,
  resolveColorTokenCss,
} from "./icons.js";

function renderDonutRingSvg(percent, { size = 46, stroke = 5, color = "var(--primary)", track = "rgba(248, 113, 113, 0.28)", centerHtml = "" } = {}) {
  const clamped = Math.min(100, Math.max(0, Number(percent) || 0));
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  const offset = circ * (1 - clamped / 100);
  return `
    <div class="donut-wrap" style="width:${size}px;height:${size}px;">
      <svg width="${size}" height="${size}" viewBox="0 0 ${size} ${size}" style="transform:rotate(-90deg);" aria-hidden="true">
        <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${track}" stroke-width="${stroke}" />
        <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${color}" stroke-width="${stroke}" stroke-linecap="round" stroke-dasharray="${circ.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}" />
      </svg>
      ${centerHtml ? `<div class="donut-center">${centerHtml}</div>` : ""}
    </div>
  `;
}

export function renderDynamicIsland(session, expanded) {
  if (!session) return "";
  const chip = ScheduleCalculator.computeCountdownChipText(session.targetMillis);
  const readable = ScheduleCalculator.computeCountdownReadable(session.targetMillis);
  return `
    <div class="island-wrap">
      <div class="dynamic-island ${expanded ? "expanded" : ""}" data-testid="dynamic-island-pill">
        <button type="button" class="island-top" data-action="toggle-island-expand" aria-expanded="${expanded ? "true" : "false"}">
          <span class="island-icon">${iconSvg("bell", 16)}</span>
          <span class="island-meta">
            <span class="island-title-row">
              <span class="island-pulse" aria-hidden="true"></span>
              <span class="island-title">${escapeHtml(session.title)}</span>
            </span>
            <span class="island-sub">${escapeHtml(session.subtitle)} · ${escapeHtml(readable)}</span>
          </span>
          <span class="island-chip tnum">${escapeHtml(chip)}</span>
          <span style="color:#94A3B8;display:inline-flex;">${iconSvg(expanded ? "chevronup" : "chevrondown", 16)}</span>
        </button>
        ${expanded ? `
          <div class="island-actions">
            <button type="button" class="island-btn done" data-action="island-complete">${iconSvg("check", 14)} Selesai</button>
            <button type="button" class="island-btn snooze" data-action="island-snooze">${iconSvg("clock", 14)} +10 mnt</button>
            <button type="button" class="island-btn close" data-action="island-dismiss">${iconSvg("close", 14)} Tutup</button>
          </div>
        ` : ""}
      </div>
    </div>
  `;
}

export function renderCycleHeader(cycle, isCurrentCycle) {
  return `
    <div class="card cycle-bar" data-motion-card>
      <button type="button" class="icon-btn" data-action="shift-cycle" data-delta="-1" aria-label="Siklus sebelumnya">
        ${iconSvg("chevronleft", 20)}
      </button>
      <button type="button" class="cycle-label-btn ${isCurrentCycle ? "" : "shifted"}" data-action="reset-cycle" ${isCurrentCycle ? "disabled" : ""}>
        ${escapeHtml(isCurrentCycle ? cycle.label : `${cycle.label} (Kembali)`)}
      </button>
      <button type="button" class="icon-btn" data-action="shift-cycle" data-delta="1" aria-label="Siklus berikutnya">
        ${iconSvg("chevronright", 20)}
      </button>
    </div>
  `;
}

function renderCompactTransactionRow(tx, walletsById, categoriesById, blur) {
  const wallet = walletsById.get(tx.walletId);
  const targetWallet = tx.targetWalletId ? walletsById.get(tx.targetWalletId) : null;
  const category = tx.categoryId ? categoriesById.get(tx.categoryId) : null;
  const isTransfer = tx.type === TransactionType.TRANSFER;
  const title = isTransfer ? "Pindah Saldo" : (category?.name || "Lainnya");
  const walletPart = isTransfer
    ? `${wallet?.name || "-"} ke ${targetWallet?.name || "-"}`
    : (wallet?.name || "-");
  const sub = `${walletPart}${tx.note ? ` · ${tx.note}` : ""} · ${DateFormatter.formatTime(tx.occurredAt)}`;
  const cls = tx.type === TransactionType.INCOME ? "income" : tx.type === TransactionType.EXPENSE ? "expense" : "transfer";
  const iconKey = isTransfer ? "transfer" : (category?.iconKey || "other");

  return `
    <button type="button" class="compact-tx-row" data-action="edit-tx" data-id="${escapeHtml(tx.id)}">
      <span class="compact-tx-icon ${cls}">${iconSvg(iconKey, 18)}</span>
      <span class="tx-info">
        <span class="tx-title" style="display:block;">${escapeHtml(title)}</span>
        <span class="tx-sub" style="display:block;">${escapeHtml(sub)}</span>
      </span>
      <span class="tx-amount tnum ${cls}">${escapeHtml(MoneyFormatter.formatSignedRupiah(tx.amount, tx.type, blur))}</span>
    </button>
  `;
}

export function renderBeranda(derived) {
  const blur = derived.preferences.privacyBlurEnabled;
  const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived);
  const recentTxs = derived.cycleTransactions.slice(0, 3);
  const firstName = String(derived.preferences.displayName || "Sahabat").trim().split(/\s+/)[0].slice(0, 20);
  const phaseMeta = AtmosphereCalculator.getPhaseMeta(derived.dayPhase, derived.preferences.weatherMood || WeatherMood.AUTO);
  const todayLabel = DateFormatter.formatGreetingDate();
  const nextSched = derived.nextSchedule;

  const totalBudgetLimit = derived.budgetProgress.reduce((s, b) => s + b.budget.limitAmount, 0);
  const totalBudgetSpent = derived.budgetProgress.reduce((s, b) => s + b.spentAmount, 0);
  let ringLabel = "Kesiapan";
  let ringPct = 100;
  let ringSub = "Siap catat & jadwal";
  if (derived.scheduleStats.totalCount > 0) {
    ringLabel = "Ketepatan";
    ringPct = derived.scheduleStats.onTimePercent;
    ringSub = `${derived.scheduleStats.completedCount}/${derived.scheduleStats.totalCount} jadwal`;
  } else if (totalBudgetLimit > 0) {
    ringLabel = "Sisa anggaran";
    ringPct = Math.max(0, Math.min(100, 100 - Math.round((totalBudgetSpent / totalBudgetLimit) * 100)));
    ringSub = `${derived.budgetProgress.length} kategori`;
  }

  return `
    <div class="screen-top-actions">
      <button type="button" class="weather-pill" data-action="cycle-weather-mood" aria-label="Ubah suasana cuaca langit">
        <span class="weather-pill-dot" aria-hidden="true"></span>
        ${iconSvg(phaseMeta.iconKey, 15)}
        <span>${escapeHtml(phaseMeta.badgeLabel)}</span>
      </button>
      <button type="button" class="glass-circle-btn" data-action="toggle-blur" aria-label="${blur ? "Tampilkan saldo" : "Samarkan saldo"}">
        ${iconSvg(blur ? "eyeoff" : "eye", 20)}
      </button>
      <button type="button" class="glass-circle-btn" data-action="trigger-island-test" aria-label="Tes Dynamic Island & Pengingat">
        ${iconSvg("bell", 20)}
      </button>
      <button type="button" class="avatar-circle-btn" data-action="switch-tab" data-tab="PROFIL" aria-label="Buka Profil">
        <img src="./icons/mascot-avatar.png" alt="Maskot Kuku SakuKu" />
      </button>
    </div>

    <div>
      <p class="screen-eyebrow">${escapeHtml(todayLabel)}</p>
      <h1 class="screen-title" data-word-reveal>${escapeHtml(`${phaseMeta.greeting} ${firstName}`)}</h1>
    </div>

    <section class="card hero-featured-card crystal-shimmer" data-motion-card>
      <div class="hero-featured-top">
        <div class="hero-orb-badge">
          <div class="hero-orb-inner">${iconSvg(nextSched ? "calendar" : "wallet", 24)}</div>
        </div>
        <div style="flex:1;min-width:0;">
          ${nextSched ? `
            <h2 class="hero-featured-title">${escapeHtml(nextSched.title)}</h2>
            <p class="hero-featured-sub">${escapeHtml(ScheduleCalculator.formatTimeRange(nextSched.startMinute, nextSched.endMinute))} · ${escapeHtml(ScheduleCalculator.computeCountdownReadable(ScheduleCalculator.scheduleStartMillis(nextSched)))}</p>
          ` : `
            <h2 class="hero-featured-title">Belum ada jadwal ke depan</h2>
            <p class="hero-featured-sub">Tambahkan jadwal kerja atau pengingat tagihan agar muncul di Dynamic Island.</p>
          `}
        </div>
      </div>
      ${nextSched ? `
        <div class="hero-cta-row">
          <button type="button" class="hero-white-cta" style="flex:1;" data-action="pin-schedule-island" data-id="${escapeHtml(nextSched.id)}">
            ${iconSvg("bell", 16)} Tampilkan di Island
          </button>
          <button type="button" class="hero-ghost-cta" data-action="complete-schedule" data-id="${escapeHtml(nextSched.id)}" data-with-tx="${nextSched.amount > 0 ? "1" : "0"}">
            Selesai
          </button>
        </div>
      ` : `
        <button type="button" class="hero-white-cta" data-action="open-schedule-modal">
          ${iconSvg("plus", 18)} Tambah jadwal &amp; pengingat
        </button>
      `}
    </section>

    <div class="section-header">
      <h2 class="section-title" style="color:var(--text-muted);" data-word-reveal>Ringkasan · ${escapeHtml(derived.activeCycle.label)}</h2>
      <button type="button" class="link-btn" data-action="open-stats">Statistik</button>
    </div>

    <section class="bento-grid">
      <div class="card bento-card" data-motion-card data-action="toggle-blur" role="button" tabindex="0">
        <div class="bento-head">
          <span class="bento-icon blue">${iconSvg("wallet", 15)}</span>
          <span class="bento-label">Saldo total</span>
        </div>
        <div>
          <div class="bento-value tnum">${escapeHtml(MoneyFormatter.formatRupiah(derived.summary.totalBalance, blur))}</div>
          <div class="bento-sub">${activeWallets.length} dompet aktif</div>
        </div>
      </div>

      <div class="card bento-card" data-motion-card data-action="switch-tab" data-tab="JADWAL" role="button" tabindex="0">
        <div class="bento-head">
          <span class="bento-icon green">${iconSvg("checkcircle", 15)}</span>
          <span class="bento-label">${escapeHtml(ringLabel)}</span>
        </div>
        <div class="bento-body-ring">
          <div>
            <div class="bento-value tnum">${ringPct}%</div>
            <div class="bento-sub">${escapeHtml(ringSub)}</div>
          </div>
          ${renderDonutRingSvg(ringPct, { size: 46, stroke: 5 })}
        </div>
      </div>

      <div class="card bento-card" data-motion-card data-action="switch-tab" data-tab="RIWAYAT" role="button" tabindex="0">
        <div class="bento-head">
          <span class="bento-icon purple">${iconSvg("arrowdown", 15)}</span>
          <span class="bento-label">Pemasukan</span>
        </div>
        <div>
          <div class="bento-value tnum" style="color:var(--income);">${escapeHtml(MoneyFormatter.formatRupiah(derived.summary.cycleIncome, blur))}</div>
          <div class="bento-sub">Siklus berjalan</div>
        </div>
      </div>

      <div class="card bento-card" data-motion-card data-action="switch-tab" data-tab="RIWAYAT" role="button" tabindex="0">
        <div class="bento-head">
          <span class="bento-icon amber">${iconSvg("hourglass", 15)}</span>
          <span class="bento-label">Pengeluaran</span>
        </div>
        <div>
          <div class="bento-value tnum" style="${derived.summary.cycleExpense > 0 ? "color:var(--expense);" : ""}">${escapeHtml(MoneyFormatter.formatRupiah(derived.summary.cycleExpense, blur))}</div>
          <div class="bento-sub">${derived.scheduleStats.upcomingCount > 0 ? `${derived.scheduleStats.upcomingCount} jadwal menunggu` : "Semua jadwal aman"}</div>
        </div>
      </div>
    </section>

    ${renderCycleHeader(derived.activeCycle, derived.cycleOffset === 0)}

    ${derived.savingsGoals.length > 0 ? `
      <div>
        <div class="section-header" style="margin-bottom:8px;">
          <h2 class="section-title" data-word-reveal>Target Tabungan</h2>
          <button type="button" class="link-btn" data-action="open-stats">Kelola</button>
        </div>
        <div class="h-scroll">
          ${derived.savingsGoals.map((item) => `
            <div class="card savings-mini" data-motion-card data-action="open-topup-goal" data-id="${escapeHtml(item.goal.id)}" role="button" tabindex="0">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                <span style="display:inline-flex;align-items:center;gap:6px;font-weight:700;font-size:13.5px;min-width:0;">
                  <span style="color:var(--primary);display:inline-flex;">${iconSvg("savings", 16)}</span>
                  <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(item.goal.title)}</span>
                </span>
                <span class="tnum" style="font-size:12px;font-weight:700;color:var(--primary);">${item.percentage}%</span>
              </div>
              <div class="progress-track"><div class="progress-fill" style="width:${item.percentage}%;"></div></div>
              <div class="muted-text tnum" style="font-size:11.5px;">${escapeHtml(MoneyFormatter.formatRupiah(item.goal.currentAmount, blur))} / ${escapeHtml(MoneyFormatter.formatRupiah(item.goal.targetAmount, blur))}</div>
            </div>
          `).join("")}
        </div>
      </div>
    ` : ""}

    ${activeWallets.length > 0 ? `
      <div>
        <div class="section-header" style="margin-bottom:8px;">
          <h2 class="section-title" data-word-reveal>Dompet Anda</h2>
        </div>
        <div class="h-scroll">
          ${activeWallets.map((item) => `
            <div class="card wallet-mini" data-motion-card>
              <div class="wallet-mini-head">${iconSvg(item.wallet.iconKey, 17)}<span>${escapeHtml(item.wallet.name)}</span></div>
              <div class="wallet-mini-bal tnum" style="${item.currentBalance < 0 ? "color:var(--expense);" : ""}">${escapeHtml(MoneyFormatter.formatRupiah(item.currentBalance, blur))}</div>
            </div>
          `).join("")}
        </div>
      </div>
    ` : ""}

    <div>
      <div class="section-header" style="margin-bottom:8px;">
        <h2 class="section-title" data-word-reveal>Catat Satset 1-Tap</h2>
        <button type="button" class="link-btn" data-action="open-preset-modal">+ Baru</button>
      </div>
      <div class="h-scroll">
        ${derived.quickPresets.map((p) => `
          <div class="preset-pill-wrap">
            <button type="button" class="preset-tap-btn" data-action="instant-preset" data-id="${escapeHtml(p.id)}" title="Ketuk untuk langsung catat">
              <span style="color:${p.type === TransactionType.INCOME ? "var(--income)" : "var(--primary)"};display:inline-flex;">${iconSvg("bolt", 16)}</span>
              <span>
                <span class="preset-chip-title">${escapeHtml(p.title)}</span>
                <span class="preset-chip-amt tnum">${escapeHtml(MoneyFormatter.formatRupiah(p.amount, blur))}</span>
              </span>
            </button>
            <button type="button" class="preset-edit-btn" data-action="edit-preset" data-id="${escapeHtml(p.id)}" aria-label="Edit template ${escapeHtml(p.title)}">
              ${iconSvg("edit", 14)}
            </button>
          </div>
        `).join("")}
        <button type="button" class="preset-add-pill" data-action="open-preset-modal">
          ${iconSvg("plus", 15)} Tambah
        </button>
      </div>
    </div>

    <div>
      <div class="section-header" style="margin-bottom:8px;">
        <h2 class="section-title" data-word-reveal>Transaksi Terbaru</h2>
        ${derived.cycleTransactions.length > 0 ? `<button type="button" class="link-btn" data-action="switch-tab" data-tab="RIWAYAT">Lihat Semua (${derived.cycleTransactions.length})</button>` : ""}
      </div>
      ${recentTxs.length === 0 ? `
        <div class="card state-card" data-motion-card>
          <div style="color:var(--text-muted);">${iconSvg("receipt", 30)}</div>
          <div style="font-weight:700;">Belum ada catatan di siklus ini</div>
          <div class="muted-text">Ketuk template satset di atas atau tombol + di kanan bawah untuk mencatat seketika.</div>
          <button type="button" class="btn btn-primary" data-action="open-new-tx">Catat Transaksi Pertama</button>
        </div>
      ` : `
        <div class="card grouped-card" data-motion-card>
          ${recentTxs.map((tx) => renderCompactTransactionRow(tx, derived.walletsById, derived.categoriesById, blur)).join("")}
        </div>
      `}
    </div>
  `;
}

export function renderJadwal(derived, ui) {
  const year = ui.calendarYear;
  const month = ui.calendarMonth;
  const monthLabel = DateFormatter.formatMonthTitle(year, month);
  const todayKey = DateFormatter.localDateKey(Date.now());
  const selectedKey = ui.selectedDateKey || todayKey;
  const showHolidays = derived.preferences.showIndonesianHolidays !== false;

  const holidays = IndonesianHolidays.forMonth(year, month);
  const holidayMap = IndonesianHolidays.byDateMap(year, month);
  const schedDateSet = new Set(derived.schedules.map((s) => s.dateKey));
  const cells = ScheduleCalculator.buildMonthGridCells(year, month);
  const stats = ScheduleCalculator.computeStats(derived.schedules, year, month);

  const monthPrefix = `${year}-${DateFormatter.pad2(month)}-`;
  const visibleSchedules = ui.filterBySelectedDay
    ? derived.schedules.filter((s) => s.dateKey === selectedKey)
    : derived.schedules.filter((s) => s.dateKey.startsWith(monthPrefix));

  const catLabels = { WORK: "Kerja", MEETING: "Rapat", BILL: "Tagihan", PERSONAL: "Pribadi" };

  return `
    <div class="screen-top-actions">
      <button type="button" class="glass-circle-btn" data-action="open-schedule-modal" aria-label="Tambah jadwal baru">
        ${iconSvg("plus", 22)}
      </button>
    </div>

    <div>
      <p class="screen-eyebrow">${escapeHtml(monthLabel)}</p>
      <h1 class="screen-title" data-word-reveal>Jadwal</h1>
    </div>

    <section class="card calendar-card" data-motion-card>
      <div class="cal-nav">
        <button type="button" class="cal-nav-btn" data-action="cal-shift-month" data-delta="-1" aria-label="Bulan sebelumnya">
          ${iconSvg("chevronleft", 18)}
        </button>
        <div class="cal-month-title">${escapeHtml(monthLabel)}</div>
        <div style="display:flex;align-items:center;gap:8px;">
          <button type="button" class="cal-nav-btn" data-action="cal-shift-month" data-delta="1" aria-label="Bulan berikutnya">
            ${iconSvg("chevronright", 18)}
          </button>
          <button type="button" class="cal-view-pill" data-action="cal-toggle-scope">
            ${iconSvg("calendar", 14)} ${ui.filterBySelectedDay ? "Hari" : "Bulan"}
          </button>
        </div>
      </div>

      <div class="cal-weekdays">
        ${["Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"].map((d, i) => `<div class="cal-weekday ${i === 6 ? "sun" : ""}">${d}</div>`).join("")}
      </div>

      <div class="cal-grid">
        ${cells.map((c) => {
          const hol = showHolidays ? holidayMap.get(c.dateKey) : null;
          const hasSched = schedDateSet.has(c.dateKey);
          const cls = [
            "cal-cell",
            !c.inMonth ? "out-month" : "",
            c.isSunday ? "sunday" : "",
            c.dateKey === todayKey ? "today" : "",
            c.dateKey === selectedKey ? "selected" : "",
            hol?.kind === "NATIONAL" ? "holiday-national" : "",
            hol?.kind === "JOINT_LEAVE" ? "holiday-joint" : "",
            hol?.kind === "OBSERVANCE" ? "holiday-obs" : "",
          ].filter(Boolean).join(" ");
          return `
            <button type="button" class="${cls}" data-action="cal-select-day" data-date="${c.dateKey}">
              <span class="tnum">${c.day}</span>
              <span class="cal-dots">
                ${hasSched ? `<span class="cal-dot sched"></span>` : ""}
                ${hol ? `<span class="cal-dot ${hol.kind === "OBSERVANCE" ? "obs" : "holiday"}"></span>` : ""}
              </span>
            </button>
          `;
        }).join("")}
      </div>

      <div class="cal-legend">
        <span class="cal-legend-item"><span class="cal-dot sched"></span> Ada jadwal</span>
        <span class="cal-legend-item"><span class="cal-dot holiday"></span> Libur / cuti bersama</span>
        <span class="cal-legend-item"><span class="cal-dot obs"></span> Perayaan</span>
      </div>

      ${showHolidays && holidays.length > 0 ? `
        <div class="holiday-list">
          ${holidays.map((h) => {
            const tone = h.kind === "OBSERVANCE" ? "purple" : "red";
            return `
              <div class="holiday-row">
                <span class="holiday-day-box ${tone} tnum">${h.day}</span>
                <span style="flex:1;min-width:0;">${escapeHtml(h.name)}</span>
                <span class="holiday-kind-tag ${tone}">${escapeHtml(h.label)}</span>
              </div>
            `;
          }).join("")}
        </div>
      ` : ""}

      <div style="border-top:1px solid var(--border);padding-top:12px;display:flex;align-items:center;justify-content:space-between;gap:10px;">
        <div style="display:flex;align-items:center;gap:10px;min-width:0;">
          <span style="color:var(--text-muted);display:inline-flex;">${iconSvg("beach", 19)}</span>
          <div>
            <div style="font-size:14.5px;font-weight:700;">Hari libur nasional</div>
            <div class="muted-text" style="font-size:12px;">Dataset lokal Indonesia 2025-2027</div>
          </div>
        </div>
        <div style="display:flex;align-items:center;gap:10px;">
          <button type="button" class="icon-btn" style="color:var(--accent-blue);" data-action="cal-reset-today" aria-label="Kembali ke hari ini">
            ${iconSvg("refresh", 18)}
          </button>
          <button type="button" class="toggle-switch ${showHolidays ? "on" : ""}" data-action="toggle-holidays" role="switch" aria-checked="${showHolidays}" aria-label="Tampilkan hari libur nasional"></button>
        </div>
      </div>
    </section>

    <section class="card ratio-card" data-motion-card>
      ${renderDonutRingSvg(stats.completionPercent, {
        size: 56,
        stroke: 6,
        track: "var(--surface-var)",
        centerHtml: `<span style="color:var(--primary);display:inline-flex;">${iconSvg("check", 20)}</span>`,
      })}
      <div class="ratio-col">
        <div class="muted-text" style="font-size:12px;">Rasio selesai</div>
        <div class="ratio-num tnum">${stats.completionPercent}%</div>
      </div>
      <div class="ratio-divider"></div>
      <div class="ratio-col">
        <div class="muted-text" style="font-size:12px;">Sesi selesai</div>
        <div class="ratio-num tnum">${stats.completedCount} / ${stats.totalCount}</div>
      </div>
    </section>

    <div class="section-header">
      <h2 class="section-title" data-word-reveal>${ui.filterBySelectedDay ? `Agenda · ${escapeHtml(selectedKey)}` : `Agenda ${escapeHtml(monthLabel)}`}</h2>
      ${ui.filterBySelectedDay ? `<button type="button" class="link-btn" data-action="cal-toggle-scope">Tampilkan bulan</button>` : ""}
    </div>

    ${visibleSchedules.length === 0 ? `
      <div class="card state-card" data-motion-card>
        <div style="color:var(--text-muted);">${iconSvg("calendar", 30)}</div>
        <div style="font-weight:700;">Belum ada jadwal pada periode ini</div>
        <div class="muted-text">Atur jadwal kerja, rapat, atau pengingat tagihan agar selalu tampil di Dynamic Island.</div>
        <button type="button" class="btn btn-primary" data-action="open-schedule-modal">Tambah Jadwal</button>
      </div>
    ` : `
      <div style="display:flex;flex-direction:column;gap:10px;">
        ${visibleSchedules.map((s) => {
          const badge = DateFormatter.formatDayBadgeFromKey(s.dateKey);
          const statusMeta = s.status === ScheduleStatus.ON_TIME || s.status === ScheduleStatus.DONE
            ? { label: "Tepat", cls: "ontime" }
            : s.status === ScheduleStatus.LATE
              ? { label: "Terlambat", cls: "late" }
              : { label: "Terjadwal", cls: "upcoming" };
          return `
            <div class="card" data-motion-card style="padding:14px;">
              <div style="display:flex;align-items:center;gap:12px;cursor:pointer;" data-action="edit-schedule" data-id="${escapeHtml(s.id)}">
                <div class="date-badge-box">
                  <span class="date-badge-dow">${escapeHtml(badge.dow)}</span>
                  <span class="date-badge-num tnum">${escapeHtml(badge.day)}</span>
                </div>
                <div class="tx-info">
                  <div class="tx-title">${escapeHtml(s.title)}</div>
                  <div class="tx-sub">${escapeHtml(ScheduleCalculator.formatTimeRange(s.startMinute, s.endMinute))} · ${escapeHtml(catLabels[s.category] || "Kerja")}${s.location ? ` · ${escapeHtml(s.location)}` : ""}</div>
                  ${s.amount > 0 ? `<div class="tnum" style="font-size:12px;font-weight:700;color:${s.category === "BILL" ? "var(--warning)" : "var(--primary)"};">${escapeHtml(MoneyFormatter.formatRupiah(s.amount, derived.preferences.privacyBlurEnabled))}</div>` : ""}
                </div>
                <span class="status-badge-pill ${statusMeta.cls}">${statusMeta.label}</span>
              </div>
              <div class="sched-action-row">
                ${s.status === ScheduleStatus.UPCOMING ? `
                  <button type="button" class="mini-pill-btn blue" data-action="pin-schedule-island" data-id="${escapeHtml(s.id)}">
                    ${iconSvg("bell", 14)} Pin Island
                  </button>
                  <button type="button" class="mini-pill-btn green" data-action="complete-schedule" data-id="${escapeHtml(s.id)}" data-with-tx="${s.amount > 0 ? "1" : "0"}">
                    ${iconSvg("check", 14)} ${s.amount > 0 ? "Selesai + Catat" : "Selesai"}
                  </button>
                ` : `
                  <button type="button" class="mini-pill-btn muted" data-action="reopen-schedule" data-id="${escapeHtml(s.id)}">
                    ${iconSvg("refresh", 14)} Buka Kembali
                  </button>
                `}
              </div>
            </div>
          `;
        }).join("")}
      </div>
    `}
  `;
}

export function renderHistoryResults(derived, ui) {
  const blur = derived.preferences.privacyBlurEnabled;
  const q = String(ui.historySearch || "").trim().toLowerCase();
  const filtered = derived.cycleTransactions.filter((tx) => {
    if (ui.historyTypeFilter && tx.type !== ui.historyTypeFilter) return false;
    if (ui.historyWalletFilter && tx.walletId !== ui.historyWalletFilter && tx.targetWalletId !== ui.historyWalletFilter) return false;
    if (q) {
      const cat = tx.categoryId ? (derived.categoriesById.get(tx.categoryId)?.name || "") : "pindah saldo";
      const wallet = derived.walletsById.get(tx.walletId)?.name || "";
      const hay = `${tx.note || ""} ${cat} ${wallet}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  const net = filtered.reduce((acc, t) => acc + (t.type === TransactionType.INCOME ? t.amount : t.type === TransactionType.EXPENSE ? -t.amount : 0), 0);
  const summaryHtml = `
    <div style="display:flex;justify-content:space-between;align-items:center;padding:0 4px;">
      <span class="muted-text">${filtered.length} transaksi di periode ini</span>
      <span class="tnum" style="font-size:12.5px;font-weight:700;color:${net >= 0 ? "var(--income)" : "var(--expense)"};">Netto ${escapeHtml(MoneyFormatter.formatRupiah(net, blur))}</span>
    </div>
  `;

  if (filtered.length === 0) {
    const hasFilters = Boolean(q || ui.historyTypeFilter || ui.historyWalletFilter);
    return `
      ${summaryHtml}
      <div class="card state-card">
        <div style="color:var(--text-muted);">${iconSvg("receipt", 28)}</div>
        <div style="font-weight:700;">${hasFilters ? "Tidak ada transaksi yang cocok" : "Belum ada transaksi di periode ini"}</div>
        <div class="muted-text">${hasFilters ? "Ubah kata kunci pencarian atau reset filter." : "Mulai catat pemasukan atau pengeluaran agar riwayat rapi."}</div>
        <button type="button" class="btn btn-primary" data-action="${hasFilters ? "reset-history-filters" : "open-new-tx"}">${hasFilters ? "Reset Filter" : "Tambah Transaksi"}</button>
      </div>
    `;
  }

  const limit = ui.historyLimit || 15;
  const visibleItems = filtered.slice(0, limit);
  const remaining = Math.max(0, filtered.length - visibleItems.length);

  const groups = new Map();
  for (const tx of visibleItems) {
    const key = DateFormatter.localDateKey(tx.occurredAt);
    if (!groups.has(key)) groups.set(key, { label: DateFormatter.formatDayHeader(tx.occurredAt), items: [] });
    groups.get(key).items.push(tx);
  }

  let html = summaryHtml;
  for (const [, grp] of groups.entries()) {
    html += `<div class="settings-group-label">${escapeHtml(grp.label)} · ${grp.items.length} catatan</div>`;
    html += `<div class="card grouped-card">${grp.items.map((tx) => renderCompactTransactionRow(tx, derived.walletsById, derived.categoriesById, blur)).join("")}</div>`;
  }
  if (remaining > 0) {
    html += `<button type="button" class="btn btn-outline btn-block" data-action="load-more-history">Tampilkan lebih banyak (${remaining} lagi)</button>`;
  }
  return html;
}

export function renderRiwayat(derived, ui) {
  const blur = derived.preferences.privacyBlurEnabled;
  const seg = ui.riwayatSegment || "TRANSAKSI";
  const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived);

  let segmentBody = "";
  if (seg === "TRANSAKSI") {
    segmentBody = `
      ${renderCycleHeader(derived.activeCycle, derived.cycleOffset === 0)}
      <div class="search-wrap">
        <span class="search-icon">${iconSvg("search", 18)}</span>
        <input id="history-search-input" type="search" class="search-input" placeholder="Cari catatan, kategori, atau dompet" value="${escapeHtml(ui.historySearch)}" />
        <button type="button" id="clear-history-search-btn" class="search-clear" data-action="clear-history-search" aria-label="Hapus pencarian" ${ui.historySearch ? "" : "hidden"}>${iconSvg("close", 16)}</button>
      </div>
      <div class="chip-row">
        <button type="button" class="chip ${!ui.historyTypeFilter ? "selected" : ""}" data-action="filter-type" data-type="">Semua</button>
        <button type="button" class="chip ${ui.historyTypeFilter === "EXPENSE" ? "selected-expense" : ""}" data-action="filter-type" data-type="EXPENSE">Keluar</button>
        <button type="button" class="chip ${ui.historyTypeFilter === "INCOME" ? "selected-income" : ""}" data-action="filter-type" data-type="INCOME">Masuk</button>
        <button type="button" class="chip ${ui.historyTypeFilter === "TRANSFER" ? "selected" : ""}" data-action="filter-type" data-type="TRANSFER">Transfer</button>
        ${activeWallets.map((w) => `
          <button type="button" class="chip ${ui.historyWalletFilter === w.wallet.id ? "selected" : ""}" data-action="filter-wallet" data-wallet="${escapeHtml(w.wallet.id)}">${escapeHtml(w.wallet.name)}</button>
        `).join("")}
      </div>
      <div id="history-results" style="display:flex;flex-direction:column;gap:10px;">
        ${renderHistoryResults(derived, ui)}
      </div>
    `;
  } else if (seg === "ANGGARAN") {
    segmentBody = `
      ${renderCycleHeader(derived.activeCycle, derived.cycleOffset === 0)}

      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Target Tabungan</h2>
        <button type="button" class="btn btn-outline" style="min-height:38px;padding:6px 12px;" data-action="open-goal-modal">${iconSvg("plus", 15)} Target Baru</button>
      </div>

      ${derived.savingsGoals.length === 0 ? `
        <div class="card state-card" data-motion-card>
          <div style="color:var(--text-muted);">${iconSvg("savings", 30)}</div>
          <div style="font-weight:700;">Belum ada target tabungan</div>
          <div class="muted-text">Buat celengan tujuan seperti Dana Darurat, Laptop, atau Liburan dan pantau progresnya.</div>
          <button type="button" class="btn btn-primary" data-action="open-goal-modal">Buat Target Pertama</button>
        </div>
      ` : derived.savingsGoals.map((item) => `
        <div class="card" data-motion-card style="display:flex;flex-direction:column;gap:10px;">
          <div style="display:flex;align-items:center;gap:10px;">
            <span style="color:var(--primary);display:inline-flex;">${iconSvg("savings", 20)}</span>
            <div style="flex:1;min-width:0;">
              <div style="font-weight:700;">${escapeHtml(item.goal.title)}</div>
              <div class="muted-text tnum" style="font-size:12px;">Terkumpul ${item.percentage}% · Sisa ${escapeHtml(MoneyFormatter.formatRupiah(item.remainingAmount, blur))}</div>
            </div>
            <button type="button" class="link-btn" style="color:var(--primary);" data-action="open-topup-goal" data-id="${escapeHtml(item.goal.id)}">+ Tabung</button>
            <button type="button" class="icon-btn" data-action="delete-goal" data-id="${escapeHtml(item.goal.id)}" aria-label="Hapus target">${iconSvg("trash", 17)}</button>
          </div>
          <div class="progress-track"><div class="progress-fill" style="width:${item.percentage}%;"></div></div>
          <div style="display:flex;justify-content:space-between;font-size:12px;">
            <span class="tnum" style="color:var(--primary);font-weight:600;">${escapeHtml(MoneyFormatter.formatRupiah(item.goal.currentAmount, blur))}</span>
            <span class="muted-text tnum">Target ${escapeHtml(MoneyFormatter.formatRupiah(item.goal.targetAmount, blur))}</span>
          </div>
        </div>
      `).join("")}

      ${derived.expenseBreakdown.length > 0 ? `
        <div class="card" data-motion-card>
          <h3 class="section-title" data-word-reveal>Proporsi Pengeluaran</h3>
          <div class="stacked-bar">
            ${derived.expenseBreakdown.map((item) => `<div style="flex:${Math.max(2, item.percentage)};background:${resolveColorTokenCss(item.colorToken)};"></div>`).join("")}
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;">
            ${derived.expenseBreakdown.map((item) => `
              <div style="display:flex;align-items:center;gap:8px;font-size:13.5px;">
                <span style="width:10px;height:10px;border-radius:3px;background:${resolveColorTokenCss(item.colorToken)};flex-shrink:0;"></span>
                <span style="flex:1;">${escapeHtml(item.name)}</span>
                <span class="muted-text tnum">${item.percentage}%</span>
                <span class="tnum" style="font-weight:700;">${escapeHtml(MoneyFormatter.formatRupiah(item.totalAmount, blur))}</span>
              </div>
            `).join("")}
          </div>
        </div>
      ` : ""}

      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Anggaran per Kategori</h2>
        <button type="button" class="btn btn-outline" style="min-height:38px;padding:6px 12px;" data-action="open-budget-modal">${iconSvg("plus", 15)} Atur Batas</button>
      </div>

      ${derived.budgetProgress.length === 0 ? `
        <div class="card state-card" data-motion-card>
          <div style="color:var(--text-muted);">${iconSvg("pie", 30)}</div>
          <div style="font-weight:700;">Belum ada anggaran untuk siklus ini</div>
          <div class="muted-text">Pasang batas belanja per kategori agar mendapat peringatan saat mendekati 80%.</div>
          <button type="button" class="btn btn-primary" data-action="open-budget-modal">Buat Anggaran Pertama</button>
        </div>
      ` : derived.budgetProgress.map((item) => {
        const fillCls = item.alertLevel === BudgetAlertLevel.EXCEEDED ? "exceeded" : item.alertLevel === BudgetAlertLevel.WARNING ? "warning" : "";
        const statusText = item.alertLevel === BudgetAlertLevel.EXCEEDED ? `MELEBIHI · ${item.percentage}%` : item.alertLevel === BudgetAlertLevel.WARNING ? `PERINGATAN · ${item.percentage}%` : `AMAN · ${item.percentage}%`;
        return `
          <div class="card" data-motion-card style="display:flex;flex-direction:column;gap:8px;">
            <div style="display:flex;align-items:center;gap:10px;cursor:pointer;" data-action="edit-budget" data-category-id="${escapeHtml(item.category.id)}" data-limit="${item.budget.limitAmount}">
              <span style="color:var(--primary);display:inline-flex;">${iconSvg(item.category.iconKey, 20)}</span>
              <div style="flex:1;min-width:0;">
                <div style="font-weight:700;">${escapeHtml(item.category.name)}</div>
                <div class="tnum" style="font-size:12px;font-weight:600;color:${fillCls === "exceeded" ? "var(--expense)" : fillCls === "warning" ? "var(--warning)" : "var(--primary)"};">${statusText}</div>
              </div>
              <button type="button" class="icon-btn" data-action="delete-budget" data-id="${escapeHtml(item.budget.id)}" aria-label="Hapus anggaran">${iconSvg("trash", 17)}</button>
            </div>
            <div class="progress-track"><div class="progress-fill ${fillCls}" style="width:${Math.min(100, item.percentage)}%;"></div></div>
            <div style="display:flex;justify-content:space-between;font-size:12px;">
              <span class="muted-text tnum">${escapeHtml(MoneyFormatter.formatRupiah(item.spentAmount, blur))} / ${escapeHtml(MoneyFormatter.formatRupiah(item.budget.limitAmount, blur))}</span>
              <span class="tnum" style="font-weight:600;color:${item.remainingAmount >= 0 ? "var(--text-primary)" : "var(--expense)"};">${item.remainingAmount >= 0 ? `Sisa ${escapeHtml(MoneyFormatter.formatRupiah(item.remainingAmount, blur))}` : `Lebih ${escapeHtml(MoneyFormatter.formatRupiah(-item.remainingAmount, blur))}`}</span>
            </div>
          </div>
        `;
      }).join("")}
    `;
  } else {
    // Riwayat -> Jadwal (matches Screenshot 2's grouped cards + `Semua | Tepat waktu | Terlambat`!)
    const q = String(ui.historySearch || "").trim().toLowerCase();
    const statusFilter = ui.scheduleStatusFilter || "ALL";
    const list = derived.schedules
      .slice()
      .sort((a, b) => (b.dateEpochDay - a.dateEpochDay) || (b.startMinute - a.startMinute))
      .filter((s) => {
        if (statusFilter === "ON_TIME") return s.status === ScheduleStatus.ON_TIME || s.status === ScheduleStatus.DONE;
        if (statusFilter === "LATE") return s.status === ScheduleStatus.LATE;
        return true;
      })
      .filter((s) => !q || `${s.title} ${s.location} ${s.note}`.toLowerCase().includes(q));

    const byMonth = new Map();
    for (const s of list) {
      const mKey = s.dateKey.slice(0, 7);
      if (!byMonth.has(mKey)) {
        const [yy, mm] = mKey.split("-").map(Number);
        byMonth.set(mKey, { title: DateFormatter.formatMonthTitle(yy, mm), items: [] });
      }
      byMonth.get(mKey).items.push(s);
    }

    segmentBody = `
      <div class="search-wrap">
        <span class="search-icon">${iconSvg("search", 18)}</span>
        <input id="history-search-input" type="search" class="search-input" placeholder="Cari jadwal, lokasi, atau catatan" value="${escapeHtml(ui.historySearch)}" />
      </div>
      <div class="glass-segmented">
        ${[["ALL", "Semua"], ["ON_TIME", "Tepat waktu"], ["LATE", "Terlambat"]].map(([k, lbl]) => `
          <button type="button" class="glass-seg-btn ${statusFilter === k ? "active" : ""}" data-action="filter-sched-status" data-status="${k}">${lbl}</button>
        `).join("")}
      </div>
      <div class="muted-text" style="text-align:center;">${list.length} dari ${derived.schedules.length} jadwal · ${derived.scheduleStats.lateCount} terlambat</div>
      ${list.length === 0 ? `
        <div class="card state-card" data-motion-card>
          <div style="color:var(--text-muted);">${iconSvg("calendar", 30)}</div>
          <div style="font-weight:700;">Belum ada riwayat jadwal</div>
          <div class="muted-text">Jadwal kerja, rapat, dan pengingat tagihan Anda akan terekam rapi per bulan di sini.</div>
          <button type="button" class="btn btn-primary" data-action="open-schedule-modal">Tambah Jadwal</button>
        </div>
      ` : Array.from(byMonth.values()).map((grp) => `
        <div class="settings-group-label">${escapeHtml(grp.title)} · ${grp.items.length} sesi</div>
        <div class="card grouped-card" data-motion-card>
          ${grp.items.map((s) => {
            const b = DateFormatter.formatDayBadgeFromKey(s.dateKey);
            const pill = s.status === ScheduleStatus.ON_TIME || s.status === ScheduleStatus.DONE
              ? { label: "Tepat", cls: "ontime" }
              : s.status === ScheduleStatus.LATE
                ? { label: "Terlambat", cls: "late" }
                : { label: "Terjadwal", cls: "upcoming" };
            const sub = s.completedAt ? `Selesai ${DateFormatter.formatTime(s.completedAt)}` : ScheduleCalculator.formatTimeRange(s.startMinute, s.endMinute);
            return `
              <button type="button" class="profile-row" data-action="edit-schedule" data-id="${escapeHtml(s.id)}">
                <span class="date-badge-box">
                  <span class="date-badge-dow">${escapeHtml(b.dow)}</span>
                  <span class="date-badge-num tnum">${escapeHtml(b.day)}</span>
                </span>
                <span class="profile-row-body">
                  <div class="profile-row-title">${escapeHtml(s.title)}</div>
                  <div class="profile-row-sub">${escapeHtml(sub)}${s.location ? ` · ${escapeHtml(s.location)}` : ""}</div>
                </span>
                <span class="status-badge-pill ${pill.cls}">${pill.label}</span>
              </button>
            `;
          }).join("")}
        </div>
      `).join("")}
    `;
  }

  return `
    <div class="screen-top-actions">
      <button type="button" class="glass-circle-btn" data-action="set-riwayat-seg" data-seg="ANGGARAN" aria-label="Buka Anggaran & Statistik">
        ${iconSvg("trending", 20)}
      </button>
      <button type="button" class="glass-circle-btn" data-action="export-csv" aria-label="Export CSV">
        ${iconSvg("download", 20)}
      </button>
    </div>

    <div>
      <p class="screen-eyebrow">${escapeHtml(derived.activeCycle.label)}</p>
      <h1 class="screen-title" data-word-reveal>Riwayat</h1>
    </div>

    <div class="glass-segmented" role="tablist">
      ${[["TRANSAKSI", "Transaksi"], ["ANGGARAN", "Anggaran"], ["JADWAL", "Jadwal"]].map(([k, lbl]) => `
        <button type="button" class="glass-seg-btn ${seg === k ? "active" : ""}" role="tab" aria-selected="${seg === k}" data-action="set-riwayat-seg" data-seg="${k}">${lbl}</button>
      `).join("")}
    </div>

    ${segmentBody}
  `;
}

export function renderProfil(derived, ui) {
  const prefs = derived.preferences;
  const activeWalletsCount = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived).length;
  const isDarkSelected = prefs.themeMode === ThemeMode.DARK;
  const isSystemSelected = prefs.themeMode === ThemeMode.SYSTEM;

  return `
    <div class="screen-top-actions">
      <button type="button" class="glass-circle-btn" data-action="open-profile-modal" aria-label="Ubah profil lokal">
        ${iconSvg("edit", 19)}
      </button>
    </div>

    <section class="profile-id-card crystal-shimmer" data-motion-card data-action="open-profile-modal" role="button" tabindex="0">
      <img src="./icons/mascot-avatar.png" alt="" class="profile-watermark" aria-hidden="true" />
      <div class="profile-id-top">
        <span class="icon-tile" style="background:rgba(255,255,255,0.18);">${iconSvg("wallet", 18)}</span>
        <div>
          <div style="font-weight:800;font-size:15px;">SakuKu</div>
          <div style="font-size:12px;color:rgba(255,255,255,0.82);">Asisten keuangan &amp; jadwal lokal</div>
        </div>
      </div>
      <div class="profile-id-main">
        <img src="./icons/mascot-avatar.png" alt="Maskot Kuku" class="profile-avatar-lg" />
        <div style="min-width:0;">
          <h1 class="profile-name" data-word-reveal>${escapeHtml(prefs.displayName)}</h1>
          <p class="profile-role">${escapeHtml(prefs.profileRole)}</p>
        </div>
      </div>
      <div class="profile-pills">
        <span class="profile-pill">v3.0.0 Lokal</span>
        <span class="profile-pill">${activeWalletsCount} dompet</span>
        <span class="profile-pill">Siklus Tgl ${prefs.paydayStartDay}</span>
        <span class="profile-pill">${derived.schedules.length} jadwal</span>
      </div>
    </section>

    <div class="card grouped-card" data-motion-card>
      <button type="button" class="profile-row" data-action="open-stats">
        <span class="icon-tile purple">${iconSvg("trending", 19)}</span>
        <span class="profile-row-body">
          <div class="profile-row-title">Statistik &amp; Anggaran saya</div>
          <div class="profile-row-sub">Arus kas, batas anggaran kategori, dan target tabungan</div>
        </span>
        <span style="color:var(--text-muted);">${iconSvg("chevronright", 18)}</span>
      </button>
    </div>

    <div>
      <div class="settings-group-label">Dynamic Island &amp; Pengingat</div>
      <div class="card grouped-card" data-motion-card>
        <div class="profile-row static">
          <span class="icon-tile emerald">${iconSvg("bell", 18)}</span>
          <div class="profile-row-body">
            <div class="profile-row-title">Notifikasi Dynamic Island</div>
            <div class="profile-row-sub">Live pill pengingat di layar &amp; Web Notification lokal</div>
          </div>
          <button type="button" class="toggle-switch ${prefs.dynamicIslandEnabled ? "on" : ""}" data-action="toggle-dynamic-island" role="switch" aria-checked="${prefs.dynamicIslandEnabled}" aria-label="Aktifkan Dynamic Island"></button>
        </div>
        <button type="button" class="profile-row" data-action="trigger-island-test">
          <span class="icon-tile blue">${iconSvg("bolt", 18)}</span>
          <span class="profile-row-body">
            <div class="profile-row-title">Tes Dynamic Island sekarang</div>
            <div class="profile-row-sub">Tampilkan live pill countdown di atas layar &amp; uji notifikasi</div>
          </span>
          <span style="color:var(--text-muted);">${iconSvg("chevronright", 18)}</span>
        </button>
      </div>
    </div>

    <div>
      <div class="settings-group-label">Akun &amp; Keuangan</div>
      <div class="card grouped-card" data-motion-card>
        <button type="button" class="profile-row" data-action="open-profile-modal">
          <span class="icon-tile blue">${iconSvg("user", 18)}</span>
          <span class="profile-row-body">
            <div class="profile-row-title">Ubah profil lokal</div>
            <div class="profile-row-sub">${escapeHtml(prefs.displayName)} · ${escapeHtml(prefs.profileRole)}</div>
          </span>
          <span style="color:var(--text-muted);">${iconSvg("chevronright", 18)}</span>
        </button>

        <button type="button" class="profile-row" data-action="open-payday-modal">
          <span class="icon-tile cyan">${iconSvg("calendar", 18)}</span>
          <span class="profile-row-body">
            <div class="profile-row-title">Tanggal mulai siklus gajian</div>
            <div class="profile-row-sub">Aktif setiap tanggal ${prefs.paydayStartDay}</div>
          </span>
          <span style="color:var(--text-muted);">${iconSvg("chevronright", 18)}</span>
        </button>

        <button type="button" class="profile-row" data-action="toggle-profil-section" data-section="wallets">
          <span class="icon-tile emerald">${iconSvg("wallet", 18)}</span>
          <span class="profile-row-body">
            <div class="profile-row-title">Dompet &amp; Rekening</div>
            <div class="profile-row-sub">${derived.walletsWithBalance.length} dompet tersimpan</div>
          </span>
          <span style="color:var(--text-muted);">${iconSvg(ui.openProfilSection === "wallets" ? "chevronup" : "chevronright", 18)}</span>
        </button>
        ${ui.openProfilSection === "wallets" ? `
          <div style="padding:10px 16px 14px;border-top:1px solid var(--border);display:flex;flex-direction:column;gap:8px;">
            ${derived.walletsWithBalance.map((item) => `
              <div style="display:flex;align-items:center;gap:10px;">
                <span style="color:var(--primary);display:inline-flex;">${iconSvg(item.wallet.iconKey, 18)}</span>
                <div style="flex:1;min-width:0;">
                  <div style="font-size:14px;font-weight:600;">${escapeHtml(item.wallet.isArchived ? `${item.wallet.name} (Arsip)` : item.wallet.name)}</div>
                  <div class="muted-text tnum" style="font-size:12px;">${escapeHtml(MoneyFormatter.formatRupiah(item.currentBalance, prefs.privacyBlurEnabled))}</div>
                </div>
                <button type="button" class="icon-btn" data-action="edit-wallet" data-id="${escapeHtml(item.wallet.id)}" aria-label="Ubah dompet">${iconSvg("edit", 16)}</button>
                <button type="button" class="icon-btn" data-action="toggle-archive-wallet" data-id="${escapeHtml(item.wallet.id)}" aria-label="Arsipkan dompet">${iconSvg(item.wallet.isArchived ? "unarchive" : "archive", 16)}</button>
              </div>
            `).join("")}
            <button type="button" class="btn btn-outline btn-block" data-action="open-wallet-modal">${iconSvg("plus", 16)} Tambah Dompet</button>
          </div>
        ` : ""}

        <button type="button" class="profile-row" data-action="toggle-profil-section" data-section="presets">
          <span class="icon-tile amber">${iconSvg("bolt", 18)}</span>
          <span class="profile-row-body">
            <div class="profile-row-title">Template Catat Cepat</div>
            <div class="profile-row-sub">${derived.quickPresets.length} template aktif</div>
          </span>
          <span style="color:var(--text-muted);">${iconSvg(ui.openProfilSection === "presets" ? "chevronup" : "chevronright", 18)}</span>
        </button>
        ${ui.openProfilSection === "presets" ? `
          <div style="padding:10px 16px 14px;border-top:1px solid var(--border);display:flex;flex-direction:column;gap:8px;">
            ${derived.quickPresets.map((p) => `
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
                <div style="min-width:0;flex:1;">
                  <div style="font-size:14px;font-weight:600;">${escapeHtml(p.title)}</div>
                  <div class="muted-text tnum" style="font-size:12px;">${escapeHtml(MoneyFormatter.formatRupiah(p.amount))} · ${p.type === TransactionType.INCOME ? "Masuk" : "Keluar"}</div>
                </div>
                <button type="button" class="icon-btn" data-action="edit-preset" data-id="${escapeHtml(p.id)}" aria-label="Edit template">${iconSvg("edit", 16)}</button>
                <button type="button" class="icon-btn" data-action="delete-preset" data-id="${escapeHtml(p.id)}" aria-label="Hapus template">${iconSvg("trash", 16)}</button>
              </div>
            `).join("")}
            <button type="button" class="btn btn-outline btn-block" data-action="open-preset-modal">${iconSvg("plus", 16)} Tambah Template</button>
          </div>
        ` : ""}

        <button type="button" class="profile-row" data-action="toggle-profil-section" data-section="categories">
          <span class="icon-tile purple">${iconSvg("other", 18)}</span>
          <span class="profile-row-body">
            <div class="profile-row-title">Kategori Kustom</div>
            <div class="profile-row-sub">${derived.categories.length} total kategori</div>
          </span>
          <span style="color:var(--text-muted);">${iconSvg(ui.openProfilSection === "categories" ? "chevronup" : "chevronright", 18)}</span>
        </button>
        ${ui.openProfilSection === "categories" ? `
          <div style="padding:10px 16px 14px;border-top:1px solid var(--border);display:flex;flex-direction:column;gap:8px;">
            ${derived.categories.filter((c) => !c.isDefault).map((c) => `
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
                <span style="font-size:14px;">${escapeHtml(c.name)} (${c.type === "EXPENSE" ? "Keluar" : "Masuk"})</span>
                <button type="button" class="icon-btn" data-action="delete-category" data-id="${escapeHtml(c.id)}" aria-label="Hapus kategori">${iconSvg("trash", 16)}</button>
              </div>
            `).join("") || `<div class="muted-text">Belum ada kategori kustom.</div>`}
            <button type="button" class="btn btn-outline btn-block" data-action="open-category-modal">${iconSvg("plus", 16)} Tambah Kategori</button>
          </div>
        ` : ""}
      </div>
    </div>

    <div>
      <div class="settings-group-label">Tampilan</div>
      <div class="card grouped-card" data-motion-card>
        <div class="profile-row static">
          <span class="icon-tile indigo">${iconSvg("moon", 18)}</span>
          <div class="profile-row-body">
            <div class="profile-row-title">Mode gelap</div>
            <div class="profile-row-sub">${isDarkSelected ? "Selalu gelap" : "Tampilan terang Liquid Glass"}</div>
          </div>
          <button type="button" class="toggle-switch ${isDarkSelected ? "on" : ""}" data-action="set-theme" data-mode="${isDarkSelected ? ThemeMode.LIGHT : ThemeMode.DARK}" role="switch" aria-checked="${isDarkSelected}" aria-label="Mode gelap"></button>
        </div>
        <div class="profile-row static">
          <span class="icon-tile purple">${iconSvg("sun", 18)}</span>
          <div class="profile-row-body">
            <div class="profile-row-title">Ikuti tema sistem</div>
            <div class="profile-row-sub">Terang dan gelap mengikuti perangkat</div>
          </div>
          <button type="button" class="toggle-switch ${isSystemSelected ? "on" : ""}" data-action="set-theme" data-mode="${isSystemSelected ? ThemeMode.DARK : ThemeMode.SYSTEM}" role="switch" aria-checked="${isSystemSelected}" aria-label="Ikuti tema sistem"></button>
        </div>
        <div class="profile-row static">
          <span class="icon-tile slate">${iconSvg("eyeoff", 18)}</span>
          <div class="profile-row-body">
            <div class="profile-row-title">Samarkan nominal saldo</div>
            <div class="profile-row-sub">Sembunyikan angka Rupiah saat di tempat umum</div>
          </div>
          <button type="button" class="toggle-switch ${prefs.privacyBlurEnabled ? "on" : ""}" data-action="toggle-blur" role="switch" aria-checked="${prefs.privacyBlurEnabled}" aria-label="Samarkan saldo"></button>
        </div>
        <div style="padding:12px 16px 16px;border-top:1px solid var(--border);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:13.5px;font-weight:700;">Suasana Cuaca Langit</div>
          <div class="muted-text" style="font-size:12px;">Langit berubah otomatis mengikuti jam perangkat (Pagi, Siang, Sore, Malam Terang Bulan) + efek cuaca.</div>
          <div class="chip-row">
            ${WEATHER_MOOD_OPTIONS.map((opt) => `
              <button type="button" class="chip ${(prefs.weatherMood || WeatherMood.AUTO) === opt.id ? "selected" : ""}" data-action="set-weather-mood" data-mood="${opt.id}" style="display:inline-flex;align-items:center;gap:5px;">
                ${iconSvg(opt.icon, 14)} ${escapeHtml(opt.label)}
              </button>
            `).join("")}
          </div>
        </div>
      </div>
    </div>

    <div>
      <div class="settings-group-label">Keamanan &amp; Data Lokal</div>
      <div class="card grouped-card" data-motion-card>
        <div class="profile-row static">
          <span class="icon-tile emerald">${iconSvg("lock", 18)}</span>
          <div class="profile-row-body">
            <div class="profile-row-title">Kunci PIN Lokal</div>
            <div class="profile-row-sub">${prefs.pinHash ? "PIN aktif di browser ini" : "Pasang PIN 4-6 digit untuk melindungi data"}</div>
          </div>
          ${prefs.pinHash
            ? `<button type="button" class="btn btn-outline" style="min-height:36px;padding:6px 12px;" data-action="disable-pin">Nonaktifkan</button>`
            : `<button type="button" class="btn btn-outline" style="min-height:36px;padding:6px 12px;" data-action="open-pin-modal">Pasang PIN</button>`
          }
        </div>
        <div style="padding:14px 16px;border-top:1px solid var(--border);display:flex;flex-direction:column;gap:10px;">
          <div class="muted-text">Semua data tersimpan lokal di IndexedDB. File backup JSON v2 kompatibel penuh dengan SakuKu Android v3.0.0.</div>
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="export-csv">${iconSvg("download", 16)} Export CSV</button>
            <button type="button" class="btn btn-primary" data-action="export-json">${iconSvg("download", 16)} Backup JSON</button>
          </div>
          <button type="button" class="btn btn-outline btn-block" data-action="trigger-import-json">${iconSvg("upload", 16)} Restore dari Backup JSON</button>
          <input type="file" id="import-json-file" accept="application/json,.json" hidden />
        </div>
      </div>
    </div>
  `;
}

export function renderLockScreen(errorText) {
  return `
    <div class="lock-screen">
      <form class="card lock-card" id="unlock-pin-form" data-motion-card>
        <img src="./icons/mascot-avatar.png" alt="SakuKu" style="width:72px;height:72px;border-radius:50%;border:2px solid var(--primary);" />
        <h1 style="margin:0;font-size:22px;" data-word-reveal>SakuKu Terkunci</h1>
        <p class="muted-text" style="margin:0;">Masukkan PIN lokal Anda untuk mengakses catatan keuangan dan jadwal.</p>
        <input id="unlock-pin-input" type="password" inputmode="numeric" maxlength="6" class="field-input" placeholder="Masukkan PIN" style="text-align:center;font-size:20px;letter-spacing:6px;" required />
        ${errorText ? `<div class="field-error">${escapeHtml(errorText)}</div>` : ""}
        <button type="submit" class="btn btn-primary btn-block">Buka SakuKu</button>
      </form>
    </div>
  `;
}

export function renderModal(modal, derived) {
  if (!modal) return "";

  if (modal.kind === "TX") {
    const f = modal.form;
    const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived).map((w) => w.wallet);
    const matchingCats = derived.categories.filter((c) => c.type === f.type);
    const parsedAmt = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);

    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <form class="sheet-panel" id="tx-form">
          <div class="sheet-handle" aria-hidden="true"></div>
          <div class="modal-head">
            <h2 class="modal-title" data-word-reveal>${f.existingId ? "Ubah Transaksi" : "Catat Transaksi"}</h2>
            <div style="display:flex;gap:4px;">
              ${f.existingId ? `<button type="button" class="icon-btn" style="color:var(--expense);" data-action="ask-delete-tx" aria-label="Hapus transaksi">${iconSvg("trash", 19)}</button>` : ""}
              <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
            </div>
          </div>

          <div class="glass-segmented">
            ${[[TransactionType.EXPENSE, "Pengeluaran"], [TransactionType.INCOME, "Pemasukan"], [TransactionType.TRANSFER, "Transfer"]].map(([t, lbl]) => `
              <button type="button" class="glass-seg-btn ${f.type === t ? "active" : ""}" data-action="tx-set-type" data-type="${t}">${lbl}</button>
            `).join("")}
          </div>

          ${!f.existingId && derived.quickPresets.length > 0 ? `
            <div class="field">
              <span class="field-label">Isi Cepat dari Template</span>
              <div class="chip-row">
                ${derived.quickPresets.map((p) => `
                  <button type="button" class="chip" data-action="tx-apply-preset" data-id="${escapeHtml(p.id)}" style="display:inline-flex;align-items:center;gap:5px;">
                    ${iconSvg("bolt", 13)} ${escapeHtml(p.title)} · ${escapeHtml(MoneyFormatter.formatRupiah(p.amount))}
                  </button>
                `).join("")}
              </div>
            </div>
          ` : ""}

          <div class="field">
            <label class="field-label" for="tx-amount-input">Nominal (Rp)</label>
            <input id="tx-amount-input" type="text" inputmode="numeric" class="field-input tnum" placeholder="Contoh: 50000" value="${escapeHtml(f.amountDigits)}" required />
            <div class="chip-row">
              ${[10000, 25000, 50000, 100000].map((inc) => `
                <button type="button" class="amount-quick-pill tnum" data-action="tx-add-amount" data-delta="${inc}">+${inc / 1000}rb</button>
              `).join("")}
            </div>
            <div class="field-hint tnum">${parsedAmt ? escapeHtml(MoneyFormatter.formatRupiah(parsedAmt)) : ""}</div>
            ${modal.errorField === "amount" ? `<div class="field-error">${escapeHtml(modal.errorMessage)}</div>` : ""}
          </div>

          <div class="field">
            <span class="field-label">${f.type === TransactionType.TRANSFER ? "Dompet Asal" : "Dompet"}</span>
            <div class="chip-row">
              ${activeWallets.map((w) => `<button type="button" class="chip ${f.walletId === w.id ? "selected" : ""}" data-action="tx-set-wallet" data-id="${escapeHtml(w.id)}">${escapeHtml(w.name)}</button>`).join("")}
            </div>
          </div>

          ${f.type === TransactionType.TRANSFER ? `
            <div class="field">
              <span class="field-label">Dompet Tujuan</span>
              <div class="chip-row">
                ${activeWallets.map((w) => `<button type="button" class="chip ${f.targetWalletId === w.id ? "selected" : ""}" data-action="tx-set-target-wallet" data-id="${escapeHtml(w.id)}">${escapeHtml(w.name)}</button>`).join("")}
              </div>
              ${modal.errorField === "targetWallet" ? `<div class="field-error">${escapeHtml(modal.errorMessage)}</div>` : ""}
            </div>
          ` : `
            <div class="field">
              <span class="field-label">Kategori</span>
              <div class="chip-row">
                ${matchingCats.map((c) => `<button type="button" class="chip ${f.categoryId === c.id ? "selected" : ""}" data-action="tx-set-category" data-id="${escapeHtml(c.id)}">${escapeHtml(c.name)}</button>`).join("")}
              </div>
              ${modal.errorField === "category" ? `<div class="field-error">${escapeHtml(modal.errorMessage)}</div>` : ""}
            </div>
          `}

          <div class="field-row-2">
            <div class="field">
              <label class="field-label" for="tx-date-input">Tanggal</label>
              <input id="tx-date-input" type="date" class="field-input" value="${DateFormatter.toDateInputValue(f.occurredAt)}" />
            </div>
            <div class="field">
              <label class="field-label" for="tx-note-input">Catatan</label>
              <input id="tx-note-input" type="text" maxlength="120" class="field-input" placeholder="Opsional" value="${escapeHtml(f.note)}" />
            </div>
          </div>

          ${modal.errorField === "general" ? `<div class="field-error">${escapeHtml(modal.errorMessage)}</div>` : ""}

          <button type="submit" class="btn btn-primary btn-block">${f.existingId ? "Perbarui Transaksi" : "Simpan Transaksi"}</button>
        </form>
      </div>
    `;
  }

  if (modal.kind === "SCHEDULE") {
    const f = modal.form;
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <form class="sheet-panel" id="schedule-form">
          <div class="sheet-handle" aria-hidden="true"></div>
          <div class="modal-head">
            <h2 class="modal-title" data-word-reveal>${f.existingId ? "Ubah Jadwal" : "Tambah Jadwal & Pengingat"}</h2>
            <div style="display:flex;gap:4px;">
              ${f.existingId ? `<button type="button" class="icon-btn" style="color:var(--expense);" data-action="delete-schedule" data-id="${escapeHtml(f.existingId)}" aria-label="Hapus jadwal">${iconSvg("trash", 19)}</button>` : ""}
              <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
            </div>
          </div>

          <div class="field">
            <label class="field-label" for="sched-title-input">Nama Jadwal / Pengingat</label>
            <input id="sched-title-input" type="text" maxlength="64" class="field-input" placeholder="Contoh: Shift Kerja Pagi / Bayar Listrik" value="${escapeHtml(f.title)}" required />
          </div>

          <div class="chip-row">
            ${[[ScheduleCategory.WORK, "Jadwal Kerja"], [ScheduleCategory.MEETING, "Rapat"], [ScheduleCategory.BILL, "Tagihan"], [ScheduleCategory.PERSONAL, "Pribadi"]].map(([c, lbl]) => `
              <button type="button" class="chip ${f.category === c ? "selected" : ""}" data-action="sched-set-cat" data-cat="${c}">${lbl}</button>
            `).join("")}
          </div>

          <div class="field">
            <label class="field-label" for="sched-date-input">Tanggal</label>
            <input id="sched-date-input" type="date" class="field-input" value="${escapeHtml(f.dateKey)}" required />
          </div>

          <div class="field-row-2">
            <div class="field">
              <label class="field-label" for="sched-start-input">Jam Mulai</label>
              <input id="sched-start-input" type="time" class="field-input" value="${escapeHtml(f.startTime)}" />
            </div>
            <div class="field">
              <label class="field-label" for="sched-end-input">Jam Selesai</label>
              <input id="sched-end-input" type="time" class="field-input" value="${escapeHtml(f.endTime)}" />
            </div>
          </div>

          <div class="field-row-2">
            <div class="field">
              <label class="field-label" for="sched-loc-input">Lokasi (Opsional)</label>
              <input id="sched-loc-input" type="text" maxlength="60" class="field-input" placeholder="Kantor / WFH" value="${escapeHtml(f.location)}" />
            </div>
            <div class="field">
              <label class="field-label" for="sched-amt-input">Nominal Rp (Opsional)</label>
              <input id="sched-amt-input" type="text" inputmode="numeric" class="field-input tnum" placeholder="Honor / Tagihan" value="${escapeHtml(f.amountDigits)}" />
            </div>
          </div>

          <div class="field">
            <label class="field-label" for="sched-note-input">Catatan (Opsional)</label>
            <input id="sched-note-input" type="text" maxlength="140" class="field-input" value="${escapeHtml(f.note)}" />
          </div>

          <div class="field">
            <span class="field-label">Pengingat Sebelum Mulai</span>
            <div class="chip-row">
              ${[[-1, "Mati"], [0, "Tepat waktu"], [10, "10 mnt"], [15, "15 mnt"], [30, "30 mnt"], [60, "1 jam"]].map(([m, lbl]) => `
                <button type="button" class="chip ${f.reminderMinutesBefore === m ? "selected" : ""}" data-action="sched-set-rem" data-min="${m}">${lbl}</button>
              `).join("")}
            </div>
          </div>

          <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
            <div>
              <div style="font-size:14px;font-weight:700;">Tampilkan di Dynamic Island</div>
              <div class="muted-text" style="font-size:12px;">Live countdown di bagian atas aplikasi</div>
            </div>
            <button type="button" class="toggle-switch ${f.dynamicIslandEnabled ? "on" : ""}" data-action="sched-toggle-island" role="switch" aria-checked="${f.dynamicIslandEnabled}"></button>
          </div>

          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}

          <button type="submit" class="btn btn-primary btn-block">${f.existingId ? "Perbarui Jadwal" : "Simpan Jadwal"}</button>
        </form>
      </div>
    `;
  }

  if (modal.kind === "GOAL") {
    const f = modal.form;
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="goal-form">
          <div class="modal-head">
            <h2 class="modal-title" data-word-reveal>Target Tabungan Baru</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="field">
            <label class="field-label" for="goal-title-input">Nama Target</label>
            <input id="goal-title-input" type="text" maxlength="40" class="field-input" placeholder="Dana Darurat / Gadget" value="${escapeHtml(f.title)}" required />
          </div>
          <div class="field">
            <label class="field-label" for="goal-target-input">Target Dana (Rp)</label>
            <input id="goal-target-input" type="text" inputmode="numeric" class="field-input tnum" placeholder="5000000" value="${escapeHtml(f.targetDigits)}" required />
          </div>
          <div class="field">
            <label class="field-label" for="goal-current-input">Terkumpul Saat Ini (Rp)</label>
            <input id="goal-current-input" type="text" inputmode="numeric" class="field-input tnum" value="${escapeHtml(f.currentDigits)}" />
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Simpan</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "TOPUP_GOAL") {
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="topup-goal-form">
          <div class="modal-head">
            <h2 class="modal-title">Tabung ke ${escapeHtml(modal.title)}</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="field">
            <label class="field-label" for="topup-amt-input">Nominal Tambah (Rp)</label>
            <input id="topup-amt-input" type="text" inputmode="numeric" class="field-input tnum" placeholder="100000" value="${escapeHtml(modal.amountDigits)}" required />
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Tambah</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "PROFILE") {
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="profile-form">
          <div class="modal-head">
            <h2 class="modal-title" data-word-reveal>Ubah Profil Lokal</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="field">
            <label class="field-label" for="profile-name-input">Nama Panggilan / Lengkap</label>
            <input id="profile-name-input" type="text" maxlength="40" class="field-input" value="${escapeHtml(modal.displayName)}" required />
          </div>
          <div class="field">
            <label class="field-label" for="profile-role-input">Peran / Catatan Singkat</label>
            <input id="profile-role-input" type="text" maxlength="48" class="field-input" value="${escapeHtml(modal.profileRole)}" />
          </div>
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Simpan</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "DELETE_TX_CONFIRM") {
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <div class="dialog-panel">
          <h2 class="modal-title">Hapus Transaksi?</h2>
          <p class="muted-text" style="margin:0;">Anda masih dapat mengurungkan penghapusan melalui tombol Urungkan.</p>
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="button" class="btn btn-danger" data-action="confirm-delete-tx" data-id="${escapeHtml(modal.txId)}">Hapus</button>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.kind === "BUDGET") {
    const expenseCats = derived.categories.filter((c) => c.type === TransactionType.EXPENSE);
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="budget-form">
          <div class="modal-head">
            <h2 class="modal-title" data-word-reveal>Atur Anggaran Kategori</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="chip-row">
            ${expenseCats.map((c) => `<button type="button" class="chip ${modal.form.categoryId === c.id ? "selected" : ""}" data-action="budget-set-category" data-id="${escapeHtml(c.id)}">${escapeHtml(c.name)}</button>`).join("")}
          </div>
          <div class="field">
            <label class="field-label" for="budget-limit-input">Batas Anggaran (Rp)</label>
            <input id="budget-limit-input" type="text" inputmode="numeric" class="field-input tnum" value="${escapeHtml(modal.form.limitDigits)}" placeholder="1500000" required />
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Simpan</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "PAYDAY") {
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <div class="dialog-panel">
          <div class="modal-head">
            <h2 class="modal-title">Siklus Gajian</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div style="display:flex;align-items:center;justify-content:center;gap:16px;">
            <button type="button" class="btn btn-outline" data-action="payday-step" data-delta="-1">-</button>
            <strong class="tnum" style="font-size:20px;">Tanggal ${modal.day}</strong>
            <button type="button" class="btn btn-outline" data-action="payday-step" data-delta="1">+</button>
          </div>
          <div class="chip-row">
            ${[1, 5, 10, 25, 28].map((d) => `<button type="button" class="chip ${modal.day === d ? "selected" : ""}" data-action="payday-pick" data-day="${d}">Tgl ${d}</button>`).join("")}
          </div>
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="button" class="btn btn-primary" data-action="save-payday">Simpan</button>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.kind === "WALLET") {
    const f = modal.form;
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="wallet-form">
          <div class="modal-head">
            <h2 class="modal-title">${f.existingId ? "Ubah Dompet" : "Tambah Dompet"}</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="field">
            <label class="field-label" for="wallet-name-input">Nama Dompet</label>
            <input id="wallet-name-input" type="text" maxlength="30" class="field-input" value="${escapeHtml(f.name)}" placeholder="BCA / GoPay" required />
          </div>
          <div class="chip-row">
            ${[[WalletType.CASH, "Tunai"], [WalletType.BANK, "Bank"], [WalletType.EWALLET, "E-Wallet"]].map(([wt, lbl]) => `
              <button type="button" class="chip ${f.type === wt ? "selected" : ""}" data-action="wallet-set-type" data-type="${wt}">${lbl}</button>
            `).join("")}
          </div>
          <div class="field">
            <label class="field-label" for="wallet-balance-input">Saldo Awal (Rp)</label>
            <input id="wallet-balance-input" type="text" inputmode="numeric" class="field-input tnum" value="${escapeHtml(f.initialBalanceDigits)}" />
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Simpan</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "CATEGORY") {
    const f = modal.form;
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="category-form">
          <div class="modal-head">
            <h2 class="modal-title">Tambah Kategori</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="field">
            <label class="field-label" for="cat-name-input">Nama Kategori</label>
            <input id="cat-name-input" type="text" maxlength="28" class="field-input" value="${escapeHtml(f.name)}" required />
          </div>
          <div class="chip-row">
            <button type="button" class="chip ${f.type === TransactionType.EXPENSE ? "selected" : ""}" data-action="cat-set-type" data-type="EXPENSE">Pengeluaran</button>
            <button type="button" class="chip ${f.type === TransactionType.INCOME ? "selected" : ""}" data-action="cat-set-type" data-type="INCOME">Pemasukan</button>
          </div>
          <div class="chip-row">
            ${CATEGORY_ICON_OPTIONS.map(([k, lbl]) => `<button type="button" class="chip ${f.iconKey === k ? "selected" : ""}" data-action="cat-set-icon" data-key="${k}">${lbl}</button>`).join("")}
          </div>
          <div class="chip-row">
            ${COLOR_TOKEN_OPTIONS.map(([t, lbl]) => `<button type="button" class="chip ${f.colorToken === t ? "selected" : ""}" data-action="cat-set-color" data-token="${t}">${lbl}</button>`).join("")}
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Simpan</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "PRESET") {
    const f = modal.form;
    const presetType = f.type === TransactionType.INCOME ? TransactionType.INCOME : TransactionType.EXPENSE;
    const matchingCats = derived.categories.filter((c) => c.type === presetType);
    const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived).map((w) => w.wallet);
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="preset-form">
          <div class="modal-head">
            <h2 class="modal-title">${f.existingId ? "Ubah Template Cepat" : "Tambah Template Cepat"}</h2>
            <div style="display:flex;gap:4px;">
              ${f.existingId ? `<button type="button" class="icon-btn" style="color:var(--expense);" data-action="delete-preset" data-id="${escapeHtml(f.existingId)}" aria-label="Hapus template">${iconSvg("trash", 18)}</button>` : ""}
              <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
            </div>
          </div>
          <div class="glass-segmented">
            <button type="button" class="glass-seg-btn ${presetType === TransactionType.EXPENSE ? "active" : ""}" data-action="preset-set-type" data-type="EXPENSE">Pengeluaran</button>
            <button type="button" class="glass-seg-btn ${presetType === TransactionType.INCOME ? "active" : ""}" data-action="preset-set-type" data-type="INCOME">Pemasukan</button>
          </div>
          <div class="field">
            <label class="field-label" for="preset-title-input">Label Tombol</label>
            <input id="preset-title-input" type="text" maxlength="24" class="field-input" value="${escapeHtml(f.title)}" placeholder="Contoh: Kopi / Bensin" required />
          </div>
          <div class="field">
            <label class="field-label" for="preset-amount-input">Nominal (Rp)</label>
            <input id="preset-amount-input" type="text" inputmode="numeric" class="field-input tnum" value="${escapeHtml(f.amountDigits)}" required />
          </div>
          <div class="field">
            <label class="field-label" for="preset-note-input">Catatan Default (Opsional)</label>
            <input id="preset-note-input" type="text" maxlength="120" class="field-input" value="${escapeHtml(f.note || "")}" placeholder="Otomatis ikut tercatat saat 1-tap" />
          </div>
          <div class="field">
            <span class="field-label">Kategori</span>
            <div class="chip-row">
              ${matchingCats.map((c) => `<button type="button" class="chip ${f.categoryId === c.id ? "selected" : ""}" data-action="preset-set-cat" data-id="${escapeHtml(c.id)}">${escapeHtml(c.name)}</button>`).join("")}
            </div>
          </div>
          <div class="field">
            <span class="field-label">Dompet</span>
            <div class="chip-row">
              ${activeWallets.map((w) => `<button type="button" class="chip ${f.walletId === w.id ? "selected" : ""}" data-action="preset-set-wallet" data-id="${escapeHtml(w.id)}">${escapeHtml(w.name)}</button>`).join("")}
            </div>
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">${f.existingId ? "Perbarui" : "Simpan"}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "PIN") {
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <form class="dialog-panel" id="pin-form">
          <div class="modal-head">
            <h2 class="modal-title">Pasang PIN Lokal</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <div class="field">
            <label class="field-label" for="pin-new-input">PIN Baru (4-6 digit)</label>
            <input id="pin-new-input" type="password" inputmode="numeric" maxlength="6" class="field-input" value="${escapeHtml(modal.pin)}" required />
          </div>
          <div class="field">
            <label class="field-label" for="pin-confirm-input">Ulangi PIN</label>
            <input id="pin-confirm-input" type="password" inputmode="numeric" maxlength="6" class="field-input" value="${escapeHtml(modal.confirmPin)}" required />
          </div>
          ${modal.error ? `<div class="field-error">${escapeHtml(modal.error)}</div>` : ""}
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="submit" class="btn btn-primary">Aktifkan PIN</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.kind === "RESTORE_PREVIEW") {
    const d = modal.data;
    return `
      <div class="modal-backdrop center" data-action="backdrop-close">
        <div class="dialog-panel">
          <h2 class="modal-title">Pulihkan Data Backup?</h2>
          <p class="muted-text" style="margin:0;">
            File backup valid:<br/>
            - ${d.wallets.length} dompet<br/>
            - ${d.categories.length} kategori<br/>
            - ${d.transactions.length} transaksi<br/>
            - ${d.budgets.length} anggaran<br/>
            - ${(d.schedules || []).length} jadwal<br/>
            - ${(d.savingsGoals || []).length} target tabungan
          </p>
          <div class="btn-row">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="button" class="btn btn-primary" data-action="confirm-restore">Pulihkan Sekarang</button>
          </div>
        </div>
      </div>
    `;
  }

  return "";
}
