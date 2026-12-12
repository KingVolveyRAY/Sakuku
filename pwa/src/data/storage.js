// Offline-first IndexedDB v2 persistence layer matching Android Room v2 + DataStore schema.

import {
  BackupService,
  DateFormatter,
  DefaultSeedData,
  FinanceCalculator,
  PaydayCycle,
  ScheduleCalculator,
  ScheduleCategory,
  ScheduleStatus,
  ThemeMode,
  TransactionType,
  WeatherMood,
  createId,
} from "../domain/finance.js";

const DB_NAME = "sakuku_db";
const DB_VERSION = 2;
const STORES = [
  "wallets",
  "categories",
  "transactions",
  "budgets",
  "quick_presets",
  "schedules",
  "savings_goals",
  "preferences",
];

const DEFAULT_PREFS = Object.freeze({
  id: "user_prefs",
  themeMode: ThemeMode.DARK,
  privacyBlurEnabled: false,
  paydayStartDay: 1,
  pinHash: null,
  lastWalletId: null,
  displayName: "Pengguna SakuKu",
  profileRole: "Keuangan & Jadwal Pribadi",
  showIndonesianHolidays: true,
  dynamicIslandEnabled: true,
  weatherMood: WeatherMood.AUTO,
});

function reqToPromise(req) {
  return new Promise((resolve, reject) => {
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error("Operasi database lokal gagal"));
  });
}

function txDone(tx) {
  return new Promise((resolve, reject) => {
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error || new Error("Transaksi database gagal"));
    tx.onabort = () => reject(tx.error || new Error("Transaksi database dibatalkan"));
  });
}

// Safari/WebKit auto-commits IDB transactions across microtasks; keep get->put synchronous in onsuccess.
function updateRecordInTx(tx, storeName, id, updater) {
  const store = tx.objectStore(storeName);
  const req = store.get(id);
  req.onsuccess = () => {
    const next = updater(req.result);
    if (next !== undefined) {
      store.put(next);
    }
  };
}

export class SakuKuStorage {
  constructor() {
    this.db = null;
  }

  async init() {
    if (this.db) return this.db;
    if (typeof indexedDB === "undefined") {
      throw new Error("Browser ini tidak mendukung IndexedDB untuk penyimpanan lokal");
    }
    this.db = await new Promise((resolve, reject) => {
      const request = indexedDB.open(DB_NAME, DB_VERSION);
      request.onupgradeneeded = (event) => {
        const db = event.target.result;
        for (const name of STORES) {
          if (!db.objectStoreNames.contains(name)) {
            db.createObjectStore(name, { keyPath: "id" });
          }
        }
      };
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error || new Error("Gagal membuka database lokal"));
    });

    await this.ensureSeeded();
    return this.db;
  }

  async ensureSeeded() {
    const readTx = this.db.transaction(["wallets", "categories", "preferences"], "readonly");
    const [wallets, categories, prefs] = await Promise.all([
      reqToPromise(readTx.objectStore("wallets").getAll()),
      reqToPromise(readTx.objectStore("categories").getAll()),
      reqToPromise(readTx.objectStore("preferences").get("user_prefs")),
    ]);

    const needAllSeed = wallets.length === 0 && categories.length === 0;
    const needCategories = !needAllSeed && categories.length === 0;
    const needPrefs = !prefs;
    if (!needAllSeed && !needCategories && !needPrefs) return;

    const writeTx = this.db.transaction(["wallets", "categories", "quick_presets", "preferences"], "readwrite");
    if (needAllSeed) {
      const now = Date.now();
      for (const w of DefaultSeedData.wallets(now)) writeTx.objectStore("wallets").put(w);
      for (const c of DefaultSeedData.categories()) writeTx.objectStore("categories").put(c);
      for (const p of DefaultSeedData.quickPresets()) writeTx.objectStore("quick_presets").put(p);
    } else if (needCategories) {
      for (const c of DefaultSeedData.categories()) writeTx.objectStore("categories").put(c);
    }
    if (needPrefs) {
      writeTx.objectStore("preferences").put({ ...DEFAULT_PREFS });
    }
    await txDone(writeTx);
  }

  async loadSnapshot() {
    await this.init();
    const tx = this.db.transaction(STORES, "readonly");
    const [wallets, categories, transactions, budgets, quickPresets, schedules, savingsGoals, prefs] = await Promise.all([
      reqToPromise(tx.objectStore("wallets").getAll()),
      reqToPromise(tx.objectStore("categories").getAll()),
      reqToPromise(tx.objectStore("transactions").getAll()),
      reqToPromise(tx.objectStore("budgets").getAll()),
      reqToPromise(tx.objectStore("quick_presets").getAll()),
      reqToPromise(tx.objectStore("schedules").getAll()),
      reqToPromise(tx.objectStore("savings_goals").getAll()),
      reqToPromise(tx.objectStore("preferences").get("user_prefs")),
    ]);

    wallets.sort((a, b) => Number(a.isArchived) - Number(b.isArchived) || a.createdAt - b.createdAt);
    categories.sort((a, b) => a.type.localeCompare(b.type) || a.sortOrder - b.sortOrder || a.name.localeCompare(b.name));
    transactions.sort((a, b) => b.occurredAt - a.occurredAt || b.createdAt - a.createdAt);
    quickPresets.sort((a, b) => a.sortOrder - b.sortOrder || a.title.localeCompare(b.title));
    schedules.sort((a, b) => (a.dateEpochDay - b.dateEpochDay) || (a.startMinute - b.startMinute));
    savingsGoals.sort((a, b) => b.createdAt - a.createdAt);

    return {
      wallets,
      categories,
      transactions: transactions.filter((t) => t.deletedAt == null),
      allTransactions: transactions,
      budgets,
      quickPresets,
      schedules,
      savingsGoals,
      preferences: { ...DEFAULT_PREFS, ...(prefs || {}) },
    };
  }

  async updatePreferences(patch) {
    await this.init();
    let nextPrefs = { ...DEFAULT_PREFS, ...patch, id: "user_prefs" };
    const tx = this.db.transaction(["preferences"], "readwrite");
    updateRecordInTx(tx, "preferences", "user_prefs", (current) => {
      nextPrefs = { ...DEFAULT_PREFS, ...(current || {}), ...patch, id: "user_prefs" };
      return nextPrefs;
    });
    await txDone(tx);
    return nextPrefs;
  }

  async saveTransaction({ existingId, type, amount, walletId, targetWalletId, categoryId, note, occurredAt }) {
    await this.init();
    const snapshot = await this.loadSnapshot();
    const cat = categoryId ? snapshot.categories.find((c) => c.id === categoryId) : null;
    const trimmedNote = String(note ?? "").trim();

    const validation = FinanceCalculator.validateTransactionInput({
      type,
      amount,
      walletId,
      targetWalletId,
      categoryId,
      categoryType: cat?.type ?? null,
      note: trimmedNote,
    });
    if (!validation.valid) {
      return { ok: false, field: validation.field, message: validation.message };
    }

    const now = Date.now();
    const existing = existingId ? snapshot.allTransactions.find((t) => t.id === existingId) : null;
    const entity = {
      id: existingId || createId("tx"),
      type,
      amount,
      walletId,
      targetWalletId: type === TransactionType.TRANSFER ? targetWalletId : null,
      categoryId: type === TransactionType.TRANSFER ? null : categoryId,
      note: trimmedNote.slice(0, 120),
      occurredAt: Number(occurredAt) || now,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
      deletedAt: null,
    };

    const tx = this.db.transaction(["transactions", "preferences"], "readwrite");
    tx.objectStore("transactions").put(entity);
    updateRecordInTx(tx, "preferences", "user_prefs", (prefs) => ({
      ...DEFAULT_PREFS,
      ...(prefs || {}),
      lastWalletId: walletId,
      id: "user_prefs",
    }));
    await txDone(tx);
    return { ok: true, id: entity.id };
  }

  async softDeleteTransaction(id) {
    await this.init();
    const tx = this.db.transaction(["transactions"], "readwrite");
    updateRecordInTx(tx, "transactions", id, (item) => {
      if (!item) return undefined;
      const now = Date.now();
      return { ...item, deletedAt: now, updatedAt: now };
    });
    await txDone(tx);
  }

  async restoreSoftDeletedTransaction(id) {
    await this.init();
    const tx = this.db.transaction(["transactions"], "readwrite");
    updateRecordInTx(tx, "transactions", id, (item) => {
      if (!item) return undefined;
      return { ...item, deletedAt: null, updatedAt: Date.now() };
    });
    await txDone(tx);
  }

  // --- Schedules ---
  async saveSchedule({
    existingId,
    title,
    category = ScheduleCategory.WORK,
    dateKey,
    startMinute = 540,
    endMinute = 1020,
    location = "",
    note = "",
    amount = null,
    reminderMinutesBefore = 15,
    dynamicIslandEnabled = true,
  }) {
    const trimmed = String(title ?? "").trim();
    if (!trimmed) return { ok: false, message: "Judul jadwal wajib diisi" };
    if (endMinute < startMinute) return { ok: false, message: "Jam selesai harus setelah jam mulai" };

    await this.init();
    const snapshot = await this.loadSnapshot();
    const existing = existingId ? snapshot.schedules.find((s) => s.id === existingId) : null;
    const now = Date.now();
    const safeKey = dateKey || DateFormatter.localDateKey(now);
    const entity = {
      id: existing?.id || createId("sched"),
      title: trimmed.slice(0, 64),
      category,
      dateKey: safeKey,
      dateEpochDay: DateFormatter.dateKeyToEpochDay(safeKey),
      startMinute: Math.min(1439, Math.max(0, startMinute)),
      endMinute: Math.min(1439, Math.max(0, endMinute)),
      location: String(location ?? "").trim().slice(0, 60),
      note: String(note ?? "").trim().slice(0, 140),
      amount: Number.isSafeInteger(amount) && amount > 0 ? amount : null,
      reminderMinutesBefore: Number.isFinite(reminderMinutesBefore) ? reminderMinutesBefore : 15,
      dynamicIslandEnabled: Boolean(dynamicIslandEnabled),
      status: existing?.status || ScheduleStatus.UPCOMING,
      completedAt: existing?.completedAt ?? null,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
    };

    const tx = this.db.transaction(["schedules"], "readwrite");
    tx.objectStore("schedules").put(entity);
    await txDone(tx);
    return { ok: true, schedule: entity };
  }

  async completeSchedule(schedule, { logLinkedTransaction = false } = {}) {
    await this.init();
    const now = Date.now();
    const startMs = ScheduleCalculator.scheduleStartMillis(schedule);
    const status = now > startMs + 5 * 60_000 ? ScheduleStatus.LATE : ScheduleStatus.ON_TIME;
    const updated = { ...schedule, status, completedAt: now, updatedAt: now };

    const tx = this.db.transaction(["schedules"], "readwrite");
    tx.objectStore("schedules").put(updated);
    await txDone(tx);

    if (logLinkedTransaction && schedule.amount > 0) {
      const snap = await this.loadSnapshot();
      const activeWallet = snap.wallets.find((w) => !w.isArchived);
      if (activeWallet) {
        const txType = schedule.category === ScheduleCategory.BILL ? TransactionType.EXPENSE : TransactionType.INCOME;
        const defaultCatId = txType === TransactionType.EXPENSE ? "cat_bills" : "cat_sidejob";
        const cat = snap.categories.find((c) => c.id === defaultCatId) || snap.categories.find((c) => c.type === txType);
        if (cat) {
          await this.saveTransaction({
            existingId: null,
            type: txType,
            amount: schedule.amount,
            walletId: activeWallet.id,
            targetWalletId: null,
            categoryId: cat.id,
            note: `Jadwal: ${schedule.title}`.slice(0, 120),
            occurredAt: now,
          });
        }
      }
    }
    return updated;
  }

  async reopenSchedule(schedule) {
    await this.init();
    const updated = { ...schedule, status: ScheduleStatus.UPCOMING, completedAt: null, updatedAt: Date.now() };
    const tx = this.db.transaction(["schedules"], "readwrite");
    tx.objectStore("schedules").put(updated);
    await txDone(tx);
    return updated;
  }

  async deleteSchedule(id) {
    await this.init();
    const tx = this.db.transaction(["schedules"], "readwrite");
    tx.objectStore("schedules").delete(id);
    await txDone(tx);
  }

  // --- Savings Goals ---
  async saveSavingsGoal({ existingId, title, targetAmount, currentAmount = 0, iconKey = "savings", colorToken = "emerald" }) {
    const trimmed = String(title ?? "").trim();
    if (!trimmed) return { ok: false, message: "Nama target wajib diisi" };
    if (!Number.isSafeInteger(targetAmount) || targetAmount <= 0) {
      return { ok: false, message: "Target dana harus lebih dari Rp 0" };
    }
    await this.init();
    const snap = await this.loadSnapshot();
    const existing = existingId ? snap.savingsGoals.find((g) => g.id === existingId) : null;
    const now = Date.now();
    const tx = this.db.transaction(["savings_goals"], "readwrite");
    tx.objectStore("savings_goals").put({
      id: existing?.id || createId("goal"),
      title: trimmed.slice(0, 40),
      targetAmount,
      currentAmount: Math.max(0, Number(currentAmount) || 0),
      iconKey,
      colorToken,
      deadlineEpochDay: existing?.deadlineEpochDay ?? null,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
    });
    await txDone(tx);
    return { ok: true };
  }

  async topUpSavingsGoal(goalId, deltaAmount) {
    if (!Number.isSafeInteger(deltaAmount) || deltaAmount <= 0) {
      return { ok: false, message: "Nominal tambah harus lebih dari Rp 0" };
    }
    await this.init();
    const tx = this.db.transaction(["savings_goals"], "readwrite");
    updateRecordInTx(tx, "savings_goals", goalId, (goal) => {
      if (!goal) return undefined;
      return {
        ...goal,
        currentAmount: Math.max(0, (goal.currentAmount || 0) + deltaAmount),
        updatedAt: Date.now(),
      };
    });
    await txDone(tx);
    return { ok: true };
  }

  async deleteSavingsGoal(id) {
    await this.init();
    const tx = this.db.transaction(["savings_goals"], "readwrite");
    tx.objectStore("savings_goals").delete(id);
    await txDone(tx);
  }

  async saveWallet({ existingId, name, type, initialBalance, iconKey, colorToken, isArchived = false }) {
    const trimmed = String(name ?? "").trim();
    if (!trimmed) return { ok: false, message: "Nama dompet wajib diisi" };

    await this.init();
    let existing = null;
    if (existingId) {
      const rtx = this.db.transaction(["wallets"], "readonly");
      existing = await reqToPromise(rtx.objectStore("wallets").get(existingId));
    }
    const tx = this.db.transaction(["wallets"], "readwrite");
    const now = Date.now();

    tx.objectStore("wallets").put({
      id: existingId || createId("wallet"),
      name: trimmed.slice(0, 30),
      type,
      initialBalance: Number.isSafeInteger(initialBalance) ? initialBalance : 0,
      iconKey,
      colorToken,
      isArchived: existing ? existing.isArchived : isArchived,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
    });
    await txDone(tx);
    return { ok: true };
  }

  async toggleWalletArchived(wallet) {
    await this.init();
    const tx = this.db.transaction(["wallets"], "readwrite");
    tx.objectStore("wallets").put({
      ...wallet,
      isArchived: !wallet.isArchived,
      updatedAt: Date.now(),
    });
    await txDone(tx);
  }

  async saveCustomCategory({ name, type, iconKey, colorToken }) {
    const trimmed = String(name ?? "").trim();
    if (!trimmed) return { ok: false, message: "Nama kategori wajib diisi" };
    if (type !== TransactionType.EXPENSE && type !== TransactionType.INCOME) {
      return { ok: false, message: "Tipe kategori tidak valid" };
    }

    await this.init();
    const tx = this.db.transaction(["categories"], "readwrite");
    tx.objectStore("categories").put({
      id: createId("cat"),
      name: trimmed.slice(0, 28),
      type,
      iconKey,
      colorToken,
      sortOrder: 99,
      isDefault: false,
    });
    await txDone(tx);
    return { ok: true };
  }

  async deleteCustomCategory(category) {
    if (category.isDefault) {
      return { ok: false, message: "Kategori bawaan tidak bisa dihapus" };
    }
    await this.init();
    const snapshot = await this.loadSnapshot();
    const used = snapshot.transactions.some((t) => t.categoryId === category.id);
    if (used) {
      return { ok: false, message: "Kategori masih dipakai transaksi" };
    }
    const tx = this.db.transaction(["categories"], "readwrite");
    tx.objectStore("categories").delete(category.id);
    await txDone(tx);
    return { ok: true };
  }

  async saveBudget({ categoryId, monthKey, limitAmount }) {
    if (!Number.isSafeInteger(limitAmount) || limitAmount <= 0) {
      return { ok: false, message: "Batas anggaran harus lebih dari Rp 0" };
    }
    await this.init();
    const snapshot = await this.loadSnapshot();
    const existing = snapshot.budgets.find((b) => b.categoryId === categoryId && b.monthKey === monthKey);
    const now = Date.now();

    const tx = this.db.transaction(["budgets"], "readwrite");
    tx.objectStore("budgets").put({
      id: existing?.id ?? createId("budget"),
      categoryId,
      monthKey,
      limitAmount,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
    });
    await txDone(tx);
    return { ok: true };
  }

  async deleteBudget(budgetId) {
    await this.init();
    const tx = this.db.transaction(["budgets"], "readwrite");
    tx.objectStore("budgets").delete(budgetId);
    await txDone(tx);
  }

  async saveQuickPreset({ existingId = null, title, type = TransactionType.EXPENSE, amount, categoryId, walletId, note }) {
    const trimmed = String(title ?? "").trim();
    if (!trimmed || !Number.isSafeInteger(amount) || amount <= 0) {
      return { ok: false, message: "Judul dan nominal preset wajib valid" };
    }
    await this.init();
    const snapshot = await this.loadSnapshot();
    const existing = existingId ? snapshot.quickPresets.find((p) => p.id === existingId) : null;
    const safeType = type === TransactionType.INCOME ? TransactionType.INCOME : TransactionType.EXPENSE;
    const tx = this.db.transaction(["quick_presets"], "readwrite");
    tx.objectStore("quick_presets").put({
      id: existing?.id || createId("preset"),
      title: trimmed.slice(0, 24),
      type: safeType,
      amount,
      categoryId,
      walletId,
      note: String(note ?? trimmed).trim().slice(0, 120),
      sortOrder: existing?.sortOrder ?? (snapshot.quickPresets.length + 1),
    });
    await txDone(tx);
    return { ok: true, isEdit: Boolean(existing) };
  }

  async instantLogQuickPreset(preset) {
    if (!preset) return { ok: false, message: "Template tidak ditemukan" };
    await this.init();
    const snapshot = await this.loadSnapshot();
    const walletExists = snapshot.wallets.some((w) => !w.isArchived && w.id === preset.walletId);
    const walletId = walletExists ? preset.walletId : (snapshot.wallets.find((w) => !w.isArchived)?.id || "");
    const safeType = preset.type === TransactionType.INCOME ? TransactionType.INCOME : TransactionType.EXPENSE;
    const catExists = snapshot.categories.some((c) => c.id === preset.categoryId && c.type === safeType);
    const categoryId = catExists ? preset.categoryId : (snapshot.categories.find((c) => c.type === safeType)?.id || "");
    return this.saveTransaction({
      existingId: null,
      type: safeType,
      amount: preset.amount,
      walletId,
      targetWalletId: null,
      categoryId,
      note: preset.note || preset.title,
      occurredAt: Date.now(),
    });
  }

  async deleteQuickPreset(id) {
    await this.init();
    const tx = this.db.transaction(["quick_presets"], "readwrite");
    tx.objectStore("quick_presets").delete(id);
    await txDone(tx);
  }

  async replaceAllWithBackup(validated) {
    await this.init();
    const dataStores = ["wallets", "categories", "transactions", "budgets", "quick_presets", "schedules", "savings_goals"];
    const tx = this.db.transaction(dataStores, "readwrite");

    for (const s of dataStores) {
      tx.objectStore(s).clear();
    }
    for (const w of validated.wallets) tx.objectStore("wallets").put(w);
    for (const c of validated.categories) tx.objectStore("categories").put(c);
    for (const t of validated.transactions) tx.objectStore("transactions").put(t);
    for (const b of validated.budgets) tx.objectStore("budgets").put(b);
    for (const p of validated.quickPresets) tx.objectStore("quick_presets").put(p);
    for (const s of validated.schedules || []) tx.objectStore("schedules").put(s);
    for (const g of validated.savingsGoals || []) tx.objectStore("savings_goals").put(g);

    await txDone(tx);
  }

  async buildExportJson() {
    const snap = await this.loadSnapshot();
    return BackupService.encodeBackupJson({
      wallets: snap.wallets,
      categories: snap.categories,
      transactions: snap.allTransactions,
      budgets: snap.budgets,
      quickPresets: snap.quickPresets,
      schedules: snap.schedules,
      savingsGoals: snap.savingsGoals,
    });
  }

  async buildExportCsv() {
    const snap = await this.loadSnapshot();
    const walletsById = new Map(snap.wallets.map((w) => [w.id, w]));
    const catsById = new Map(snap.categories.map((c) => [c.id, c]));
    return BackupService.exportTransactionsCsv(snap.transactions, walletsById, catsById);
  }

  async setPaydayStartDay(day) {
    return this.updatePreferences({ paydayStartDay: PaydayCycle.clampPaydayStartDay(day) });
  }
}
