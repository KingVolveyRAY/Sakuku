import { SakuKuStorage } from "./data/storage.js";
import {
  AtmosphereCalculator,
  BackupService,
  DateFormatter,
  FinanceCalculator,
  MoneyFormatter,
  PaydayCycle,
  ScheduleCalculator,
  ScheduleCategory,
  ThemeMode,
  TransactionType,
  WalletType,
  WeatherMood,
  hashPin,
} from "./domain/finance.js";
import { iconSvg, escapeHtml } from "./ui/icons.js";
import {
  getAnimationStackInfo,
  initSmoothScroll,
  mountModalAnimations,
  mountPageAnimations,
  resetDockCompact,
  setDockScrollObserver,
  setModalScrollLock,
  smoothScrollToTop,
} from "./ui/motionEngine.js";
import { getActiveDayPhase, initSkyEngine, updateSkyState } from "./ui/skyEngine.js";
import {
  renderBeranda,
  renderDynamicIsland,
  renderHistoryResults,
  renderJadwal,
  renderLockScreen,
  renderModal,
  renderProfil,
  renderRiwayat,
} from "./ui/views.js";

const TABS = [
  { id: "BERANDA", label: "Beranda", icon: "home" },
  { id: "JADWAL", label: "Jadwal", icon: "calendar" },
  { id: "RIWAYAT", label: "Riwayat", icon: "history" },
  { id: "PROFIL", label: "Profil", icon: "user" },
];

const storage = new SakuKuStorage();
const nowInit = new Date();

const state = {
  isLoading: true,
  loadError: null,
  isUnlocked: true,
  unlockError: null,
  snapshot: null,
  ui: {
    activeTab: "BERANDA",
    riwayatSegment: "TRANSAKSI",
    scheduleStatusFilter: "ALL",
    openProfilSection: null,
    cycleOffset: 0,
    calendarYear: nowInit.getFullYear(),
    calendarMonth: nowInit.getMonth() + 1,
    selectedDateKey: DateFormatter.localDateKey(nowInit.getTime()),
    filterBySelectedDay: false,
    historySearch: "",
    historyTypeFilter: null,
    historyWalletFilter: null,
    historyLimit: 15,
    isDockCompact: false,
    manualIsland: null,
    dismissedIslandId: null,
    islandExpanded: false,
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
  if (metaTheme) metaTheme.setAttribute("content", effective === "dark" ? "#07122E" : "#E2EEFF");
  const metaApple = document.getElementById("meta-apple-status");
  if (metaApple) metaApple.setAttribute("content", effective === "dark" ? "black-translucent" : "default");
  updateSkyState({
    isDark: effective === "dark",
    mood: state.snapshot?.preferences?.weatherMood || WeatherMood.AUTO,
    emphasizeSky: state.ui.activeTab === "BERANDA",
  });
}

function computeDerived() {
  const snap = state.snapshot;
  const prefs = snap.preferences;
  const now = Date.now();
  const activeCycle = PaydayCycle.calculateCycle(now, prefs.paydayStartDay, state.ui.cycleOffset);
  const walletsWithBalance = FinanceCalculator.computeWalletBalances(snap.wallets, snap.transactions);
  const summary = FinanceCalculator.computeCycleSummary(walletsWithBalance, snap.transactions, activeCycle);
  const walletsById = new Map(snap.wallets.map((w) => [w.id, w]));
  const categoriesById = new Map(snap.categories.map((c) => [c.id, c]));
  const cycleTransactions = snap.transactions.filter(
    (t) => t.occurredAt >= activeCycle.startMillis && t.occurredAt < activeCycle.endExclusiveMillis
  );
  const expenseBreakdown = FinanceCalculator.computeExpenseBreakdown(snap.transactions, categoriesById, activeCycle);
  const budgetProgress = FinanceCalculator.computeBudgetProgress(snap.budgets, categoriesById, snap.transactions, activeCycle);
  const scheduleStats = ScheduleCalculator.computeStats(snap.schedules);
  const nextSchedule = ScheduleCalculator.findNextUpcoming(snap.schedules, now);
  const savingsGoals = ScheduleCalculator.computeSavingsProgress(snap.savingsGoals);

  let autoIsland = null;
  if (prefs.dynamicIslandEnabled && nextSchedule && nextSchedule.dynamicIslandEnabled && nextSchedule.id !== state.ui.dismissedIslandId) {
    const startMs = ScheduleCalculator.scheduleStartMillis(nextSchedule);
    const diffMin = (startMs - now) / 60_000;
    if (diffMin >= -60 && diffMin <= 360) {
      autoIsland = {
        scheduleId: nextSchedule.id,
        title: nextSchedule.title,
        subtitle: `${ScheduleCalculator.formatTimeRange(nextSchedule.startMinute, nextSchedule.endMinute)}${nextSchedule.location ? ` · ${nextSchedule.location}` : ""}`,
        targetMillis: startMs,
        isDemo: false,
      };
    }
  }

  return {
    preferences: prefs,
    dayPhase: getActiveDayPhase(),
    cycleOffset: state.ui.cycleOffset,
    activeCycle,
    walletsWithBalance,
    categories: snap.categories,
    transactions: snap.transactions,
    cycleTransactions,
    quickPresets: snap.quickPresets,
    schedules: snap.schedules,
    scheduleStats,
    nextSchedule,
    savingsGoals,
    activeIsland: state.ui.manualIsland || autoIsland,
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
  const undoActionName = sb?.undoMode === "cancel-instant" ? "undo-instant-tx" : "undo-delete";
  host.innerHTML = sb ? `
    <div class="snackbar ${sb.isError ? "error" : ""}" role="status" aria-live="polite">
      <span>${escapeHtml(sb.text)}</span>
      ${sb.undoTxId ? `<button type="button" class="snackbar-action" data-action="${undoActionName}" data-id="${escapeHtml(sb.undoTxId)}">Urungkan</button>` : ""}
    </div>
  ` : "";
}

function showSnackbar({ text, isError = false, undoTxId = null, undoMode = "restore" }) {
  clearTimeout(snackbarTimer);
  state.ui.snackbar = { text, isError, undoTxId, undoMode };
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

function trySendWebNotification(title, body) {
  if (typeof Notification === "undefined") return;
  if (Notification.permission === "granted") {
    try {
      new Notification(title, { body, icon: "./icons/icon-192.png" });
    } catch {
      // Ignore browser restriction
    }
  } else if (Notification.permission === "default") {
    Notification.requestPermission?.().then((perm) => {
      if (perm === "granted") {
        try {
          new Notification(title, { body, icon: "./icons/icon-192.png" });
        } catch {
          // Ignore
        }
      }
    }).catch(() => {});
  }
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

function openScheduleModal(editing = null) {
  state.ui.modal = {
    kind: "SCHEDULE",
    error: null,
    form: {
      existingId: editing?.id ?? null,
      title: editing?.title ?? "",
      category: editing?.category ?? ScheduleCategory.WORK,
      dateKey: editing?.dateKey ?? state.ui.selectedDateKey ?? DateFormatter.localDateKey(Date.now()),
      startTime: ScheduleCalculator.formatMinuteOfDay(editing?.startMinute ?? 540),
      endTime: ScheduleCalculator.formatMinuteOfDay(editing?.endMinute ?? 1020),
      location: editing?.location ?? "",
      note: editing?.note ?? "",
      amountDigits: editing?.amount ? String(editing.amount) : "",
      reminderMinutesBefore: editing?.reminderMinutesBefore ?? 15,
      dynamicIslandEnabled: editing ? editing.dynamicIslandEnabled !== false : true,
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

  document.body.classList.toggle("tab-beranda", state.ui.activeTab === "BERANDA");

  if (state.isLoading) {
    root.innerHTML = `
      <div class="state-loading" role="status" aria-live="polite">
        <div class="spinner" aria-hidden="true"></div>
        <p class="muted-text">Memuat data SakuKu...</p>
      </div>
    `;
    return;
  }

  if (state.loadError) {
    root.innerHTML = `
      <div class="app-frame" style="padding:24px;justify-content:center;">
        <div class="card state-card">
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
  updateSkyState({
    mood: derived.preferences.weatherMood || WeatherMood.AUTO,
    isDark: resolveTheme(derived.preferences.themeMode) === "dark",
    emphasizeSky: state.ui.activeTab === "BERANDA",
  });
  let bodyHtml = "";
  if (state.ui.activeTab === "BERANDA") bodyHtml = renderBeranda(derived);
  else if (state.ui.activeTab === "JADWAL") bodyHtml = renderJadwal(derived, state.ui);
  else if (state.ui.activeTab === "RIWAYAT") bodyHtml = renderRiwayat(derived, state.ui);
  else bodyHtml = renderProfil(derived, state.ui);

  const viewKey = `${state.ui.activeTab}:${state.ui.riwayatSegment}:${state.ui.cycleOffset}:${state.ui.calendarYear}-${state.ui.calendarMonth}`;
  const animateEntrances = forceAnimate || lastAnimatedViewKey !== viewKey;
  lastAnimatedViewKey = viewKey;

  const fabAction = state.ui.activeTab === "JADWAL" ? "open-schedule-modal" : "open-new-tx";
  const fabAria = state.ui.activeTab === "JADWAL" ? "Tambah jadwal baru" : "Catat transaksi baru";

  root.innerHTML = `
    <div class="app-frame">
      ${renderDynamicIsland(derived.activeIsland, state.ui.islandExpanded)}

      <main class="main-content" id="main-content">
        ${bodyHtml}
      </main>

      <div class="floating-dock-shell ${state.ui.isDockCompact ? "compact" : ""}">
        <nav class="bottom-nav-pill" aria-label="Navigasi utama">
          ${TABS.map((t) => `
            <button type="button" class="nav-item ${state.ui.activeTab === t.id ? "active" : ""}" data-action="switch-tab" data-tab="${t.id}" aria-current="${state.ui.activeTab === t.id ? "page" : "false"}">
              ${iconSvg(t.icon, 20)}
              <span>${t.label}</span>
            </button>
          `).join("")}
        </nav>
        <button type="button" class="dock-fab-circle" data-action="${fabAction}" aria-label="${fabAria}">
          ${iconSvg("plus", 24)}
        </button>
      </div>
    </div>

    <div id="modal-root"></div>
    <div id="snackbar-root"></div>
  `;

  mountPageAnimations(root, { animateEntrances });
  renderModalOnly({ animate: false });
  renderSnackbarOnly();
}

function updateHistoryListInPlace() {
  if (state.ui.riwayatSegment === "JADWAL") {
    return render();
  }
  const clearBtn = document.getElementById("clear-history-search-btn");
  if (clearBtn) clearBtn.hidden = !state.ui.historySearch;
  const container = document.getElementById("history-results");
  if (!container) return render();
  container.innerHTML = renderHistoryResults(computeDerived(), state.ui);
}

// Click Event Delegation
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
      state.ui.historyLimit = 15;
      resetDockCompact();
      render({ forceAnimate: true });
      smoothScrollToTop();
      break;

    case "cycle-weather-mood": {
      const currentMood = state.snapshot.preferences.weatherMood || WeatherMood.AUTO;
      const nextMood = AtmosphereCalculator.nextWeatherMood(currentMood);
      await storage.updatePreferences({ weatherMood: nextMood });
      await reloadSnapshot();
      const meta = AtmosphereCalculator.getPhaseMeta(getActiveDayPhase(), nextMood);
      showSnackbar({ text: `Suasana langit: ${meta.badgeLabel}` });
      break;
    }

    case "set-weather-mood": {
      const mood = target.getAttribute("data-mood") || WeatherMood.AUTO;
      await storage.updatePreferences({ weatherMood: mood });
      await reloadSnapshot();
      const meta = AtmosphereCalculator.getPhaseMeta(getActiveDayPhase(), mood);
      showSnackbar({ text: `Suasana langit: ${meta.badgeLabel}` });
      break;
    }

    case "load-more-history":
      state.ui.historyLimit = (state.ui.historyLimit || 15) + 15;
      updateHistoryListInPlace();
      break;

    case "open-stats":
      state.ui.activeTab = "RIWAYAT";
      state.ui.riwayatSegment = "ANGGARAN";
      render({ forceAnimate: true });
      smoothScrollToTop();
      break;

    case "set-riwayat-seg":
      state.ui.riwayatSegment = target.getAttribute("data-seg") || "TRANSAKSI";
      render({ forceAnimate: true });
      break;

    case "filter-sched-status":
      state.ui.scheduleStatusFilter = target.getAttribute("data-status") || "ALL";
      render();
      break;

    case "toggle-profil-section": {
      const sec = target.getAttribute("data-section");
      state.ui.openProfilSection = state.ui.openProfilSection === sec ? null : sec;
      render();
      break;
    }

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

    case "toggle-holidays":
      await storage.updatePreferences({
        showIndonesianHolidays: !(state.snapshot.preferences.showIndonesianHolidays !== false),
      });
      await reloadSnapshot();
      break;

    case "toggle-dynamic-island": {
      const nextVal = !state.snapshot.preferences.dynamicIslandEnabled;
      if (!nextVal) state.ui.manualIsland = null;
      await storage.updatePreferences({ dynamicIslandEnabled: nextVal });
      await reloadSnapshot();
      break;
    }

    case "trigger-island-test": {
      const targetMs = Date.now() + 15 * 60_000;
      state.ui.manualIsland = {
        scheduleId: "demo_island",
        title: "Pengingat Jadwal SakuKu",
        subtitle: "Live Pill Dynamic Island aktif",
        targetMillis: targetMs,
        isDemo: true,
      };
      state.ui.islandExpanded = false;
      trySendWebNotification("Pengingat Jadwal SakuKu", "Dynamic Island aktif · 15 menit menuju jadwal");
      render();
      showSnackbar({ text: "Dynamic Island aktif di bagian atas layar" });
      break;
    }

    case "pin-schedule-island": {
      const id = target.getAttribute("data-id");
      const sched = state.snapshot.schedules.find((s) => s.id === id);
      if (sched) {
        state.ui.dismissedIslandId = null;
        state.ui.manualIsland = {
          scheduleId: sched.id,
          title: sched.title,
          subtitle: `${ScheduleCalculator.formatTimeRange(sched.startMinute, sched.endMinute)}${sched.location ? ` · ${sched.location}` : ""}`,
          targetMillis: ScheduleCalculator.scheduleStartMillis(sched),
          isDemo: false,
        };
        trySendWebNotification(sched.title, state.ui.manualIsland.subtitle);
        render();
        showSnackbar({ text: "Jadwal disematkan ke Dynamic Island" });
      }
      break;
    }

    case "toggle-island-expand":
      state.ui.islandExpanded = !state.ui.islandExpanded;
      render();
      break;

    case "island-snooze":
      if (state.ui.manualIsland) {
        state.ui.manualIsland = {
          ...state.ui.manualIsland,
          targetMillis: Date.now() + 10 * 60_000,
        };
      }
      state.ui.islandExpanded = false;
      render();
      showSnackbar({ text: "Pengingat ditunda 10 menit" });
      break;

    case "island-dismiss": {
      const active = computeDerived().activeIsland;
      state.ui.manualIsland = null;
      state.ui.islandExpanded = false;
      if (active && !active.isDemo) state.ui.dismissedIslandId = active.scheduleId;
      render();
      break;
    }

    case "island-complete": {
      const active = computeDerived().activeIsland;
      if (active && !active.isDemo) {
        const sched = state.snapshot.schedules.find((s) => s.id === active.scheduleId);
        if (sched) await storage.completeSchedule(sched);
      }
      state.ui.manualIsland = null;
      state.ui.islandExpanded = false;
      await reloadSnapshot();
      showSnackbar({ text: "Jadwal ditandai selesai" });
      break;
    }

    // Calendar Actions
    case "cal-shift-month": {
      const delta = Number(target.getAttribute("data-delta") || 0);
      const d = new Date(state.ui.calendarYear, state.ui.calendarMonth - 1 + delta, 1);
      state.ui.calendarYear = d.getFullYear();
      state.ui.calendarMonth = d.getMonth() + 1;
      state.ui.filterBySelectedDay = false;
      render();
      break;
    }

    case "cal-select-day": {
      const dateKey = target.getAttribute("data-date");
      if (dateKey) {
        const [yy, mm] = dateKey.split("-").map(Number);
        state.ui.calendarYear = yy;
        state.ui.calendarMonth = mm;
        state.ui.selectedDateKey = dateKey;
        state.ui.filterBySelectedDay = true;
        render();
      }
      break;
    }

    case "cal-toggle-scope":
      state.ui.filterBySelectedDay = !state.ui.filterBySelectedDay;
      render();
      break;

    case "cal-reset-today": {
      const n = new Date();
      state.ui.calendarYear = n.getFullYear();
      state.ui.calendarMonth = n.getMonth() + 1;
      state.ui.selectedDateKey = DateFormatter.localDateKey(n.getTime());
      state.ui.filterBySelectedDay = false;
      render();
      break;
    }

    case "open-schedule-modal":
      openScheduleModal(null);
      break;

    case "edit-schedule": {
      const sched = state.snapshot.schedules.find((s) => s.id === target.getAttribute("data-id"));
      if (sched) openScheduleModal(sched);
      break;
    }

    case "sched-set-cat":
      if (state.ui.modal?.kind === "SCHEDULE") {
        state.ui.modal.form.category = target.getAttribute("data-cat");
        renderModalOnly({ animate: false });
      }
      break;

    case "sched-set-rem":
      if (state.ui.modal?.kind === "SCHEDULE") {
        state.ui.modal.form.reminderMinutesBefore = Number(target.getAttribute("data-min"));
        renderModalOnly({ animate: false });
      }
      break;

    case "sched-toggle-island":
      if (state.ui.modal?.kind === "SCHEDULE") {
        state.ui.modal.form.dynamicIslandEnabled = !state.ui.modal.form.dynamicIslandEnabled;
        renderModalOnly({ animate: false });
      }
      break;

    case "delete-schedule": {
      const id = target.getAttribute("data-id");
      state.ui.modal = null;
      if (state.ui.manualIsland?.scheduleId === id) state.ui.manualIsland = null;
      await storage.deleteSchedule(id);
      await reloadSnapshot();
      showSnackbar({ text: "Jadwal dihapus" });
      break;
    }

    case "complete-schedule": {
      const id = target.getAttribute("data-id");
      const withTx = target.getAttribute("data-with-tx") === "1";
      const sched = state.snapshot.schedules.find((s) => s.id === id);
      if (sched) {
        await storage.completeSchedule(sched, { logLinkedTransaction: withTx });
        if (state.ui.manualIsland?.scheduleId === id) state.ui.manualIsland = null;
        await reloadSnapshot();
        showSnackbar({ text: withTx ? "Jadwal selesai & transaksi tercatat" : "Jadwal ditandai selesai" });
      }
      break;
    }

    case "reopen-schedule": {
      const sched = state.snapshot.schedules.find((s) => s.id === target.getAttribute("data-id"));
      if (sched) {
        await storage.reopenSchedule(sched);
        await reloadSnapshot();
        showSnackbar({ text: "Jadwal dibuka kembali" });
      }
      break;
    }

    // Savings Goals
    case "open-goal-modal":
      state.ui.modal = {
        kind: "GOAL",
        error: null,
        form: { title: "", targetDigits: "", currentDigits: "0" },
      };
      renderModalOnly({ animate: true });
      break;

    case "open-topup-goal": {
      const goal = state.snapshot.savingsGoals.find((g) => g.id === target.getAttribute("data-id"));
      if (goal) {
        state.ui.modal = { kind: "TOPUP_GOAL", goalId: goal.id, title: goal.title, amountDigits: "", error: null };
        renderModalOnly({ animate: true });
      }
      break;
    }

    case "delete-goal":
      await storage.deleteSavingsGoal(target.getAttribute("data-id"));
      await reloadSnapshot();
      showSnackbar({ text: "Target tabungan dihapus" });
      break;

    case "open-profile-modal":
      state.ui.modal = {
        kind: "PROFILE",
        displayName: state.snapshot.preferences.displayName,
        profileRole: state.snapshot.preferences.profileRole,
      };
      renderModalOnly({ animate: true });
      break;

    case "open-new-tx":
      openTransactionModal();
      break;

    case "open-preset": {
      const preset = state.snapshot.quickPresets.find((p) => p.id === target.getAttribute("data-id"));
      openTransactionModal({ preset });
      break;
    }

    case "instant-preset": {
      const preset = state.snapshot.quickPresets.find((p) => p.id === target.getAttribute("data-id"));
      if (preset) {
        const res = await storage.instantLogQuickPreset(preset);
        if (res.ok) {
          await reloadSnapshot();
          showSnackbar({
            text: `Tercatat satset: ${preset.title} (${MoneyFormatter.formatRupiah(preset.amount)})`,
            undoTxId: res.id,
            undoMode: "cancel-instant",
          });
        } else {
          showSnackbar({ text: res.message || "Gagal mencatat template", isError: true });
        }
      }
      break;
    }

    case "undo-instant-tx": {
      const txId = target.getAttribute("data-id");
      state.ui.snackbar = null;
      renderSnackbarOnly();
      await storage.softDeleteTransaction(txId);
      await reloadSnapshot();
      showSnackbar({ text: "Pencatatan cepat dibatalkan" });
      break;
    }

    case "tx-apply-preset": {
      if (state.ui.modal?.kind === "TX") {
        const preset = state.snapshot.quickPresets.find((p) => p.id === target.getAttribute("data-id"));
        if (preset) {
          state.ui.modal.form.type = preset.type || TransactionType.EXPENSE;
          state.ui.modal.form.amountDigits = String(preset.amount);
          state.ui.modal.form.categoryId = preset.categoryId || state.ui.modal.form.categoryId;
          state.ui.modal.form.walletId = preset.walletId || state.ui.modal.form.walletId;
          state.ui.modal.form.note = preset.note || preset.title;
          state.ui.modal.errorField = null;
          state.ui.modal.errorMessage = null;
          renderModalOnly({ animate: false });
        }
      }
      break;
    }

    case "tx-add-amount": {
      if (state.ui.modal?.kind === "TX") {
        const delta = Number(target.getAttribute("data-delta") || 0);
        const cur = Number(state.ui.modal.form.amountDigits || 0) || 0;
        state.ui.modal.form.amountDigits = MoneyFormatter.sanitizeDigits(String(cur + delta));
        state.ui.modal.errorField = null;
        renderModalOnly({ animate: false });
      }
      break;
    }

    case "edit-tx": {
      const tx = state.snapshot.transactions.find((t) => t.id === target.getAttribute("data-id"));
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
        const stillMatches = state.snapshot.categories.some((c) => c.id === modal.form.categoryId && c.type === nextType);
        if (!stillMatches) {
          modal.form.categoryId = state.snapshot.categories.find((c) => c.type === nextType)?.id ?? "";
        }
      } else if (!modal.form.targetWalletId || modal.form.targetWalletId === modal.form.walletId) {
        modal.form.targetWalletId = state.snapshot.wallets.find((w) => !w.isArchived && w.id !== modal.form.walletId)?.id ?? "";
      }
      renderModalOnly({ animate: false });
      break;
    }

    case "tx-set-wallet":
      if (state.ui.modal?.kind === "TX") {
        state.ui.modal.form.walletId = target.getAttribute("data-id");
        renderModalOnly({ animate: false });
      }
      break;

    case "tx-set-target-wallet":
      if (state.ui.modal?.kind === "TX") {
        state.ui.modal.form.targetWalletId = target.getAttribute("data-id");
        renderModalOnly({ animate: false });
      }
      break;

    case "tx-set-category":
      if (state.ui.modal?.kind === "TX") {
        state.ui.modal.form.categoryId = target.getAttribute("data-id");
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
      state.ui.modal = { kind: "BUDGET", error: null, form: { categoryId: firstCat?.id ?? "", limitDigits: "" } };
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
        state.ui.modal.day = PaydayCycle.clampPaydayStartDay(state.ui.modal.day + Number(target.getAttribute("data-delta") || 0));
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
          form: { existingId: w.id, name: w.name, type: w.type, initialBalanceDigits: String(w.initialBalance) },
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
          existingId: null,
          title: "",
          type: TransactionType.EXPENSE,
          amountDigits: "",
          note: "",
          categoryId: firstCat?.id ?? "",
          walletId: firstWallet?.id ?? "",
        },
      };
      renderModalOnly({ animate: true });
      break;
    }

    case "edit-preset": {
      const p = state.snapshot.quickPresets.find((item) => item.id === target.getAttribute("data-id"));
      if (p) {
        state.ui.modal = {
          kind: "PRESET",
          error: null,
          form: {
            existingId: p.id,
            title: p.title,
            type: p.type === TransactionType.INCOME ? TransactionType.INCOME : TransactionType.EXPENSE,
            amountDigits: String(p.amount),
            note: p.note || "",
            categoryId: p.categoryId || "",
            walletId: p.walletId || "",
          },
        };
        renderModalOnly({ animate: true });
      }
      break;
    }

    case "preset-set-type":
      if (state.ui.modal?.kind === "PRESET") {
        const nextType = target.getAttribute("data-type") === TransactionType.INCOME ? TransactionType.INCOME : TransactionType.EXPENSE;
        state.ui.modal.form.type = nextType;
        const stillMatches = state.snapshot.categories.some((c) => c.id === state.ui.modal.form.categoryId && c.type === nextType);
        if (!stillMatches) {
          state.ui.modal.form.categoryId = state.snapshot.categories.find((c) => c.type === nextType)?.id ?? "";
        }
        renderModalOnly({ animate: false });
      }
      break;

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
      if (state.ui.modal?.kind === "PRESET") state.ui.modal = null;
      await storage.deleteQuickPreset(target.getAttribute("data-id"));
      await reloadSnapshot();
      showSnackbar({ text: "Template dihapus" });
      break;

    case "export-csv": {
      const csv = await storage.buildExportCsv();
      downloadFile(`sakuku-transaksi-${DateFormatter.localDateKey(Date.now())}.csv`, csv, "text/csv;charset=utf-8");
      showSnackbar({ text: "File CSV berhasil diunduh" });
      break;
    }

    case "export-json": {
      const json = await storage.buildExportJson();
      downloadFile(`sakuku-backup-${DateFormatter.localDateKey(Date.now())}.json`, json, "application/json;charset=utf-8");
      showSnackbar({ text: "Backup JSON v2 berhasil diunduh" });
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
  }
});

// Controlled inputs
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
  } else if (modal.kind === "SCHEDULE") {
    if (el.id === "sched-title-input") modal.form.title = el.value;
    if (el.id === "sched-date-input") modal.form.dateKey = el.value;
    if (el.id === "sched-start-input") modal.form.startTime = el.value;
    if (el.id === "sched-end-input") modal.form.endTime = el.value;
    if (el.id === "sched-loc-input") modal.form.location = el.value;
    if (el.id === "sched-note-input") modal.form.note = el.value;
    if (el.id === "sched-amt-input") {
      modal.form.amountDigits = MoneyFormatter.sanitizeDigits(el.value);
      el.value = modal.form.amountDigits;
    }
  } else if (modal.kind === "GOAL") {
    if (el.id === "goal-title-input") modal.form.title = el.value;
    if (el.id === "goal-target-input") {
      modal.form.targetDigits = MoneyFormatter.sanitizeDigits(el.value);
      el.value = modal.form.targetDigits;
    }
    if (el.id === "goal-current-input") {
      modal.form.currentDigits = el.value.replace(/\D+/g, "").slice(0, 12);
      el.value = modal.form.currentDigits;
    }
  } else if (modal.kind === "TOPUP_GOAL" && el.id === "topup-amt-input") {
    modal.amountDigits = MoneyFormatter.sanitizeDigits(el.value);
    el.value = modal.amountDigits;
  } else if (modal.kind === "PROFILE") {
    if (el.id === "profile-name-input") modal.displayName = el.value;
    if (el.id === "profile-role-input") modal.profileRole = el.value;
  } else if (modal.kind === "BUDGET" && el.id === "budget-limit-input") {
    modal.form.limitDigits = MoneyFormatter.sanitizeDigits(el.value);
    el.value = modal.form.limitDigits;
  } else if (modal.kind === "WALLET") {
    if (el.id === "wallet-name-input") modal.form.name = el.value;
    if (el.id === "wallet-balance-input") {
      modal.form.initialBalanceDigits = el.value.replace(/\D+/g, "").slice(0, 12) || "0";
      el.value = modal.form.initialBalanceDigits;
    }
  } else if (modal.kind === "CATEGORY" && el.id === "cat-name-input") {
    modal.form.name = el.value;
  } else if (modal.kind === "PRESET") {
    if (el.id === "preset-title-input") modal.form.title = el.value;
    if (el.id === "preset-note-input") modal.form.note = el.value;
    if (el.id === "preset-amount-input") {
      modal.form.amountDigits = MoneyFormatter.sanitizeDigits(el.value);
      el.value = modal.form.amountDigits;
    }
  } else if (modal.kind === "PIN") {
    if (el.id === "pin-new-input") modal.pin = el.value.replace(/\D+/g, "").slice(0, 6);
    if (el.id === "pin-confirm-input") modal.confirmPin = el.value.replace(/\D+/g, "").slice(0, 6);
    el.value = el.id === "pin-new-input" ? modal.pin : modal.confirmPin;
  }
});

// File import handler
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
  } catch {
    showSnackbar({ text: "Gagal membaca file backup", isError: true });
  }
});

// Form submit handlers
document.addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.target;

  if (form.id === "unlock-pin-form") {
    const input = document.getElementById("unlock-pin-input");
    const entered = await hashPin(String(input?.value || ""));
    if (entered === state.snapshot.preferences.pinHash) {
      state.isUnlocked = true;
      state.unlockError = null;
      render({ forceAnimate: true });
    } else {
      state.unlockError = "PIN salah. Coba lagi.";
      render();
    }
    return;
  }

  const modal = state.ui.modal;
  if (!modal) return;

  if (form.id === "tx-form" && modal.kind === "TX") {
    const f = modal.form;
    const amount = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);
    const res = await storage.saveTransaction({
      existingId: f.existingId,
      type: f.type,
      amount,
      walletId: f.walletId,
      targetWalletId: f.targetWalletId,
      categoryId: f.categoryId,
      note: f.note,
      occurredAt: f.occurredAt,
    });
    if (!res.ok) {
      modal.errorField = res.field || "general";
      modal.errorMessage = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: f.existingId ? "Transaksi diperbarui" : "Transaksi tersimpan" });
    return;
  }

  if (form.id === "schedule-form" && modal.kind === "SCHEDULE") {
    const f = modal.form;
    const startMin = ScheduleCalculator.timeInputToMinute(f.startTime, 540);
    const endMin = ScheduleCalculator.timeInputToMinute(f.endTime, 1020);
    const amount = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);
    const res = await storage.saveSchedule({
      existingId: f.existingId,
      title: f.title,
      category: f.category,
      dateKey: f.dateKey,
      startMinute: startMin,
      endMinute: endMin,
      location: f.location,
      note: f.note,
      amount,
      reminderMinutesBefore: f.reminderMinutesBefore,
      dynamicIslandEnabled: f.dynamicIslandEnabled,
    });
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: f.existingId ? "Jadwal diperbarui" : "Jadwal & pengingat tersimpan" });
    return;
  }

  if (form.id === "goal-form" && modal.kind === "GOAL") {
    const f = modal.form;
    const target = MoneyFormatter.parsePositiveRupiahInput(f.targetDigits);
    const current = MoneyFormatter.parseNonNegativeRupiahInput(f.currentDigits) ?? 0;
    const res = await storage.saveSavingsGoal({
      existingId: null,
      title: f.title,
      targetAmount: target,
      currentAmount: current,
    });
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Target tabungan tersimpan" });
    return;
  }

  if (form.id === "topup-goal-form" && modal.kind === "TOPUP_GOAL") {
    const delta = MoneyFormatter.parsePositiveRupiahInput(modal.amountDigits);
    const res = await storage.topUpSavingsGoal(modal.goalId, delta);
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Saldo target tabungan ditambah" });
    return;
  }

  if (form.id === "profile-form" && modal.kind === "PROFILE") {
    const name = String(modal.displayName || "").trim().slice(0, 40) || "Pengguna SakuKu";
    const role = String(modal.profileRole || "").trim().slice(0, 48) || "Keuangan & Jadwal Pribadi";
    state.ui.modal = null;
    await storage.updatePreferences({ displayName: name, profileRole: role });
    await reloadSnapshot();
    showSnackbar({ text: "Profil lokal diperbarui" });
    return;
  }

  if (form.id === "budget-form" && modal.kind === "BUDGET") {
    const limit = MoneyFormatter.parsePositiveRupiahInput(modal.form.limitDigits);
    const derived = computeDerived();
    const res = await storage.saveBudget({
      categoryId: modal.form.categoryId,
      monthKey: derived.activeCycle.monthKey,
      limitAmount: limit,
    });
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Anggaran kategori tersimpan" });
    return;
  }

  if (form.id === "wallet-form" && modal.kind === "WALLET") {
    const f = modal.form;
    const iconKey = f.type === WalletType.CASH ? "wallet" : f.type === WalletType.BANK ? "bank" : "ewallet";
    const colorToken = f.type === WalletType.CASH ? "emerald" : f.type === WalletType.BANK ? "navy" : "amber";
    const res = await storage.saveWallet({
      existingId: f.existingId,
      name: f.name,
      type: f.type,
      initialBalance: Number(f.initialBalanceDigits) || 0,
      iconKey,
      colorToken,
    });
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Dompet tersimpan" });
    return;
  }

  if (form.id === "category-form" && modal.kind === "CATEGORY") {
    const res = await storage.saveCustomCategory(modal.form);
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: "Kategori ditambahkan" });
    return;
  }

  if (form.id === "preset-form" && modal.kind === "PRESET") {
    const f = modal.form;
    const amt = MoneyFormatter.parsePositiveRupiahInput(f.amountDigits);
    const res = await storage.saveQuickPreset({
      existingId: f.existingId || null,
      title: f.title,
      type: f.type || TransactionType.EXPENSE,
      amount: amt,
      categoryId: f.categoryId,
      walletId: f.walletId,
      note: f.note || f.title,
    });
    if (!res.ok) {
      modal.error = res.message;
      renderModalOnly({ animate: false });
      return;
    }
    state.ui.modal = null;
    await reloadSnapshot();
    showSnackbar({ text: res.isEdit ? "Template cepat diperbarui" : "Template cepat tersimpan" });
    return;
  }

  if (form.id === "pin-form" && modal.kind === "PIN") {
    if (modal.pin.length < 4) {
      modal.error = "PIN minimal 4 digit angka";
      renderModalOnly({ animate: false });
      return;
    }
    if (modal.pin !== modal.confirmPin) {
      modal.error = "Konfirmasi PIN tidak cocok";
      renderModalOnly({ animate: false });
      return;
    }
    const hashed = await hashPin(modal.pin);
    state.ui.modal = null;
    await storage.updatePreferences({ pinHash: hashed });
    await reloadSnapshot();
    showSnackbar({ text: "Kunci PIN lokal diaktifkan" });
  }
});

// Keyboard accessibility: Escape closes modal, Enter/Space activates card buttons
document.addEventListener("keydown", (event) => {
  if (event.key === "Escape" && state.ui.modal) {
    state.ui.modal = null;
    renderModalOnly({ animate: false });
    return;
  }
  if ((event.key === "Enter" || event.key === " ") && event.target.getAttribute?.("role") === "button") {
    event.preventDefault();
    event.target.click();
  }
});

window.addEventListener("online", () => { state.ui.isOnline = true; render(); });
window.addEventListener("offline", () => { state.ui.isOnline = false; render(); });
window.addEventListener("beforeinstallprompt", (e) => { e.preventDefault(); state.ui.deferredInstallPrompt = e; });
window.matchMedia?.("(prefers-color-scheme: dark)")?.addEventListener("change", () => {
  if (state.snapshot?.preferences?.themeMode === ThemeMode.SYSTEM) {
    applyTheme(ThemeMode.SYSTEM);
  }
});

// Boot
initSmoothScroll();
initSkyEngine(() => {
  if (state.snapshot) render({ forceAnimate: false });
});
setDockScrollObserver((compact) => {
  state.ui.isDockCompact = compact;
  const dock = document.querySelector(".floating-dock-shell");
  if (dock) dock.classList.toggle("compact", compact);
});
window.__SAKUKU_MOTION__ = getAnimationStackInfo;
if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  });
}
reloadSnapshot({ checkLock: true });
