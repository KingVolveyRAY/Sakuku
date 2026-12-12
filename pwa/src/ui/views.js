import {
  BudgetAlertLevel,
  DateFormatter,
  MoneyFormatter,
  ThemeMode,
  TransactionType,
  WalletType,
} from "../domain/finance.js";
import {
  CATEGORY_ICON_OPTIONS,
  COLOR_TOKEN_OPTIONS,
  escapeHtml,
  iconSvg,
  resolveColorTokenCss,
} from "./icons.js";

function renderCycleBar(cycleLabel, cycleOffset) {
  return `
    <div class="cycle-bar" role="region" aria-label="Periode siklus">
      <button type="button" class="icon-btn" data-action="shift-cycle" data-delta="-1" aria-label="Siklus sebelumnya">
        ${iconSvg("chevronLeft", 20)}
      </button>
      <div class="cycle-center">
        <span class="cycle-label">${escapeHtml(cycleLabel)}</span>
        ${cycleOffset !== 0 ? `<button type="button" class="btn btn-text" style="min-height:36px;padding:0 8px;font-size:12px;" data-action="reset-cycle">Siklus ini</button>` : ""}
      </div>
      <button type="button" class="icon-btn" data-action="shift-cycle" data-delta="1" aria-label="Siklus berikutnya">
        ${iconSvg("chevronRight", 20)}
      </button>
    </div>
  `;
}

function renderTransactionRow(tx, walletsById, categoriesById, blur) {
  const wallet = walletsById.get(tx.walletId);
  const targetWallet = tx.targetWalletId ? walletsById.get(tx.targetWalletId) : null;
  const category = tx.categoryId ? categoriesById.get(tx.categoryId) : null;

  const title = tx.type === TransactionType.TRANSFER ? "Pindah Saldo" : (category?.name || "Lainnya");
  const baseSub = tx.type === TransactionType.TRANSFER
    ? `${wallet?.name || "-"} -> ${targetWallet?.name || "-"}`
    : (wallet?.name || "-");
  const subtitle = tx.note ? `${baseSub} · ${tx.note}` : baseSub;

  const cls = tx.type === TransactionType.INCOME
    ? "income"
    : tx.type === TransactionType.EXPENSE
      ? "expense"
      : "transfer";
  const amountCls = tx.type === TransactionType.INCOME
    ? "text-income"
    : tx.type === TransactionType.EXPENSE
      ? "text-expense"
      : "text-transfer";
  const iconKey = tx.type === TransactionType.TRANSFER ? "transfer" : (category?.iconKey || "other");

  return `
    <button type="button" class="tx-row" data-motion-card data-action="edit-tx" data-id="${escapeHtml(tx.id)}">
      <span class="tx-icon-box ${cls}">${iconSvg(iconKey, 20)}</span>
      <span class="tx-meta">
        <span class="tx-title" style="display:block;">${escapeHtml(title)}</span>
        <span class="tx-sub" style="display:block;">${escapeHtml(subtitle)}</span>
      </span>
      <span class="tx-right">
        <span class="tx-amount tnum ${amountCls}">${escapeHtml(MoneyFormatter.formatSignedRupiah(tx.amount, tx.type, blur))}</span>
        <span class="tx-time tnum">${escapeHtml(DateFormatter.formatTime(tx.occurredAt))}</span>
      </span>
    </button>
  `;
}

function renderEmptyState({ title, description, icon = "receipt", actionLabel = null, actionAttr = "" }) {
  return `
    <div class="state-card" data-motion-card>
      <div style="color:var(--text-muted);">${iconSvg(icon, 32)}</div>
      <div style="font-size:16px;font-weight:700;color:var(--text-primary);" data-word-reveal>${escapeHtml(title)}</div>
      <div class="muted-text" style="max-width:340px;">${escapeHtml(description)}</div>
      ${actionLabel ? `<button type="button" class="btn btn-primary" ${actionAttr}>${escapeHtml(actionLabel)}</button>` : ""}
    </div>
  `;
}

export function renderLockScreen(errorText) {
  return `
    <main class="lock-screen">
      <div class="lock-card" data-motion-card>
        <div class="lock-badge">${iconSvg("lock", 28)}</div>
        <h1 class="lock-title" style="margin:0;font-size:22px;" data-word-reveal>SakuKu Terkunci</h1>
        <p class="muted-text" style="margin:0;">Masukkan PIN lokal Anda untuk melihat dan mencatat data keuangan.</p>
        <form id="unlock-form" class="card-stack" style="width:100%;">
          <div class="field-group" style="text-align:left;">
            <label class="field-label" for="unlock-pin-input">PIN Aplikasi</label>
            <input id="unlock-pin-input" name="pin" type="password" inputmode="numeric" maxlength="8" autocomplete="current-password" class="text-input tnum ${errorText ? "error" : ""}" placeholder="Masukkan PIN 4-6 digit" required />
            ${errorText ? `<div class="field-error" role="alert">${escapeHtml(errorText)}</div>` : ""}
          </div>
          <button type="submit" class="btn btn-primary btn-full">Buka Kunci</button>
        </form>
      </div>
    </main>
  `;
}

export function renderBeranda(derived) {
  const {
    activeCycle,
    cycleOffset,
    preferences,
    summary,
    walletsWithBalance,
    quickPresets,
    cycleTransactions,
    walletsById,
    categoriesById,
  } = derived;
  const blur = preferences.privacyBlurEnabled;
  const activeWallets = walletsWithBalance.filter((item) => !item.wallet.isArchived);
  const recent = cycleTransactions.slice(0, 5);

  return `
    ${renderCycleBar(activeCycle.label, cycleOffset)}

    <section class="card hero-glass" data-motion-card aria-label="Ringkasan Saldo">
      <div class="hero-top">
        <span class="muted-text" data-word-reveal>Total Saldo Aktif</span>
        <button type="button" class="icon-btn" data-action="toggle-blur" aria-label="${blur ? "Tampilkan saldo" : "Samarkan saldo"}" title="${blur ? "Tampilkan saldo" : "Samarkan saldo"}">
          ${iconSvg(blur ? "eyeOff" : "eye", 20)}
        </button>
      </div>
      <p class="hero-amount tnum">${escapeHtml(MoneyFormatter.formatRupiah(summary.totalBalance, blur))}</p>
      <hr class="divider" />
      <div class="stat-grid">
        <div class="stat-item">
          <span class="stat-label">Masuk</span>
          <span class="stat-value tnum text-income">+${escapeHtml(MoneyFormatter.formatRupiah(summary.cycleIncome, blur))}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">Keluar</span>
          <span class="stat-value tnum text-expense">-${escapeHtml(MoneyFormatter.formatRupiah(summary.cycleExpense, blur))}</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">Selisih</span>
          <span class="stat-value tnum ${summary.netCashflow >= 0 ? "text-income" : "text-expense"}">${escapeHtml(MoneyFormatter.formatRupiah(summary.netCashflow, blur))}</span>
        </div>
      </div>
    </section>

    ${activeWallets.length > 0 ? `
      <section class="card-stack" aria-label="Dompet Anda">
        <h2 class="section-title" data-word-reveal>Dompet Anda</h2>
        <div class="h-scroll" data-lenis-prevent-horizontal>
          ${activeWallets.map(({ wallet, currentBalance }) => `
            <div class="wallet-mini-card" data-motion-card>
              <div class="wallet-mini-head">
                <span style="color:var(--primary);display:inline-flex;">${iconSvg(wallet.iconKey, 18)}</span>
                <span>${escapeHtml(wallet.name)}</span>
              </div>
              <div class="wallet-mini-bal tnum">${escapeHtml(MoneyFormatter.formatRupiah(currentBalance, blur))}</div>
            </div>
          `).join("")}
        </div>
      </section>
    ` : ""}

    ${quickPresets.length > 0 ? `
      <section class="card-stack" aria-label="Template Catat Cepat">
        <h2 class="section-title" data-word-reveal>Template Catat Cepat</h2>
        <div class="h-scroll" data-lenis-prevent-horizontal>
          ${quickPresets.map((p) => `
            <button type="button" class="preset-chip" data-motion-card data-action="open-preset" data-id="${escapeHtml(p.id)}">
              <span style="color:var(--primary);display:inline-flex;">${iconSvg("bolt", 16)}</span>
              <span>
                <span class="preset-chip-title">${escapeHtml(p.title)}</span>
                <span class="preset-chip-amt tnum">${escapeHtml(MoneyFormatter.formatRupiah(p.amount, blur))}</span>
              </span>
            </button>
          `).join("")}
        </div>
      </section>
    ` : ""}

    <section class="card-stack" aria-label="Transaksi Siklus Ini">
      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Transaksi Siklus Ini</h2>
        ${cycleTransactions.length > 0 ? `<button type="button" class="btn btn-text" data-action="switch-tab" data-tab="RIWAYAT">Lihat Semua</button>` : ""}
      </div>
      ${recent.length === 0 ? renderEmptyState({
        title: "Belum ada catatan di siklus ini",
        description: "Catat pemasukan, pengeluaran, atau pindah saldo antar dompet dalam hitungan detik.",
        actionLabel: "Catat Transaksi Pertama",
        actionAttr: 'data-action="open-new-tx"',
      }) : `
        <div class="tx-list">
          ${recent.map((tx) => renderTransactionRow(tx, walletsById, categoriesById, blur)).join("")}
        </div>
      `}
    </section>
  `;
}

export function renderHistoryResults(derived, ui) {
  const {
    cycleTransactions,
    walletsById,
    categoriesById,
    preferences,
  } = derived;
  const blur = preferences.privacyBlurEnabled;
  const q = ui.historySearch.trim().toLowerCase();

  const filtered = cycleTransactions.filter((tx) => {
    if (ui.historyTypeFilter && tx.type !== ui.historyTypeFilter) return false;
    if (ui.historyWalletFilter && tx.walletId !== ui.historyWalletFilter && tx.targetWalletId !== ui.historyWalletFilter) {
      return false;
    }
    if (q) {
      const catName = tx.categoryId ? (categoriesById.get(tx.categoryId)?.name || "") : "Pindah Saldo";
      const walletName = walletsById.get(tx.walletId)?.name || "";
      const targetName = tx.targetWalletId ? (walletsById.get(tx.targetWalletId)?.name || "") : "";
      const hay = `${tx.note} ${catName} ${walletName} ${targetName}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  const netFiltered = filtered.reduce((acc, tx) => {
    if (tx.type === TransactionType.INCOME) return acc + tx.amount;
    if (tx.type === TransactionType.EXPENSE) return acc - tx.amount;
    return acc;
  }, 0);

  const hasFilters = Boolean(q || ui.historyTypeFilter || ui.historyWalletFilter);

  const grouped = new Map();
  const nowMs = Date.now();
  for (const tx of filtered) {
    const key = DateFormatter.localDateKey(tx.occurredAt);
    if (!grouped.has(key)) {
      grouped.set(key, {
        label: DateFormatter.formatDayHeader(tx.occurredAt, nowMs),
        items: [],
      });
    }
    grouped.get(key).items.push(tx);
  }

  return `
    <div class="summary-bar">
      <span class="muted-text">${filtered.length} transaksi</span>
      <span class="tnum ${netFiltered >= 0 ? "text-income" : "text-expense"}">
        Arus bersih: ${escapeHtml(MoneyFormatter.formatRupiah(netFiltered, blur))}
      </span>
    </div>

    ${filtered.length === 0 ? (
      hasFilters
        ? renderEmptyState({
          title: "Tidak ada transaksi yang cocok",
          description: "Coba ubah kata kunci pencarian atau reset filter untuk melihat seluruh catatan.",
          actionLabel: "Reset Filter",
          actionAttr: 'data-action="reset-history-filters"',
        })
        : renderEmptyState({
          title: "Belum ada transaksi di periode ini",
          description: "Mulai catat pemasukan atau pengeluaran agar riwayat keuangan tercatat rapi.",
          actionLabel: "Tambah Transaksi",
          actionAttr: 'data-action="open-new-tx"',
        })
    ) : Array.from(grouped.values()).map((group) => `
      <div class="card-stack" style="gap:8px;">
        <div class="date-group-header">${escapeHtml(group.label)}</div>
        <div class="tx-list">
          ${group.items.map((tx) => renderTransactionRow(tx, walletsById, categoriesById, blur)).join("")}
        </div>
      </div>
    `).join("")}
  `;
}

export function renderRiwayat(derived, ui) {
  const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived);

  return `
    ${renderCycleBar(derived.activeCycle.label, derived.cycleOffset)}

    <div class="input-with-icon">
      <span class="leading-icon">${iconSvg("search", 18)}</span>
      <input
        id="history-search-input"
        type="text"
        class="text-input"
        placeholder="Cari catatan, kategori, atau dompet"
        value="${escapeHtml(ui.historySearch)}"
        aria-label="Cari transaksi"
      />
      <button type="button" id="clear-history-search-btn" class="icon-btn trailing-btn" data-action="clear-history-search" aria-label="Hapus pencarian" ${ui.historySearch ? "" : "hidden"}>
        ${iconSvg("close", 18)}
      </button>
    </div>

    <div class="card-stack" style="gap:8px;">
      <div class="h-scroll" data-lenis-prevent-horizontal role="group" aria-label="Filter tipe transaksi">
        <button type="button" class="chip-btn ${ui.historyTypeFilter === null ? "active" : ""}" data-action="filter-type" data-type="">Semua Tipe</button>
        <button type="button" class="chip-btn ${ui.historyTypeFilter === TransactionType.EXPENSE ? "active-expense" : ""}" data-action="filter-type" data-type="${TransactionType.EXPENSE}">Keluar</button>
        <button type="button" class="chip-btn ${ui.historyTypeFilter === TransactionType.INCOME ? "active-income" : ""}" data-action="filter-type" data-type="${TransactionType.INCOME}">Masuk</button>
        <button type="button" class="chip-btn ${ui.historyTypeFilter === TransactionType.TRANSFER ? "active" : ""}" data-action="filter-type" data-type="${TransactionType.TRANSFER}">Transfer</button>
      </div>
      <div class="h-scroll" data-lenis-prevent-horizontal role="group" aria-label="Filter dompet">
        <button type="button" class="chip-btn ${ui.historyWalletFilter === null ? "active" : ""}" data-action="filter-wallet" data-wallet="">Semua Dompet</button>
        ${activeWallets.map(({ wallet }) => `
          <button type="button" class="chip-btn ${ui.historyWalletFilter === wallet.id ? "active" : ""}" data-action="filter-wallet" data-wallet="${escapeHtml(wallet.id)}">${escapeHtml(wallet.name)}</button>
        `).join("")}
      </div>
    </div>

    <div id="history-results" class="card-stack" style="gap:10px;">
      ${renderHistoryResults(derived, ui)}
    </div>
  `;
}

export function renderAnggaran(derived) {
  const { activeCycle, cycleOffset, preferences, budgetProgress, expenseBreakdown, categories } = derived;
  const blur = preferences.privacyBlurEnabled;
  const expenseCategories = categories.filter((c) => c.type === TransactionType.EXPENSE);

  const totalLimit = budgetProgress.reduce((s, item) => s + item.budget.limitAmount, 0);
  const totalSpent = budgetProgress.reduce((s, item) => s + item.spentAmount, 0);
  const overallPct = totalLimit > 0 ? Math.round((totalSpent / totalLimit) * 100) : 0;
  const overallFraction = totalLimit > 0 ? Math.min(100, Math.max(0, (totalSpent / totalLimit) * 100)) : 0;
  const overallColor = overallPct >= 100 ? "var(--expense)" : overallPct >= 80 ? "var(--warning)" : "var(--primary)";

  return `
    ${renderCycleBar(activeCycle.label, cycleOffset)}

    ${budgetProgress.length > 0 ? `
      <section class="card card-stack" data-motion-card aria-label="Total Anggaran Kategori">
        <div class="section-header">
          <h2 class="section-title" data-word-reveal>Total Anggaran Kategori</h2>
          <span class="tnum" style="font-size:18px;font-weight:700;color:${overallColor};">${overallPct}%</span>
        </div>
        <div class="progress-track">
          <div class="progress-fill" style="width:${overallFraction}%;background-color:${overallColor};"></div>
        </div>
        <div class="section-header">
          <span class="muted-text tnum">Terpakai: ${escapeHtml(MoneyFormatter.formatRupiah(totalSpent, blur))}</span>
          <span class="tnum" style="font-size:13px;font-weight:600;">Batas: ${escapeHtml(MoneyFormatter.formatRupiah(totalLimit, blur))}</span>
        </div>
      </section>
    ` : ""}

    ${expenseBreakdown.length > 0 ? `
      <section class="card card-stack" data-motion-card aria-label="Proporsi Pengeluaran">
        <h2 class="section-title" data-word-reveal>Proporsi Pengeluaran</h2>
        <div class="stacked-bar">
          ${expenseBreakdown.map((item) => `
            <div class="stacked-seg" style="flex:${Math.max(1, item.totalAmount)} 1 0;background-color:${resolveColorTokenCss(item.colorToken)};" title="${escapeHtml(item.name)}: ${item.percentage}%"></div>
          `).join("")}
        </div>
        <div class="card-stack" style="gap:8px;">
          ${expenseBreakdown.map((item) => `
            <div class="legend-row">
              <div class="legend-left">
                <span class="legend-dot" style="background-color:${resolveColorTokenCss(item.colorToken)};"></span>
                <span style="font-weight:500;">${escapeHtml(item.name)}</span>
              </div>
              <span class="tnum muted-text">${item.percentage}% · ${escapeHtml(MoneyFormatter.formatRupiah(item.totalAmount, blur))}</span>
            </div>
          `).join("")}
        </div>
      </section>
    ` : ""}

    <section class="card-stack" aria-label="Batas per Kategori">
      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Batas per Kategori</h2>
        <button type="button" class="btn btn-outline" data-action="open-budget-modal" ${expenseCategories.length === 0 ? "disabled" : ""}>
          ${iconSvg("plus", 18)} Atur Anggaran
        </button>
      </div>

      ${budgetProgress.length === 0 ? renderEmptyState({
        title: "Belum ada anggaran untuk siklus ini",
        description: "Pasang batas belanja per kategori agar Anda mendapat tanda peringatan saat mendekati 80%.",
        icon: "pie",
        actionLabel: "Buat Anggaran Pertama",
        actionAttr: 'data-action="open-budget-modal"',
      }) : budgetProgress.map((item) => {
        const barColor = item.alertLevel === BudgetAlertLevel.EXCEEDED
          ? "var(--expense)"
          : item.alertLevel === BudgetAlertLevel.WARNING
            ? "var(--warning)"
            : "var(--primary)";
        const badgeCls = item.alertLevel === BudgetAlertLevel.EXCEEDED
          ? "exceeded"
          : item.alertLevel === BudgetAlertLevel.WARNING
            ? "warning"
            : "safe";
        const statusText = item.alertLevel === BudgetAlertLevel.EXCEEDED
          ? `MELEBIHI · ${item.percentage}%`
          : item.alertLevel === BudgetAlertLevel.WARNING
            ? `PERINGATAN · ${item.percentage}%`
            : `AMAN · ${item.percentage}%`;
        const fillPct = Math.min(100, Math.max(0, item.percentage));

        return `
          <div class="card card-stack" data-motion-card style="gap:10px;border-color:${item.alertLevel === BudgetAlertLevel.EXCEEDED ? "var(--expense)" : "var(--glass-border)"};">
            <div class="settings-row">
              <button type="button" class="budget-edit-btn" data-action="edit-budget" data-category-id="${escapeHtml(item.category.id)}" data-limit="${item.budget.limitAmount}">
                <span style="color:${barColor};display:inline-flex;">${iconSvg(item.category.iconKey, 20)}</span>
                <span>
                  <span style="display:block;font-weight:700;">${escapeHtml(item.category.name)}</span>
                  <span class="status-badge ${badgeCls}">${escapeHtml(statusText)}</span>
                </span>
              </button>
              <button type="button" class="icon-btn" data-action="delete-budget" data-id="${escapeHtml(item.budget.id)}" aria-label="Hapus anggaran ${escapeHtml(item.category.name)}">
                ${iconSvg("trash", 18)}
              </button>
            </div>
            <div class="progress-track">
              <div class="progress-fill" style="width:${fillPct}%;background-color:${barColor};"></div>
            </div>
            <div class="section-header">
              <span class="muted-text tnum">Terpakai: ${escapeHtml(MoneyFormatter.formatRupiah(item.spentAmount, blur))}</span>
              <span class="tnum" style="font-size:12px;font-weight:600;">
                ${item.remainingAmount >= 0
                  ? `Sisa ${escapeHtml(MoneyFormatter.formatRupiah(item.remainingAmount, blur))}`
                  : `Lebih ${escapeHtml(MoneyFormatter.formatRupiah(Math.abs(item.remainingAmount), blur))}`}
              </span>
            </div>
          </div>
        `;
      }).join("")}
    </section>
  `;
}

export function renderPengaturan(derived, ui) {
  const { preferences, walletsWithBalance, quickPresets, categories } = derived;
  const customCats = categories.filter((c) => !c.isDefault);
  const hasPin = Boolean(preferences.pinHash);

  return `
    <section class="card card-stack" data-motion-card aria-label="Tampilan dan Siklus Gajian">
      <h2 class="section-title" data-word-reveal>Tampilan & Siklus Gajian</h2>
      <div class="field-group">
        <span class="muted-text">Tema Aplikasi</span>
        <div class="segmented" role="group" aria-label="Tema Aplikasi">
          <button type="button" class="segmented-btn ${preferences.themeMode === ThemeMode.SYSTEM ? "active" : ""}" data-action="set-theme" data-mode="${ThemeMode.SYSTEM}">Sistem</button>
          <button type="button" class="segmented-btn ${preferences.themeMode === ThemeMode.LIGHT ? "active" : ""}" data-action="set-theme" data-mode="${ThemeMode.LIGHT}">Terang</button>
          <button type="button" class="segmented-btn ${preferences.themeMode === ThemeMode.DARK ? "active" : ""}" data-action="set-theme" data-mode="${ThemeMode.DARK}">Gelap</button>
        </div>
      </div>
      <hr class="divider" style="margin:4px 0;" />
      <div class="settings-row">
        <div class="settings-row-main">
          <div class="settings-row-title">Tanggal Mulai Siklus Gajian</div>
          <div class="settings-row-sub">Aktif: setiap tanggal ${preferences.paydayStartDay}</div>
        </div>
        <button type="button" class="btn btn-outline" data-action="open-payday-modal">Ubah</button>
      </div>
    </section>

    <section class="card card-stack" data-motion-card aria-label="Keamanan Lokal">
      <h2 class="section-title" data-word-reveal>Keamanan Lokal</h2>
      <div class="settings-row">
        <div class="settings-row-main">
          <div class="settings-row-title">Kunci PIN Aplikasi</div>
          <div class="settings-row-sub">${hasPin ? "PIN lokal aktif saat SakuKu dibuka" : "Pasang PIN 4-6 digit untuk mengunci akses di browser"}</div>
        </div>
        <div style="display:flex;gap:8px;">
          ${hasPin ? `<button type="button" class="btn btn-outline" data-action="disable-pin">Nonaktifkan</button>` : ""}
          <button type="button" class="btn btn-outline" data-action="open-pin-modal">${hasPin ? "Ubah PIN" : "Pasang PIN"}</button>
        </div>
      </div>
    </section>

    <section class="card card-stack" data-motion-card aria-label="Dompet dan Rekening">
      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Dompet & Rekening</h2>
        <button type="button" class="btn btn-text" data-action="open-wallet-modal">${iconSvg("plus", 18)} Tambah</button>
      </div>
      ${walletsWithBalance.map(({ wallet, currentBalance }) => `
        <div class="settings-row">
          <span style="color:${wallet.isArchived ? "var(--text-muted)" : "var(--primary)"};display:inline-flex;">${iconSvg(wallet.iconKey, 20)}</span>
          <div class="settings-row-main">
            <div class="settings-row-title" style="color:${wallet.isArchived ? "var(--text-muted)" : "var(--text-primary)"};">
              ${escapeHtml(wallet.isArchived ? `${wallet.name} (Arsip)` : wallet.name)}
            </div>
            <div class="settings-row-sub tnum">${escapeHtml(MoneyFormatter.formatRupiah(currentBalance, preferences.privacyBlurEnabled))}</div>
          </div>
          <button type="button" class="icon-btn" data-action="edit-wallet" data-id="${escapeHtml(wallet.id)}" aria-label="Ubah ${escapeHtml(wallet.name)}">${iconSvg("edit", 18)}</button>
          <button type="button" class="icon-btn" data-action="toggle-archive-wallet" data-id="${escapeHtml(wallet.id)}" aria-label="${wallet.isArchived ? "Aktifkan" : "Arsipkan"} ${escapeHtml(wallet.name)}">${iconSvg(wallet.isArchived ? "unarchive" : "archive", 18)}</button>
        </div>
      `).join("")}
    </section>

    <section class="card card-stack" data-motion-card aria-label="Template Catat Cepat">
      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Template Catat Cepat</h2>
        <button type="button" class="btn btn-text" data-action="open-preset-modal">${iconSvg("plus", 18)} Tambah</button>
      </div>
      ${quickPresets.length === 0 ? `
        <p class="muted-text" style="margin:0;">Belum ada template cepat. Tambahkan pengeluaran rutin seperti kopi atau parkir.</p>
      ` : quickPresets.map((p) => `
        <div class="settings-row">
          <div class="settings-row-main">
            <div class="settings-row-title">${escapeHtml(p.title)}</div>
            <div class="settings-row-sub tnum">${escapeHtml(MoneyFormatter.formatRupiah(p.amount))}</div>
          </div>
          <button type="button" class="icon-btn" data-action="delete-preset" data-id="${escapeHtml(p.id)}" aria-label="Hapus template ${escapeHtml(p.title)}">${iconSvg("trash", 18)}</button>
        </div>
      `).join("")}
    </section>

    <section class="card card-stack" data-motion-card aria-label="Kategori Kustom">
      <div class="section-header">
        <h2 class="section-title" data-word-reveal>Kategori Kustom</h2>
        <button type="button" class="btn btn-text" data-action="open-category-modal">${iconSvg("plus", 18)} Tambah</button>
      </div>
      ${customCats.length === 0 ? `
        <p class="muted-text" style="margin:0;">${categories.length} kategori bawaan aktif. Anda bisa menambah kategori tambahan sesuai kebutuhan.</p>
      ` : customCats.map((cat) => `
        <div class="settings-row">
          <span style="color:var(--primary);display:inline-flex;">${iconSvg(cat.iconKey, 18)}</span>
          <div class="settings-row-main">
            <div class="settings-row-title">${escapeHtml(cat.name)} (${cat.type === TransactionType.EXPENSE ? "Keluar" : "Masuk"})</div>
          </div>
          <button type="button" class="icon-btn" data-action="delete-category" data-id="${escapeHtml(cat.id)}" aria-label="Hapus kategori ${escapeHtml(cat.name)}">${iconSvg("trash", 18)}</button>
        </div>
      `).join("")}
    </section>

    <section class="card card-stack" data-motion-card aria-label="Backup dan Export Data">
      <h2 class="section-title" data-word-reveal>Backup & Export Data</h2>
      <p class="muted-text" style="margin:0;">Semua data tersimpan lokal di browser/perangkat Anda (IndexedDB). Format JSON kompatibel penuh dengan SakuKu Android.</p>
      <div class="btn-grid-2">
        <button type="button" class="btn btn-outline" data-action="export-csv">${iconSvg("download", 18)} Export CSV</button>
        <button type="button" class="btn btn-primary" data-action="export-json">${iconSvg("download", 18)} Backup JSON</button>
      </div>
      <button type="button" class="btn btn-outline btn-full" data-action="trigger-import-json">${iconSvg("upload", 18)} Restore dari Backup JSON</button>
      <input id="import-json-file" type="file" accept="application/json,.json" class="sr-only" />
    </section>

    <section class="card card-stack" data-motion-card aria-label="Pasang di iPhone dan macOS">
      <h2 class="section-title" data-word-reveal>Pasang sebagai Aplikasi (iOS & macOS)</h2>
      <ul class="muted-text" style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:6px;">
        <li><strong>iPhone / iPad (Safari):</strong> Tap ikon <strong>Bagikan</strong>, lalu pilih <strong>Tambah ke Layar Utama (Add to Home Screen)</strong>.</li>
        <li><strong>macOS (Safari):</strong> Buka menu <strong>File &gt; Add to Dock</strong> untuk membuka SakuKu seperti aplikasi desktop mandiri.</li>
        <li><strong>Chrome / Edge (Desktop):</strong> Klik ikon instalasi di bilah alamat atau tombol Pasang di bawah saat tersedia.</li>
      </ul>
      ${ui.deferredInstallPrompt ? `
        <button type="button" class="btn btn-primary btn-full" data-action="install-pwa">${iconSvg("share", 18)} Pasang SakuKu ke Perangkat</button>
      ` : ""}
    </section>
  `;
}

export function renderModal(modal, derived) {
  if (!modal) return "";

  if (modal.kind === "TX") {
    const f = modal.form;
    const isEdit = Boolean(f.existingId);
    const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived).map((w) => w.wallet);
    const categories = derived.categories.filter((c) => c.type === f.type);
    const parsedPreview = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);

    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="sheet-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="tx-modal-title">
          <div class="modal-header">
            <h2 id="tx-modal-title" class="modal-title" data-word-reveal>${isEdit ? "Ubah Transaksi" : "Catat Transaksi"}</h2>
            <div style="display:flex;gap:4px;">
              ${isEdit ? `<button type="button" class="icon-btn" data-action="ask-delete-tx" style="color:var(--expense);" aria-label="Hapus transaksi">${iconSvg("trash", 20)}</button>` : ""}
              <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
            </div>
          </div>

          <div class="segmented" role="group" aria-label="Tipe transaksi">
            <button type="button" class="segmented-btn ${f.type === TransactionType.EXPENSE ? "active" : ""}" data-action="tx-set-type" data-type="${TransactionType.EXPENSE}">Keluar</button>
            <button type="button" class="segmented-btn ${f.type === TransactionType.INCOME ? "active" : ""}" data-action="tx-set-type" data-type="${TransactionType.INCOME}">Masuk</button>
            <button type="button" class="segmented-btn ${f.type === TransactionType.TRANSFER ? "active" : ""}" data-action="tx-set-type" data-type="${TransactionType.TRANSFER}">Transfer</button>
          </div>

          ${!isEdit && derived.quickPresets.length > 0 && f.type !== TransactionType.TRANSFER ? `
            <div class="field-group">
              <span class="field-label muted-text">Isi Cepat dari Template</span>
              <div class="h-scroll">
                ${derived.quickPresets.map((p) => `
                  <button type="button" class="chip-btn" data-action="tx-apply-preset" data-id="${escapeHtml(p.id)}">
                    ${iconSvg("bolt", 15)} ${escapeHtml(p.title)} · ${escapeHtml(MoneyFormatter.formatRupiah(p.amount))}
                  </button>
                `).join("")}
              </div>
            </div>
          ` : ""}

          <form id="tx-form" class="card-stack">
            <div class="field-group">
              <label class="field-label" for="tx-amount-input">Nominal (Rp)</label>
              <input id="tx-amount-input" type="text" inputmode="numeric" class="text-input tnum ${modal.errorField === "amount" ? "error" : ""}" placeholder="Contoh: 25000" value="${escapeHtml(f.amountDigits)}" />
              ${modal.errorField === "amount"
                ? `<div class="field-error" role="alert">${escapeHtml(modal.errorMessage)}</div>`
                : (parsedPreview ? `<div class="field-hint tnum">${escapeHtml(MoneyFormatter.formatRupiah(parsedPreview))}</div>` : "")}
            </div>

            <div class="field-group">
              <span class="field-label">${f.type === TransactionType.TRANSFER ? "Dari Dompet" : "Dompet"}</span>
              <div class="chip-wrap">
                ${activeWallets.map((w) => `
                  <button type="button" class="chip-btn ${f.walletId === w.id ? "active" : ""}" data-action="tx-set-wallet" data-id="${escapeHtml(w.id)}">${escapeHtml(w.name)}</button>
                `).join("")}
              </div>
              ${modal.errorField === "wallet" ? `<div class="field-error" role="alert">${escapeHtml(modal.errorMessage)}</div>` : ""}
            </div>

            ${f.type === TransactionType.TRANSFER ? `
              <div class="field-group">
                <span class="field-label">Ke Dompet Tujuan</span>
                <div class="chip-wrap">
                  ${activeWallets.map((w) => `
                    <button type="button" class="chip-btn ${f.targetWalletId === w.id ? "active" : ""}" data-action="tx-set-target-wallet" data-id="${escapeHtml(w.id)}">${escapeHtml(w.name)}</button>
                  `).join("")}
                </div>
                ${modal.errorField === "targetWallet" ? `<div class="field-error" role="alert">${escapeHtml(modal.errorMessage)}</div>` : ""}
              </div>
            ` : `
              <div class="field-group">
                <span class="field-label">Kategori</span>
                <div class="chip-wrap">
                  ${categories.map((c) => `
                    <button type="button" class="chip-btn ${f.categoryId === c.id ? "active" : ""}" data-action="tx-set-category" data-id="${escapeHtml(c.id)}">
                      ${iconSvg(c.iconKey, 15)} ${escapeHtml(c.name)}
                    </button>
                  `).join("")}
                </div>
                ${modal.errorField === "category" ? `<div class="field-error" role="alert">${escapeHtml(modal.errorMessage)}</div>` : ""}
              </div>
            `}

            <div class="field-group">
              <label class="field-label" for="tx-date-input">Tanggal</label>
              <input id="tx-date-input" type="date" class="text-input" value="${escapeHtml(DateFormatter.toDateInputValue(f.occurredAt))}" />
            </div>

            <div class="field-group">
              <label class="field-label" for="tx-note-input">Catatan (opsional)</label>
              <input id="tx-note-input" type="text" maxlength="120" class="text-input ${modal.errorField === "note" ? "error" : ""}" placeholder="Misal: Kopi pagi atau transfer bulanan" value="${escapeHtml(f.note)}" />
              ${modal.errorField === "note" ? `<div class="field-error" role="alert">${escapeHtml(modal.errorMessage)}</div>` : ""}
            </div>

            <button type="submit" class="btn btn-primary btn-full">${isEdit ? "Simpan Perubahan" : "Simpan Transaksi"}</button>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.kind === "DELETE_TX_CONFIRM") {
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="del-tx-title">
          <h2 id="del-tx-title" class="modal-title" data-word-reveal>Hapus Transaksi?</h2>
          <p class="muted-text" style="margin:0;">Saldo dompet akan otomatis disesuaikan kembali. Anda tetap bisa membatalkannya lewat tombol Urungkan.</p>
          <div class="btn-grid-2">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="button" class="btn btn-primary" style="background-color:var(--expense);color:#FFFFFF;" data-action="confirm-delete-tx" data-id="${escapeHtml(modal.txId)}">Hapus</button>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.kind === "BUDGET") {
    const f = modal.form;
    const expenseCategories = derived.categories.filter((c) => c.type === TransactionType.EXPENSE);
    const preview = MoneyFormatter.parsePositiveRupiahInput(f.limitDigits);
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="budget-modal-title">
          <div class="modal-header">
            <h2 id="budget-modal-title" class="modal-title" data-word-reveal>Atur Anggaran Kategori</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <p class="muted-text" style="margin:0;">Pilih kategori pengeluaran (${escapeHtml(derived.activeCycle.label)})</p>
          <div class="chip-wrap">
            ${expenseCategories.map((c) => `
              <button type="button" class="chip-btn ${f.categoryId === c.id ? "active" : ""}" data-action="budget-set-category" data-id="${escapeHtml(c.id)}">${escapeHtml(c.name)}</button>
            `).join("")}
          </div>
          <form id="budget-form" class="card-stack">
            <div class="field-group">
              <label class="field-label" for="budget-limit-input">Batas Anggaran (Rp)</label>
              <input id="budget-limit-input" type="text" inputmode="numeric" class="text-input tnum ${modal.error ? "error" : ""}" placeholder="Contoh: 1500000" value="${escapeHtml(f.limitDigits)}" />
              ${modal.error
                ? `<div class="field-error" role="alert">${escapeHtml(modal.error)}</div>`
                : (preview ? `<div class="field-hint tnum">${escapeHtml(MoneyFormatter.formatRupiah(preview))}</div>` : "")}
            </div>
            <div class="btn-grid-2">
              <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
              <button type="submit" class="btn btn-primary">Simpan</button>
            </div>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.kind === "PAYDAY") {
    const day = modal.day;
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="payday-modal-title">
          <div class="modal-header">
            <h2 id="payday-modal-title" class="modal-title" data-word-reveal>Tanggal Mulai Siklus Gajian</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <p class="muted-text" style="margin:0;">Pilih tanggal awal perhitungan laporan bulanan (1 sampai 28).</p>
          <div class="stepper-row">
            <button type="button" class="btn btn-outline" data-action="payday-step" data-delta="-1" aria-label="Kurangi tanggal">-</button>
            <span class="stepper-val tnum">Tanggal ${day}</span>
            <button type="button" class="btn btn-outline" data-action="payday-step" data-delta="1" aria-label="Tambah tanggal">+</button>
          </div>
          <div class="chip-wrap" style="justify-content:center;">
            ${[1, 5, 10, 25, 28].map((d) => `
              <button type="button" class="chip-btn ${day === d ? "active" : ""}" data-action="payday-pick" data-day="${d}">Tgl ${d}</button>
            `).join("")}
          </div>
          <div class="btn-grid-2">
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
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="wallet-modal-title">
          <div class="modal-header">
            <h2 id="wallet-modal-title" class="modal-title" data-word-reveal>${f.existingId ? "Ubah Dompet" : "Tambah Dompet"}</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <form id="wallet-form" class="card-stack">
            <div class="field-group">
              <label class="field-label" for="wallet-name-input">Nama Dompet</label>
              <input id="wallet-name-input" type="text" maxlength="30" class="text-input ${modal.error ? "error" : ""}" placeholder="Contoh: BCA / GoPay" value="${escapeHtml(f.name)}" />
            </div>
            <div class="field-group">
              <span class="field-label">Tipe Dompet</span>
              <div class="chip-wrap">
                <button type="button" class="chip-btn ${f.type === WalletType.CASH ? "active" : ""}" data-action="wallet-set-type" data-type="${WalletType.CASH}">Tunai</button>
                <button type="button" class="chip-btn ${f.type === WalletType.BANK ? "active" : ""}" data-action="wallet-set-type" data-type="${WalletType.BANK}">Bank</button>
                <button type="button" class="chip-btn ${f.type === WalletType.EWALLET ? "active" : ""}" data-action="wallet-set-type" data-type="${WalletType.EWALLET}">E-Wallet</button>
              </div>
            </div>
            <div class="field-group">
              <label class="field-label" for="wallet-balance-input">Saldo Awal (Rp)</label>
              <input id="wallet-balance-input" type="text" inputmode="numeric" class="text-input tnum" value="${escapeHtml(f.initialBalanceDigits)}" />
            </div>
            ${modal.error ? `<div class="field-error" role="alert">${escapeHtml(modal.error)}</div>` : ""}
            <div class="btn-grid-2">
              <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
              <button type="submit" class="btn btn-primary">Simpan</button>
            </div>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.kind === "CATEGORY") {
    const f = modal.form;
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="cat-modal-title">
          <div class="modal-header">
            <h2 id="cat-modal-title" class="modal-title" data-word-reveal>Tambah Kategori Kustom</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <form id="category-form" class="card-stack">
            <div class="field-group">
              <label class="field-label" for="cat-name-input">Nama Kategori</label>
              <input id="cat-name-input" type="text" maxlength="28" class="text-input ${modal.error ? "error" : ""}" placeholder="Misal: Langganan Cloud" value="${escapeHtml(f.name)}" />
              ${modal.error ? `<div class="field-error" role="alert">${escapeHtml(modal.error)}</div>` : ""}
            </div>
            <div class="field-group">
              <span class="field-label">Tipe</span>
              <div class="chip-wrap">
                <button type="button" class="chip-btn ${f.type === TransactionType.EXPENSE ? "active" : ""}" data-action="cat-set-type" data-type="${TransactionType.EXPENSE}">Pengeluaran</button>
                <button type="button" class="chip-btn ${f.type === TransactionType.INCOME ? "active" : ""}" data-action="cat-set-type" data-type="${TransactionType.INCOME}">Pemasukan</button>
              </div>
            </div>
            <div class="field-group">
              <span class="field-label">Ikon</span>
              <div class="chip-wrap">
                ${CATEGORY_ICON_OPTIONS.map(([key, label]) => `
                  <button type="button" class="chip-btn ${f.iconKey === key ? "active" : ""}" data-action="cat-set-icon" data-key="${escapeHtml(key)}">${iconSvg(key, 15)} ${escapeHtml(label)}</button>
                `).join("")}
              </div>
            </div>
            <div class="field-group">
              <span class="field-label">Warna</span>
              <div class="chip-wrap">
                ${COLOR_TOKEN_OPTIONS.map(([token, label]) => `
                  <button type="button" class="chip-btn ${f.colorToken === token ? "active" : ""}" data-action="cat-set-color" data-token="${escapeHtml(token)}">${escapeHtml(label)}</button>
                `).join("")}
              </div>
            </div>
            <div class="btn-grid-2">
              <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
              <button type="submit" class="btn btn-primary">Simpan</button>
            </div>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.kind === "PRESET") {
    const f = modal.form;
    const activeWallets = derived.walletsWithBalance.filter((w) => !w.wallet.isArchived).map((w) => w.wallet);
    const expenseCategories = derived.categories.filter((c) => c.type === TransactionType.EXPENSE);
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="preset-modal-title">
          <div class="modal-header">
            <h2 id="preset-modal-title" class="modal-title" data-word-reveal>Tambah Template Cepat</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <form id="preset-form" class="card-stack">
            <div class="field-group">
              <label class="field-label" for="preset-title-input">Nama Tombol Cepat</label>
              <input id="preset-title-input" type="text" maxlength="24" class="text-input" placeholder="Misal: Kopi Susu" value="${escapeHtml(f.title)}" />
            </div>
            <div class="field-group">
              <label class="field-label" for="preset-amount-input">Nominal (Rp)</label>
              <input id="preset-amount-input" type="text" inputmode="numeric" class="text-input tnum" placeholder="Misal: 18000" value="${escapeHtml(f.amountDigits)}" />
            </div>
            <div class="field-group">
              <span class="field-label">Kategori Pengeluaran</span>
              <div class="chip-wrap">
                ${expenseCategories.map((c) => `
                  <button type="button" class="chip-btn ${f.categoryId === c.id ? "active" : ""}" data-action="preset-set-cat" data-id="${escapeHtml(c.id)}">${escapeHtml(c.name)}</button>
                `).join("")}
              </div>
            </div>
            <div class="field-group">
              <span class="field-label">Dompet Default</span>
              <div class="chip-wrap">
                ${activeWallets.map((w) => `
                  <button type="button" class="chip-btn ${f.walletId === w.id ? "active" : ""}" data-action="preset-set-wallet" data-id="${escapeHtml(w.id)}">${escapeHtml(w.name)}</button>
                `).join("")}
              </div>
            </div>
            ${modal.error ? `<div class="field-error" role="alert">${escapeHtml(modal.error)}</div>` : ""}
            <div class="btn-grid-2">
              <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
              <button type="submit" class="btn btn-primary">Simpan</button>
            </div>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.kind === "PIN") {
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="pin-modal-title">
          <div class="modal-header">
            <h2 id="pin-modal-title" class="modal-title" data-word-reveal>Atur PIN Aplikasi</h2>
            <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${iconSvg("close", 20)}</button>
          </div>
          <p class="muted-text" style="margin:0;">PIN disimpan sebagai hash lokal di browser untuk mengunci akses saat SakuKu dibuka kembali.</p>
          <form id="pin-form" class="card-stack">
            <div class="field-group">
              <label class="field-label" for="pin-new-input">PIN Baru (4 sampai 6 digit angka)</label>
              <input id="pin-new-input" type="password" inputmode="numeric" maxlength="6" class="text-input tnum ${modal.error ? "error" : ""}" value="${escapeHtml(modal.pin)}" placeholder="Contoh: 1234" />
            </div>
            <div class="field-group">
              <label class="field-label" for="pin-confirm-input">Ulangi PIN Baru</label>
              <input id="pin-confirm-input" type="password" inputmode="numeric" maxlength="6" class="text-input tnum ${modal.error ? "error" : ""}" value="${escapeHtml(modal.confirmPin)}" placeholder="Ulangi PIN" />
            </div>
            ${modal.error ? `<div class="field-error" role="alert">${escapeHtml(modal.error)}</div>` : ""}
            <div class="btn-grid-2">
              <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
              <button type="submit" class="btn btn-primary">Simpan PIN</button>
            </div>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.kind === "RESTORE_PREVIEW") {
    const d = modal.data;
    return `
      <div class="modal-backdrop" data-action="backdrop-close">
        <div class="dialog-panel" data-lenis-prevent role="dialog" aria-modal="true" aria-labelledby="restore-modal-title">
          <h2 id="restore-modal-title" class="modal-title" data-word-reveal>Pulihkan Data Backup?</h2>
          <div class="card" style="background-color:var(--surface-var);padding:12px 14px;">
            <div style="font-weight:700;color:var(--primary);margin-bottom:6px;">File backup valid (skema v1):</div>
            <ul style="margin:0;padding-left:18px;font-size:14px;">
              <li>${d.wallets.length} dompet</li>
              <li>${d.categories.length} kategori</li>
              <li>${d.transactions.length} transaksi</li>
              <li>${d.budgets.length} anggaran</li>
            </ul>
          </div>
          <p class="muted-text" style="margin:0;">Data saat ini akan digantikan oleh isi file backup ini.</p>
          <div class="btn-grid-2">
            <button type="button" class="btn btn-outline" data-action="close-modal">Batal</button>
            <button type="button" class="btn btn-primary" data-action="confirm-restore">Pulihkan Sekarang</button>
          </div>
        </div>
      </div>
    `;
  }

  return "";
}
