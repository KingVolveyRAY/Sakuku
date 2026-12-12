import { SakuKuStorage } from "./data/storage.js";
import {
  BackupService,
  DateFormatter,
  FinanceCalculator,
  MoneyFormatter,
  PaydayCycle,
  ThemeMode,
  TransactionType,
  WalletType,
  hashPin,
} from "./domain/finance.js";
import { iconSvg, escapeHtml } from "./ui/icons.js";
import {
  getAnimationStackInfo,
  initSmoothScroll,
  mountModalAnimations,
  mountPageAnimations,
  setModalScrollLock,
  smoothScrollToTop,
} from "./ui/motionEngine.js";
import {
  renderAnggaran,
  renderBeranda,
  renderHistoryResults,
  renderLockScreen,
  renderModal,
  renderPengaturan,
  renderRiwayat,
} from "./ui/views.js";

const TABS = [
  { id: "BERANDA", label: "Beranda", icon: "home" },
  { id: "RIWAYAT", label: "Riwayat", icon: "receipt" },
  { id: "ANGGARAN", label: "Anggaran", icon: "pie" },
  { id: "PENGATURAN", label: "Pengaturan", icon: "settings" },
];

const storage = new SakuKuStorage();

const state = {
  isLoading: true,
  loadError: null,
  isUnlocked: true,
  unlockError: null,
  snapshot: null,
  ui: {
    activeTab: "BERANDA",
    cycleOffset: 0,
    historySearch: "",
    historyTypeFilter: null,
    historyWalletFilter: null,
    modal: null,
    snackbar: null,
    deferredInstallPrompt: null,
    isOnline: typeof navigator !== "undefined" ? navigator.onLine : true,
  },
};

let snackbarTimer = null;
let lastAnimatedViewKey = null;

function resolveTheme(mode) {
  if (mode === ThemeMode.DARK) return "dark";
  if (mode === ThemeMode.LIGHT) return "light";
  const prefersDark = window.matchMedia?.("(prefers-color-scheme: dark)").matches;
  return prefersDark ? "dark" : "light";
}

function applyTheme(mode) {
  const effective = resolveTheme(mode);
  document.documentElement.setAttribute("data-theme", effective);
  const metaTheme = document.getElementById("meta-theme-color");
  if (metaTheme) metaTheme.setAttribute("content", effective === "dark" ? "#070D19" : "#EEF5F4");
  const metaApple = document.getElementById("meta-apple-status");
  if (metaApple) metaApple.setAttribute("content", effective === "dark" ? "black-translucent" : "default");
}

function computeDerived() {
  const snap = state.snapshot;
  const prefs = snap.preferences;
  const activeCycle = PaydayCycle.calculateCycle(Date.now(), prefs.paydayStartDay, state.ui.cycleOffset);
  const walletsWithBalance = FinanceCalculator.computeWalletBalances(snap.wallets, snap.transactions);
  const summary = FinanceCalculator.computeCycleSummary(walletsWithBalance, snap.transactions, activeCycle);
  const walletsById = new Map(snap.wallets.map((w) => [w.id, w]));
  const categoriesById = new Map(snap.categories.map((c) => [c.id, c]));
  const cycleTransactions = snap.transactions.filter(
    (t) => t.occurredAt >= activeCycle.startMillis && t.occurredAt < activeCycle.endExclusiveMillis
  );
  const expenseBreakdown = FinanceCalculator.computeExpenseBreakdown(snap.transactions, categoriesById, activeCycle);
  const budgetProgress = FinanceCalculator.computeBudgetProgress(snap.budgets, categoriesById, snap.transactions, activeCycle);

  return {
    preferences: prefs,
    cycleOffset: state.ui.cycleOffset,
    activeCycle,
    walletsWithBalance,
    categories: snap.categories,
    transactions: snap.transactions,
    cycleTransactions,
    quickPresets: snap.quickPresets,
    summary,
    expenseBreakdown,
    budgetProgress,
    walletsById,
    categoriesById,
  };
}

function renderSnackbarOnly() {
  const host = document.getElementById("snackbar-root");
  if (!host) return;
  const sb = state.ui.snackbar;
  host.innerHTML = sb ? `
    <div class="snackbar ${sb.isError ? "error" : ""}" role="status" aria-live="polite">
      <span>${escapeHtml(sb.text)}</span>
      ${sb.undoTxId ? `<button type="button" class="snackbar-action" data-action="undo-delete" data-id="${escapeHtml(sb.undoTxId)}">Urungkan</button>` : ""}
    </div>
  ` : "";
}

function showSnackbar({ text, isError = false, undoTxId = null }) {
  clearTimeout(snackbarTimer);
  state.ui.snackbar = { text, isError, undoTxId };
  renderSnackbarOnly();
  snackbarTimer = setTimeout(() => {
    state.ui.snackbar = null;
    renderSnackbarOnly();
  }, undoTxId ? 6000 : 3500);
}

function downloadFile(filename, content, mimeType) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function openTransactionModal({ editingTx = null, preset = null } = {}) {
  const activeWallets = state.snapshot.wallets.filter((w) => !w.isArchived);
  const defaultWalletId = editingTx?.walletId
    ?? preset?.walletId
    ?? (activeWallets.some((w) => w.id === state.snapshot.preferences.lastWalletId)
      ? state.snapshot.preferences.lastWalletId
      : activeWallets[0]?.id)
    ?? "";
  const type = editingTx?.type ?? preset?.type ?? TransactionType.EXPENSE;
  const matchingCat = state.snapshot.categories.find((c) => c.type === type);

  state.ui.modal = {
    kind: "TX",
    errorField: null,
    errorMessage: null,
    form: {
      existingId: editingTx?.id ?? null,
      type,
      amountDigits: editingTx ? String(editingTx.amount) : preset ? String(preset.amount) : "",
      walletId: defaultWalletId,
      targetWalletId: editingTx?.targetWalletId ?? activeWallets.find((w) => w.id !== defaultWalletId)?.id ?? "",
      categoryId: editingTx?.categoryId ?? preset?.categoryId ?? matchingCat?.id ?? "",
      note: editingTx?.note ?? preset?.note ?? "",
      occurredAt: editingTx?.occurredAt ?? Date.now(),
    },
  };
  renderModalOnly({ animate: true });
}

async function reloadSnapshot({ checkLock = false } = {}) {
  try {
    const snap = await storage.loadSnapshot();
    state.snapshot = snap;
    state.isLoading = false;
    state.loadError = null;
    applyTheme(snap.preferences.themeMode);
    if (checkLock) {
      state.isUnlocked = !snap.preferences.pinHash;
    }
  } catch (err) {
    state.isLoading = false;
    state.loadError = err?.message || "Gagal memuat data keuangan lokal.";
  }
  render();
}

function renderModalOnly({ animate = true } = {}) {
  const host = document.getElementById("modal-root");
  if (!host || !state.snapshot) return;
  host.innerHTML = renderModal(state.ui.modal, computeDerived());
  setModalScrollLock(Boolean(state.ui.modal));
  if (animate && state.ui.modal) {
    mountModalAnimations(host);
  }
}

function render({ forceAnimate = false } = {}) {
  const root = document.getElementById("app");
  if (!root) return;

  if (state.isLoading) {
    root.innerHTML = `
      <div class="state-loading" role="status" aria-live="polite">
        <div class="spinner" aria-hidden="true"></div>
        <p class="muted-text">Memuat data keuangan...</p>
      </div>
    `;
    return;
  }

  if (state.loadError) {
    root.innerHTML = `
      <div class="app-frame" style="padding:24px;justify-content:center;">
        <div class="state-card error">
          <div style="color:var(--expense);">${iconSvg("alert", 32)}</div>
          <div style="font-size:17px;font-weight:700;">Gagal memproses data</div>
          <div class="muted-text">${escapeHtml(state.loadError)}</div>
          <button type="button" class="btn btn-outline" data-action="retry-load">Coba Lagi</button>
        </div>
      </div>
    `;
    return;
  }

  if (state.snapshot.preferences.pinHash && !state.isUnlocked) {
    root.innerHTML = renderLockScreen(state.unlockError);
    const shouldAnim = forceAnimate || lastAnimatedViewKey !== "LOCK";
    lastAnimatedViewKey = "LOCK";
    mountPageAnimations(root, { animateEntrances: shouldAnim });
    return;
  }

  const derived = computeDerived();
  const activeTabMeta = TABS.find((t) => t.id === state.ui.activeTab) || TABS[0];
  const topTitle = state.ui.activeTab === "BERANDA" ? "SakuKu" : activeTabMeta.label;

  let bodyHtml = "";
  if (state.ui.activeTab === "BERANDA") bodyHtml = renderBeranda(derived);
  else if (state.ui.activeTab === "RIWAYAT") bodyHtml = renderRiwayat(derived, state.ui);
  else if (state.ui.activeTab === "ANGGARAN") bodyHtml = renderAnggaran(derived);
  else bodyHtml = renderPengaturan(derived, state.ui);

  const showFab = state.ui.activeTab !== "PENGATURAN";
  const viewKey = `${state.ui.activeTab}:${state.ui.cycleOffset}`;
  const animateEntrances = forceAnimate || lastAnimatedViewKey !== viewKey;
  lastAnimatedViewKey = viewKey;

  root.innerHTML = `
    <div class="app-frame">
      <header class="topbar">
        <div class="topbar-brand">
          <img src="./icons/icon-192.png" alt="" class="topbar-logo" />
          <h1 class="topbar-title" data-word-reveal>${escapeHtml(topTitle)}</h1>
        </div>
        <div class="topbar-actions">
          <span class="status-pill ${state.ui.isOnline ? "" : "offline"}">
            ${state.ui.isOnline ? "v1.1 · Offline-First" : "Mode Offline"}
          </span>
        </div>
      </header>

      <main class="main-content" id="main-content">
        ${bodyHtml}
      </main>

      ${showFab ? `
        <button type="button" class="fab" data-action="open-new-tx">
          ${iconSvg("plus", 20)} <span>Catat</span>
        </button>
      ` : ""}

      <nav class="bottom-nav" aria-label="Navigasi utama">
        ${TABS.map((t) => `
          <button type="button" class="nav-item ${state.ui.activeTab === t.id ? "active" : ""}" data-action="switch-tab" data-tab="${t.id}" aria-current="${state.ui.activeTab === t.id ? "page" : "false"}">
            ${iconSvg(t.icon, 20)}
            <span>${t.label}</span>
          </button>
        `).join("")}
      </nav>
    </div>

    <div id="modal-root"></div>
    <div id="snackbar-root"></div>
  `;
  mountPageAnimations(root, { animateEntrances });
  renderModalOnly({ animate: false });
  renderSnackbarOnly();
}

function updateHistoryListInPlace() {
  const clearBtn = document.getElementById("clear-history-search-btn");
  if (clearBtn) clearBtn.hidden = !state.ui.historySearch;
  const container = document.getElementById("history-results");
  if (!container) return render();
  container.innerHTML = renderHistoryResults(computeDerived(), state.ui);
}

// Event Delegation
document.addEventListener("click", async (event) => {
  const target = event.target.closest("[data-action]");
  if (!target) return;

  const action = target.getAttribute("data-action");
  if (action === "backdrop-close" && event.target !== target) return;

  switch (action) {
    case "retry-load":
      state.isLoading = true;
      state.loadError = null;
      render();
      await reloadSnapshot({ checkLock: true });
      break;

    case "switch-tab":
      state.ui.activeTab = target.getAttribute("data-tab") || "BERANDA";
      render({ forceAnimate: true });
      smoothScrollToTop();
      break;

    case "shift-cycle":
      state.ui.cycleOffset += Number(target.getAttribute("data-delta") || 0);
      render();
      break;

    case "reset-cycle":
      state.ui.cycleOffset = 0;
      render();
      break;

    case "toggle-blur":
      await storage.updatePreferences({
        privacyBlurEnabled: !state.snapshot.preferences.privacyBlurEnabled,
      });
      await reloadSnapshot();
      break;

    case "open-new-tx":
      openTransactionModal();
      break;

    case "open-preset": {
      const id = target.getAttribute("data-id");
      const preset = state.snapshot.quickPresets.find((p) => p.id === id);
      openTransactionModal({ preset });
      break;
    }

    case "edit-tx": {
      const id = target.getAttribute("data-id");
      const tx = state.snapshot.transactions.find((t) => t.id === id);
      if (tx) openTransactionModal({ editingTx: tx });
      break;
    }

    case "close-modal":
    case "backdrop-close":
      state.ui.modal = null;
      renderModalOnly({ animate: false });
      break;

    case "tx-set-type": {
      const modal = state.ui.modal;
      if (modal?.kind !== "TX") break;
      const nextType = target.getAttribute("data-type");
      modal.form.type = nextType;
      modal.errorField = null;
      modal.errorMessage = null;
      if (nextType !== TransactionType.TRANSFER) {
        const stillMatches = state.snapshot.categories.some(
          (c) => c.id === modal.form.categoryId && c.type === nextType
        );
        if (!stillMatches) {
          modal.form.categoryId = state.snapshot.categories.find((c) => c.type === nextType)?.id ?? "";
        }
      } else if (!modal.form.targetWalletId || modal.form.targetWalletId === modal.form.walletId) {
        modal.form.targetWalletId = state.snapshot.wallets.find(
          (w) => !w.isArchived && w.id !== modal.form.walletId
        )?.id ?? "";
      }
      renderModalOnly({ animate: false });
      break;
    }

    case "tx-apply-preset": {
      const modal = state.ui.modal;
      if (modal?.kind !== "TX") break;
      const preset = state.snapshot.quickPresets.find((p) => p.id === target.getAttribute("data-id"));
      if (!preset) break;
      modal.form.type = preset.type;
      modal.form.amountDigits = String(preset.amount);
      modal.form.categoryId = preset.categoryId;
      if (state.snapshot.wallets.some((w) => !w.isArchived && w.id === preset.walletId)) {
        modal.form.walletId = preset.walletId;
      }
      modal.form.note = preset.note;
      modal.errorField = null;
      modal.errorMessage = null;
      renderModalOnly({ animate: false });
      break;
    }

    case "tx-set-wallet":
      if (state.ui.modal?.kind === "TX") {
        state.ui.modal.form.walletId = target.getAttribute("data-id");
        state.ui.modal.errorField = null;
        renderModalOnly({ animate: false });
      }
      break;

    case "tx-set-target-wallet":
      if (state.ui.modal?.kind === "TX") {
        state.ui.modal.form.targetWalletId = target.getAttribute("data-id");
        state.ui.modal.errorField = null;
        renderModalOnly({ animate: false });
      }
      break;

    case "tx-set-category":
      if (state.ui.modal?.kind === "TX") {
        state.ui.modal.form.categoryId = target.getAttribute("data-id");
        state.ui.modal.errorField = null;
        renderModalOnly({ animate: false });
      }
      break;

    case "ask-delete-tx":
      if (state.ui.modal?.kind === "TX" && state.ui.modal.form.existingId) {
        state.ui.modal = { kind: "DELETE_TX_CONFIRM", txId: state.ui.modal.form.existingId };
        renderModalOnly({ animate: true });
      }
      break;

    case "confirm-delete-tx": {
      const txId = target.getAttribute("data-id");
      state.ui.modal = null;
      await storage.softDeleteTransaction(txId);
      await reloadSnapshot();
      showSnackbar({ text: "Transaksi dihapus", undoTxId: txId });
      break;
    }

    case "undo-delete": {
      const txId = target.getAttribute("data-id");
      state.ui.snackbar = null;
      renderSnackbarOnly();
      await storage.restoreSoftDeletedTransaction(txId);
      await reloadSnapshot();
      showSnackbar({ text: "Transaksi dikembalikan" });
      break;
    }

    case "clear-history-search":
      state.ui.historySearch = "";
      render();
      break;

    case "filter-type": {
      const next = target.getAttribute("data-type") || null;
      state.ui.historyTypeFilter = state.ui.historyTypeFilter === next ? null : next;
      render();
      break;
    }

    case "filter-wallet": {
      const next = target.getAttribute("data-wallet") || null;
      state.ui.historyWalletFilter = state.ui.historyWalletFilter === next ? null : next;
      render();
      break;
    }

    case "reset-history-filters":
      state.ui.historySearch = "";
      state.ui.historyTypeFilter = null;
      state.ui.historyWalletFilter = null;
      render();
      break;

    case "open-budget-modal": {
      const firstCat = state.snapshot.categories.find((c) => c.type === TransactionType.EXPENSE);
      state.ui.modal = {
        kind: "BUDGET",
        error: null,
        form: { categoryId: firstCat?.id ?? "", limitDigits: "" },
      };
      renderModalOnly({ animate: true });
      break;
    }

    case "edit-budget":
      state.ui.modal = {
        kind: "BUDGET",
        error: null,
        form: {
          categoryId: target.getAttribute("data-category-id") || "",
          limitDigits: target.getAttribute("data-limit") || "",
        },
      };
      renderModalOnly({ animate: true });
      break;

    case "budget-set-category":
      if (state.ui.modal?.kind === "BUDGET") {
        state.ui.modal.form.categoryId = target.getAttribute("data-id");
        state.ui.modal.error = null;
        renderModalOnly({ animate: false });
      }
      break;

    case "delete-budget":
      await storage.deleteBudget(target.getAttribute("data-id"));
      await reloadSnapshot();
      showSnackbar({ text: "Anggaran kategori dihapus" });
      break;

    case "set-theme":
      await storage.updatePreferences({ themeMode: target.getAttribute("data-mode") });
      await reloadSnapshot();
      break;

    case "open-payday-modal":
      state.ui.modal = { kind: "PAYDAY", day: state.snapshot.preferences.paydayStartDay };
      renderModalOnly({ animate: true });
      break;

    case "payday-step":
      if (state.ui.modal?.kind === "PAYDAY") {
        const delta = Number(target.getAttribute("data-delta") || 0);
        state.ui.modal.day = PaydayCycle.clampPaydayStartDay(state.ui.modal.day + delta);
        renderModalOnly({ animate: false });
      }
      break;

    case "payday-pick":
      if (state.ui.modal?.kind === "PAYDAY") {
        state.ui.modal.day = PaydayCycle.clampPaydayStartDay(Number(target.getAttribute("data-day")));
        renderModalOnly({ animate: false });
      }
      break;

    case "save-payday":
      if (state.ui.modal?.kind === "PAYDAY") {
        const day = state.ui.modal.day;
        state.ui.modal = null;
        await storage.setPaydayStartDay(day);
        await reloadSnapshot();
        showSnackbar({ text: `Tanggal siklus gajian diatur ke tanggal ${day}` });
      }
      break;

    case "open-pin-modal":
      state.ui.modal = { kind: "PIN", pin: "", confirmPin: "", error: null };
      renderModalOnly({ animate: true });
      break;

    case "disable-pin":
      await storage.updatePreferences({ pinHash: null });
      state.isUnlocked = true;
      await reloadSnapshot();
      showSnackbar({ text: "Kunci PIN dinonaktifkan" });
      break;

    case "open-wallet-modal":
      state.ui.modal = {
        kind: "WALLET",
        error: null,
        form: { existingId: null, name: "", type: WalletType.BANK, initialBalanceDigits: "0" },
      };
      renderModalOnly({ animate: true });
      break;

    case "edit-wallet": {
      const w = state.snapshot.wallets.find((item) => item.id === target.getAttribute("data-id"));
      if (w) {
        state.ui.modal = {
          kind: "WALLET",
          error: null,
          form: {
            existingId: w.id,
            name: w.name,
            type: w.type,
            initialBalanceDigits: String(w.initialBalance),
          },
        };
        renderModalOnly({ animate: true });
      }
      break;
    }

    case "wallet-set-type":
      if (state.ui.modal?.kind === "WALLET") {
        state.ui.modal.form.type = target.getAttribute("data-type");
        renderModalOnly({ animate: false });
      }
      break;

    case "toggle-archive-wallet": {
      const w = state.snapshot.wallets.find((item) => item.id === target.getAttribute("data-id"));
      if (w) {
        await storage.toggleWalletArchived(w);
        await reloadSnapshot();
      }
      break;
    }

    case "open-category-modal":
      state.ui.modal = {
        kind: "CATEGORY",
        error: null,
        form: { name: "", type: TransactionType.EXPENSE, iconKey: "other", colorToken: "emerald" },
      };
      renderModalOnly({ animate: true });
      break;

    case "cat-set-type":
      if (state.ui.modal?.kind === "CATEGORY") {
        state.ui.modal.form.type = target.getAttribute("data-type");
        renderModalOnly({ animate: false });
      }
      break;

    case "cat-set-icon":
      if (state.ui.modal?.kind === "CATEGORY") {
        state.ui.modal.form.iconKey = target.getAttribute("data-key");
        renderModalOnly({ animate: false });
      }
      break;

    case "cat-set-color":
      if (state.ui.modal?.kind === "CATEGORY") {
        state.ui.modal.form.colorToken = target.getAttribute("data-token");
        renderModalOnly({ animate: false });
      }
      break;

    case "delete-category": {
      const cat = state.snapshot.categories.find((c) => c.id === target.getAttribute("data-id"));
      if (cat) {
        const res = await storage.deleteCustomCategory(cat);
        if (res.ok) {
          await reloadSnapshot();
          showSnackbar({ text: "Kategori dihapus" });
        } else {
          showSnackbar({ text: res.message, isError: true });
        }
      }
      break;
    }

    case "open-preset-modal": {
      const firstCat = state.snapshot.categories.find((c) => c.type === TransactionType.EXPENSE);
      const firstWallet = state.snapshot.wallets.find((w) => !w.isArchived);
      state.ui.modal = {
        kind: "PRESET",
        error: null,
        form: {
          title: "",
          amountDigits: "",
          categoryId: firstCat?.id ?? "",
          walletId: firstWallet?.id ?? "",
        },
      };
      renderModalOnly({ animate: true });
      break;
    }

    case "preset-set-cat":
      if (state.ui.modal?.kind === "PRESET") {
        state.ui.modal.form.categoryId = target.getAttribute("data-id");
        renderModalOnly({ animate: false });
      }
      break;

    case "preset-set-wallet":
      if (state.ui.modal?.kind === "PRESET") {
        state.ui.modal.form.walletId = target.getAttribute("data-id");
        renderModalOnly({ animate: false });
      }
      break;

    case "delete-preset":
      await storage.deleteQuickPreset(target.getAttribute("data-id"));
      await reloadSnapshot();
      showSnackbar({ text: "Template dihapus" });
      break;

    case "export-csv": {
      const csv = await storage.buildExportCsv();
      const stamp = DateFormatter.localDateKey(Date.now());
      downloadFile(`sakuku-transaksi-${stamp}.csv`, csv, "text/csv;charset=utf-8");
      showSnackbar({ text: "File CSV berhasil diunduh" });
      break;
    }

    case "export-json": {
      const json = await storage.buildExportJson();
      const stamp = DateFormatter.localDateKey(Date.now());
      downloadFile(`sakuku-backup-${stamp}.json`, json, "application/json;charset=utf-8");
      showSnackbar({ text: "Backup JSON berhasil diunduh" });
      break;
    }

    case "trigger-import-json":
      document.getElementById("import-json-file")?.click();
      break;

    case "confirm-restore":
      if (state.ui.modal?.kind === "RESTORE_PREVIEW") {
        const data = state.ui.modal.data;
        state.ui.modal = null;
        await storage.replaceAllWithBackup(data);
        await reloadSnapshot();
        showSnackbar({ text: "Data backup berhasil dipulihkan" });
      }
      break;

    case "install-pwa":
      if (state.ui.deferredInstallPrompt) {
        const promptEvt = state.ui.deferredInstallPrompt;
        state.ui.deferredInstallPrompt = null;
        await promptEvt.prompt();
        render();
      }
      break;
  }
});

// Input listeners preserving controlled form state across re-renders
document.addEventListener("input", (event) => {
  const el = event.target;
  if (el.id === "history-search-input") {
    state.ui.historySearch = el.value;
    updateHistoryListInPlace();
    return;
  }

  const modal = state.ui.modal;
  if (!modal) return;

  if (modal.kind === "TX") {
    if (el.id === "tx-amount-input") {
      const clean = MoneyFormatter.sanitizeDigits(el.value);
      modal.form.amountDigits = clean;
      el.value = clean;
      modal.errorField = null;
      const hint = el.parentElement?.querySelector(".field-hint");
      const parsed = MoneyFormatter.parsePositiveRupiahInput(clean);
      if (hint) hint.textContent = parsed ? MoneyFormatter.formatRupiah(parsed) : "";
    } else if (el.id === "tx-note-input") {
      modal.form.note = el.value;
    } else if (el.id === "tx-date-input") {
      modal.form.occurredAt = DateFormatter.fromDateInputPreservingTime(el.value, modal.form.occurredAt);
    }
  } else if (modal.kind === "BUDGET" && el.id === "budget-limit-input") {
    const clean = MoneyFormatter.sanitizeDigits(el.value);
    modal.form.limitDigits = clean;
    el.value = clean;
    modal.error = null;
  } else if (modal.kind === "WALLET") {
    if (el.id === "wallet-name-input") modal.form.name = el.value;
    if (el.id === "wallet-balance-input") {
      const clean = MoneyFormatter.sanitizeDigits(el.value);
      modal.form.initialBalanceDigits = clean || "0";
      el.value = modal.form.initialBalanceDigits;
    }
  } else if (modal.kind === "CATEGORY" && el.id === "cat-name-input") {
    modal.form.name = el.value;
  } else if (modal.kind === "PRESET") {
    if (el.id === "preset-title-input") modal.form.title = el.value;
    if (el.id === "preset-amount-input") {
      const clean = MoneyFormatter.sanitizeDigits(el.value);
      modal.form.amountDigits = clean;
      el.value = clean;
    }
  } else if (modal.kind === "PIN") {
    if (el.id === "pin-new-input") modal.pin = el.value.replace(/\D+/g, "").slice(0, 6);
    if (el.id === "pin-confirm-input") modal.confirmPin = el.value.replace(/\D+/g, "").slice(0, 6);
    el.value = el.id === "pin-new-input" ? modal.pin : modal.confirmPin;
  }
});

// File import handler for JSON Backup Restore
document.addEventListener("change", async (event) => {
  const el = event.target;
  if (el.id !== "import-json-file") return;
  const file = el.files?.[0];
  el.value = "";
  if (!file) return;

  try {
    const raw = await file.text();
    const res = BackupService.parseAndValidateBackupJson(raw);
    if (!res.ok) {
      showSnackbar({ text: res.error, isError: true });
      return;
    }
    state.ui.modal = { kind: "RESTORE_PREVIEW", data: res.data };
    renderModalOnly({ animate: true });
  } catch (err) {
    showSnackbar({ text: err?.message || "Gagal membaca file backup", isError: true });
  }
});

// Form submissions
document.addEventListener("submit", async (event) => {
  const form = event.target;
  event.preventDefault();

  if (form.id === "unlock-form") {
    const input = document.getElementById("unlock-pin-input");
    const entered = String(input?.value || "").trim();
    const candidateHash = await hashPin(entered);
    if (candidateHash === state.snapshot.preferences.pinHash) {
      state.isUnlocked = true;
      state.unlockError = null;
      render();
    } else {
      state.unlockError = "PIN salah. Coba lagi.";
      render();
    }
    return;
  }

  if (form.id === "tx-form" && state.ui.modal?.kind === "TX") {
    const f = state.ui.modal.form;
    const parsedAmount = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);
    const res = await storage.saveTransaction({
      existingId: f.existingId,
      type: f.type,
      amount: parsedAmount,
      walletId: f.walletId,
      targetWalletId: f.targetWalletId,
      categoryId: f.categoryId,
      note: f.note,
      occurredAt: f.occurredAt,
    });
    if (!res.ok) {
      state.ui.modal.errorField = res.field;
      state.ui.modal.errorMessage = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: f.existingId ? "Transaksi diperbarui" : "Transaksi tersimpan" });
    return;
  }

  if (form.id === "budget-form" && state.ui.modal?.kind === "BUDGET") {
    const f = state.ui.modal.form;
    const limit = MoneyFormatter.parsePositiveRupiahInput(f.limitDigits);
    if (!f.categoryId) {
      state.ui.modal.error = "Pilih kategori terlebih dahulu";
      renderModalOnly({ animate: false });
      return;
    }
    if (!limit) {
      state.ui.modal.error = "Nominal batas harus lebih dari Rp 0";
      renderModalOnly({ animate: false });
      return;
    }
    const cycle = PaydayCycle.calculateCycle(
      Date.now(),
      state.snapshot.preferences.paydayStartDay,
      state.ui.cycleOffset
    );
    await storage.saveBudget({ categoryId: f.categoryId, monthKey: cycle.monthKey, limitAmount: limit });
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Anggaran kategori disimpan" });
    return;
  }

  if (form.id === "wallet-form" && state.ui.modal?.kind === "WALLET") {
    const f = state.ui.modal.form;
    const initBal = MoneyFormatter.parseNonNegativeRupiahInput(f.initialBalanceDigits) ?? 0;
    const iconKey = f.type === WalletType.CASH ? "wallet" : f.type === WalletType.BANK ? "bank" : "ewallet";
    const colorToken = f.type === WalletType.CASH ? "emerald" : f.type === WalletType.BANK ? "navy" : "amber";
    const res = await storage.saveWallet({
      existingId: f.existingId,
      name: f.name,
      type: f.type,
      initialBalance: initBal,
      iconKey,
      colorToken,
    });
    if (!res.ok) {
      state.ui.modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: f.existingId ? "Dompet diperbarui" : "Dompet ditambahkan" });
    return;
  }

  if (form.id === "category-form" && state.ui.modal?.kind === "CATEGORY") {
    const f = state.ui.modal.form;
    const res = await storage.saveCustomCategory(f);
    if (!res.ok) {
      state.ui.modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Kategori kustom ditambahkan" });
    return;
  }

  if (form.id === "preset-form" && state.ui.modal?.kind === "PRESET") {
    const f = state.ui.modal.form;
    const amount = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);
    const res = await storage.saveQuickPreset({
      title: f.title,
      type: TransactionType.EXPENSE,
      amount,
      categoryId: f.categoryId,
      walletId: f.walletId,
      note: f.title,
    });
    if (!res.ok) {
      state.ui.modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Template cepat ditambahkan" });
    return;
  }

  if (form.id === "pin-form" && state.ui.modal?.kind === "PIN") {
    const m = state.ui.modal;
    if (!/^\d{4,6}$/.test(m.pin)) {
      m.error = "PIN harus 4 sampai 6 digit angka";
      renderModalOnly({ animate: false });
      return;
    }
    if (m.pin !== m.confirmPin) {
      m.error = "Konfirmasi PIN tidak cocok";
      renderModalOnly({ animate: false });
      return;
    }
    const pinHash = await hashPin(m.pin);
    state.ui.modal = null;
    await storage.updatePreferences({ pinHash });
    await reloadSnapshot();
    showSnackbar({ text: "Kunci PIN berhasil diaktifkan" });
  }
});

// Close modal with Escape key
document.addEventListener("keydown", (event) => {
  if (event.key === "Escape" && state.ui.modal) {
    state.ui.modal = null;
    renderModalOnly({ animate: false });
  }
});

// Live system theme, network status, and PWA install prompt listeners
window.matchMedia?.("(prefers-color-scheme: dark)").addEventListener("change", () => {
  if (state.snapshot) applyTheme(state.snapshot.preferences.themeMode);
});
window.addEventListener("online", () => {
  state.ui.isOnline = true;
  render();
});
window.addEventListener("offline", () => {
  state.ui.isOnline = false;
  render();
});
window.addEventListener("beforeinstallprompt", (event) => {
  event.preventDefault();
  state.ui.deferredInstallPrompt = event;
  render();
});

// Register offline-first Service Worker
if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  });
}

// Expose runtime diagnostics for automated verification
window.__SAKUKU_RUNTIME__ = {
  version: "1.1.0",
  getAnimationStackInfo,
};

initSmoothScroll();
reloadSnapshot({ checkLock: true });
