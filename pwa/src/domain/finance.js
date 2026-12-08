// Pure domain logic, formatters, payday cycle math, and backup/export validation
// Kept dependency-free so it runs identically in browsers and Node.js unit tests.

export const TransactionType = Object.freeze({
  EXPENSE: "EXPENSE",
  INCOME: "INCOME",
  TRANSFER: "TRANSFER",
});

export const WalletType = Object.freeze({
  CASH: "CASH",
  BANK: "BANK",
  EWALLET: "EWALLET",
});

export const BudgetAlertLevel = Object.freeze({
  SAFE: "SAFE",
  WARNING: "WARNING",
  EXCEEDED: "EXCEEDED",
});

export const ThemeMode = Object.freeze({
  SYSTEM: "SYSTEM",
  LIGHT: "LIGHT",
  DARK: "DARK",
});

export const MAX_AMOUNT = 999_999_999_999;
const MAX_JSON_BYTES = 10 * 1024 * 1024;

const FULL_MONTHS_ID = [
  "Januari", "Februari", "Maret", "April", "Mei", "Juni",
  "Juli", "Agustus", "September", "Oktober", "November", "Desember",
];

const SHORT_MONTHS_ID = [
  "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
  "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
];

const WEEKDAYS_ID = [
  "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu",
];

const SHORT_WEEKDAYS_ID = [
  "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab",
];

export const DefaultSeedData = {
  wallets(now = Date.now()) {
    return [
      {
        id: "wallet_cash",
        name: "Tunai",
        type: WalletType.CASH,
        initialBalance: 0,
        colorToken: "emerald",
        iconKey: "wallet",
        isArchived: false,
        createdAt: now,
        updatedAt: now,
      },
      {
        id: "wallet_bank",
        name: "Rekening Bank",
        type: WalletType.BANK,
        initialBalance: 0,
        colorToken: "navy",
        iconKey: "bank",
        isArchived: false,
        createdAt: now + 1,
        updatedAt: now + 1,
      },
      {
        id: "wallet_ewallet",
        name: "E-Wallet",
        type: WalletType.EWALLET,
        initialBalance: 0,
        colorToken: "amber",
        iconKey: "ewallet",
        isArchived: false,
        createdAt: now + 2,
        updatedAt: now + 2,
      },
    ];
  },

  categories() {
    return [
      { id: "cat_food", name: "Makan & Minum", type: TransactionType.EXPENSE, iconKey: "food", colorToken: "amber", sortOrder: 1, isDefault: true },
      { id: "cat_transport", name: "Transportasi", type: TransactionType.EXPENSE, iconKey: "transport", colorToken: "blue", sortOrder: 2, isDefault: true },
      { id: "cat_shopping", name: "Belanja", type: TransactionType.EXPENSE, iconKey: "shopping", colorToken: "rose", sortOrder: 3, isDefault: true },
      { id: "cat_bills", name: "Tagihan & Utilitas", type: TransactionType.EXPENSE, iconKey: "bill", colorToken: "slate", sortOrder: 4, isDefault: true },
      { id: "cat_health", name: "Kesehatan", type: TransactionType.EXPENSE, iconKey: "health", colorToken: "emerald", sortOrder: 5, isDefault: true },
      { id: "cat_fun", name: "Hiburan", type: TransactionType.EXPENSE, iconKey: "fun", colorToken: "teal", sortOrder: 6, isDefault: true },
      { id: "cat_exp_other", name: "Lainnya", type: TransactionType.EXPENSE, iconKey: "other", colorToken: "slate", sortOrder: 7, isDefault: true },
      { id: "cat_salary", name: "Gaji", type: TransactionType.INCOME, iconKey: "salary", colorToken: "emerald", sortOrder: 1, isDefault: true },
      { id: "cat_sidejob", name: "Usaha / Sampingan", type: TransactionType.INCOME, iconKey: "sidejob", colorToken: "blue", sortOrder: 2, isDefault: true },
      { id: "cat_gift", name: "Bonus / Hadiah", type: TransactionType.INCOME, iconKey: "gift", colorToken: "amber", sortOrder: 3, isDefault: true },
      { id: "cat_inc_other", name: "Lainnya", type: TransactionType.INCOME, iconKey: "other", colorToken: "slate", sortOrder: 4, isDefault: true },
    ];
  },

  quickPresets() {
    return [
      {
        id: "preset_coffee",
        title: "Kopi",
        type: TransactionType.EXPENSE,
        amount: 18_000,
        categoryId: "cat_food",
        walletId: "wallet_ewallet",
        note: "Kopi harian",
        sortOrder: 1,
      },
      {
        id: "preset_lunch",
        title: "Makan Siang",
        type: TransactionType.EXPENSE,
        amount: 25_000,
        categoryId: "cat_food",
        walletId: "wallet_cash",
        note: "Makan siang",
        sortOrder: 2,
      },
      {
        id: "preset_parking",
        title: "Parkir",
        type: TransactionType.EXPENSE,
        amount: 5_000,
        categoryId: "cat_transport",
        walletId: "wallet_cash",
        note: "Parkir",
        sortOrder: 3,
      },
    ];
  },
};

export const MoneyFormatter = {
  formatThousands(value) {
    const absInt = Math.trunc(Math.abs(value));
    const raw = String(absInt);
    if (raw.length <= 3) return raw;
    let out = "";
    let count = 0;
    for (let i = raw.length - 1; i >= 0; i--) {
      out = raw[i] + out;
      count++;
      if (count === 3 && i > 0) {
        out = "." + out;
        count = 0;
      }
    }
    return out;
  },

  formatRupiah(amount, showMask = false) {
    if (showMask) return "Rp ••••••";
    const num = Number(amount) || 0;
    const digits = this.formatThousands(num);
    return num < 0 ? `-Rp ${digits}` : `Rp ${digits}`;
  },

  formatSignedRupiah(amount, type, showMask = false) {
    if (showMask) {
      if (type === TransactionType.INCOME) return "+Rp ••••••";
      if (type === TransactionType.EXPENSE) return "-Rp ••••••";
      return "Rp ••••••";
    }
    const digits = this.formatThousands(amount);
    if (type === TransactionType.INCOME) return `+Rp ${digits}`;
    if (type === TransactionType.EXPENSE) return `-Rp ${digits}`;
    return `Rp ${digits}`;
  },

  parsePositiveRupiahInput(rawInput) {
    const digitsOnly = String(rawInput ?? "").replace(/\D+/g, "");
    if (!digitsOnly) return null;
    const parsed = Number(digitsOnly);
    if (!Number.isSafeInteger(parsed) || parsed <= 0 || parsed > MAX_AMOUNT) {
      return null;
    }
    return parsed;
  },

  parseNonNegativeRupiahInput(rawInput) {
    const digitsOnly = String(rawInput ?? "").replace(/\D+/g, "");
    if (!digitsOnly) return 0;
    const parsed = Number(digitsOnly);
    if (!Number.isSafeInteger(parsed) || parsed < 0 || parsed > MAX_AMOUNT) {
      return null;
    }
    return parsed;
  },

  sanitizeDigits(rawInput) {
    const digits = String(rawInput ?? "").replace(/\D+/g, "").replace(/^0+/, "");
    return digits ? digits.slice(0, 12) : "";
  },
};

export const DateFormatter = {
  pad2(n) {
    return String(n).padStart(2, "0");
  },

  localDateKey(ms) {
    const d = new Date(ms);
    return `${d.getFullYear()}-${this.pad2(d.getMonth() + 1)}-${this.pad2(d.getDate())}`;
  },

  formatDayHeader(ms, nowMs = Date.now()) {
    const d = new Date(ms);
    const key = this.localDateKey(ms);
    const todayKey = this.localDateKey(nowMs);
    const yesterday = new Date(nowMs);
    yesterday.setDate(yesterday.getDate() - 1);
    const yesterdayKey = this.localDateKey(yesterday.getTime());

    if (key === todayKey) return "Hari Ini";
    if (key === yesterdayKey) return "Kemarin";
    return `${WEEKDAYS_ID[d.getDay()]}, ${d.getDate()} ${SHORT_MONTHS_ID[d.getMonth()]} ${d.getFullYear()}`;
  },

  formatShortDate(ms) {
    const d = new Date(ms);
    return `${SHORT_WEEKDAYS_ID[d.getDay()]}, ${d.getDate()} ${SHORT_MONTHS_ID[d.getMonth()]} ${d.getFullYear()}`;
  },

  formatTime(ms) {
    const d = new Date(ms);
    return `${this.pad2(d.getHours())}:${this.pad2(d.getMinutes())}`;
  },

  formatCsvDateTime(ms) {
    const d = new Date(ms);
    return `${d.getFullYear()}-${this.pad2(d.getMonth() + 1)}-${this.pad2(d.getDate())} ${this.pad2(d.getHours())}:${this.pad2(d.getMinutes())}`;
  },

  toDateInputValue(ms) {
    return this.localDateKey(ms);
  },

  fromDateInputPreservingTime(dateStr, originalMs) {
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr);
    if (!match) return originalMs;
    const orig = new Date(originalMs);
    const next = new Date(
      Number(match[1]),
      Number(match[2]) - 1,
      Number(match[3]),
      orig.getHours(),
      orig.getMinutes(),
      orig.getSeconds(),
      orig.getMilliseconds()
    );
    return next.getTime();
  },
};

export const PaydayCycle = {
  clampPaydayStartDay(day) {
    const n = Math.trunc(Number(day) || 1);
    return Math.min(28, Math.max(1, n));
  },

  calculateCycle(referenceMillis, paydayStartDay = 1, cycleOffset = 0) {
    const safeDay = this.clampPaydayStartDay(paydayStartDay);
    const ref = new Date(referenceMillis);
    let baseYear = ref.getFullYear();
    let baseMonthIdx = ref.getMonth();

    if (safeDay !== 1 && ref.getDate() >= safeDay) {
      baseMonthIdx += 1;
    }

    const anchor = new Date(baseYear, baseMonthIdx + cycleOffset, 1, 0, 0, 0, 0);
    const anchorYear = anchor.getFullYear();
    const anchorMonthIdx = anchor.getMonth();

    const startDate = safeDay === 1
      ? new Date(anchorYear, anchorMonthIdx, 1, 0, 0, 0, 0)
      : new Date(anchorYear, anchorMonthIdx - 1, safeDay, 0, 0, 0, 0);

    const endExclusiveDate = safeDay === 1
      ? new Date(anchorYear, anchorMonthIdx + 1, 1, 0, 0, 0, 0)
      : new Date(anchorYear, anchorMonthIdx, safeDay, 0, 0, 0, 0);

    const endInclusiveDate = new Date(
      endExclusiveDate.getFullYear(),
      endExclusiveDate.getMonth(),
      endExclusiveDate.getDate() - 1,
      0, 0, 0, 0
    );

    const monthKey = `${anchorYear}-${DateFormatter.pad2(anchorMonthIdx + 1)}`;

    let label;
    if (safeDay === 1) {
      label = `${FULL_MONTHS_ID[anchorMonthIdx]} ${anchorYear}`;
    } else if (startDate.getFullYear() === endInclusiveDate.getFullYear()) {
      label = `${startDate.getDate()} ${SHORT_MONTHS_ID[startDate.getMonth()]} - ${endInclusiveDate.getDate()} ${SHORT_MONTHS_ID[endInclusiveDate.getMonth()]} ${endInclusiveDate.getFullYear()}`;
    } else {
      label = `${startDate.getDate()} ${SHORT_MONTHS_ID[startDate.getMonth()]} ${startDate.getFullYear()} - ${endInclusiveDate.getDate()} ${SHORT_MONTHS_ID[endInclusiveDate.getMonth()]} ${endInclusiveDate.getFullYear()}`;
    }

    return {
      startMillis: startDate.getTime(),
      endExclusiveMillis: endExclusiveDate.getTime(),
      monthKey,
      label,
      startDateKey: DateFormatter.localDateKey(startDate.getTime()),
      endInclusiveDateKey: DateFormatter.localDateKey(endInclusiveDate.getTime()),
    };
  },
};

export const FinanceCalculator = {
  validateTransactionInput({ type, amount, walletId, targetWalletId, categoryId, categoryType, note }) {
    if (!Number.isSafeInteger(amount) || amount <= 0 || amount > MAX_AMOUNT) {
      return { valid: false, field: "amount", message: "Nominal harus lebih dari Rp 0" };
    }
    if (!walletId || !String(walletId).trim()) {
      return { valid: false, field: "wallet", message: "Pilih dompet terlebih dahulu" };
    }
    if (type === TransactionType.TRANSFER) {
      if (!targetWalletId || !String(targetWalletId).trim()) {
        return { valid: false, field: "targetWallet", message: "Pilih dompet tujuan transfer" };
      }
      if (targetWalletId === walletId) {
        return { valid: false, field: "targetWallet", message: "Dompet tujuan harus berbeda dari dompet asal" };
      }
    } else {
      if (!categoryId || !String(categoryId).trim()) {
        return { valid: false, field: "category", message: "Pilih kategori transaksi" };
      }
      if (categoryType && categoryType !== type) {
        return { valid: false, field: "category", message: "Kategori tidak cocok dengan tipe transaksi" };
      }
    }
    if ((note ?? "").length > 120) {
      return { valid: false, field: "note", message: "Catatan maksimal 120 karakter" };
    }
    return { valid: true };
  },

  computeWalletBalances(wallets, transactions) {
    const deltaByWallet = new Map();
    for (const tx of transactions) {
      if (tx.deletedAt != null) continue;
      if (tx.type === TransactionType.INCOME) {
        deltaByWallet.set(tx.walletId, (deltaByWallet.get(tx.walletId) ?? 0) + tx.amount);
      } else if (tx.type === TransactionType.EXPENSE) {
        deltaByWallet.set(tx.walletId, (deltaByWallet.get(tx.walletId) ?? 0) - tx.amount);
      } else if (tx.type === TransactionType.TRANSFER) {
        deltaByWallet.set(tx.walletId, (deltaByWallet.get(tx.walletId) ?? 0) - tx.amount);
        if (tx.targetWalletId) {
          deltaByWallet.set(tx.targetWalletId, (deltaByWallet.get(tx.targetWalletId) ?? 0) + tx.amount);
        }
      }
    }
    return wallets.map((wallet) => ({
      wallet,
      currentBalance: (wallet.initialBalance ?? 0) + (deltaByWallet.get(wallet.id) ?? 0),
    }));
  },

  computeCycleSummary(walletsWithBalance, transactions, cycle) {
    const totalBalance = walletsWithBalance
      .filter((item) => !item.wallet.isArchived)
      .reduce((sum, item) => sum + item.currentBalance, 0);

    let cycleIncome = 0;
    let cycleExpense = 0;
    for (const tx of transactions) {
      if (tx.deletedAt != null) continue;
      if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue;
      if (tx.type === TransactionType.INCOME) cycleIncome += tx.amount;
      else if (tx.type === TransactionType.EXPENSE) cycleExpense += tx.amount;
    }

    return {
      totalBalance,
      cycleIncome,
      cycleExpense,
      netCashflow: cycleIncome - cycleExpense,
    };
  },

  computeExpenseBreakdown(transactions, categoriesById, cycle, maxPrimarySlices = 5) {
    const totals = new Map();
    let grandTotal = 0;

    for (const tx of transactions) {
      if (tx.deletedAt != null || tx.type !== TransactionType.EXPENSE) continue;
      if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue;
      if (!tx.categoryId) continue;
      totals.set(tx.categoryId, (totals.get(tx.categoryId) ?? 0) + tx.amount);
      grandTotal += tx.amount;
    }

    if (grandTotal <= 0 || totals.size === 0) return [];

    const sorted = Array.from(totals.entries()).sort((a, b) => b[1] - a[1]);
    const topEntries = sorted.slice(0, maxPrimarySlices);
    const overflowEntries = sorted.slice(maxPrimarySlices);

    const result = topEntries.map(([catId, amount]) => {
      const cat = categoriesById.get(catId);
      const pct = Math.max(1, Math.round((amount / grandTotal) * 100));
      return {
        categoryId: catId,
        name: cat?.name ?? "Lainnya",
        iconKey: cat?.iconKey ?? "other",
        colorToken: cat?.colorToken ?? "slate",
        totalAmount: amount,
        percentage: pct,
      };
    });

    if (overflowEntries.length > 0) {
      const overflowSum = overflowEntries.reduce((acc, [, amt]) => acc + amt, 0);
      const pct = Math.max(1, Math.round((overflowSum / grandTotal) * 100));
      result.push({
        categoryId: "__overflow__",
        name: "Kategori Lainnya",
        iconKey: "other",
        colorToken: "slate",
        totalAmount: overflowSum,
        percentage: pct,
      });
    }

    return result;
  },

  computeBudgetProgress(budgets, categoriesById, transactions, cycle) {
    const activeBudgets = budgets.filter((b) => b.monthKey === cycle.monthKey);
    if (activeBudgets.length === 0) return [];

    const spentByCategory = new Map();
    for (const tx of transactions) {
      if (tx.deletedAt != null || tx.type !== TransactionType.EXPENSE) continue;
      if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue;
      if (!tx.categoryId) continue;
      spentByCategory.set(tx.categoryId, (spentByCategory.get(tx.categoryId) ?? 0) + tx.amount);
    }

    return activeBudgets
      .map((budget) => {
        const category = categoriesById.get(budget.categoryId);
        if (!category) return null;
        const spent = spentByCategory.get(budget.categoryId) ?? 0;
        const pct = budget.limitAmount > 0 ? Math.round((spent / budget.limitAmount) * 100) : 0;
        const alertLevel =
          pct >= 100
            ? BudgetAlertLevel.EXCEEDED
            : pct >= 80
              ? BudgetAlertLevel.WARNING
              : BudgetAlertLevel.SAFE;
        return {
          budget,
          category,
          spentAmount: spent,
          remainingAmount: budget.limitAmount - spent,
          percentage: pct,
          alertLevel,
        };
      })
      .filter(Boolean)
      .sort((a, b) => b.percentage - a.percentage);
  },
};

export const BackupService = {
  encodeBackupJson({ wallets, categories, transactions, budgets, quickPresets = [], exportedAt = Date.now() }) {
    const payload = {
      schemaVersion: 1,
      exportedAt,
      wallets: wallets.map((w) => ({
        id: w.id,
        name: w.name,
        type: w.type,
        initialBalance: w.initialBalance,
        colorToken: w.colorToken,
        iconKey: w.iconKey,
        isArchived: Boolean(w.isArchived),
        createdAt: w.createdAt,
        updatedAt: w.updatedAt,
      })),
      categories: categories.map((c) => ({
        id: c.id,
        name: c.name,
        type: c.type,
        iconKey: c.iconKey,
        colorToken: c.colorToken,
        sortOrder: c.sortOrder,
        isDefault: Boolean(c.isDefault),
      })),
      transactions: transactions.map((t) => ({
        id: t.id,
        type: t.type,
        amount: t.amount,
        walletId: t.walletId,
        targetWalletId: t.targetWalletId ?? null,
        categoryId: t.categoryId ?? null,
        note: t.note ?? "",
        occurredAt: t.occurredAt,
        createdAt: t.createdAt,
        updatedAt: t.updatedAt,
        deletedAt: t.deletedAt ?? null,
      })),
      budgets: budgets.map((b) => ({
        id: b.id,
        categoryId: b.categoryId,
        monthKey: b.monthKey,
        limitAmount: b.limitAmount,
        createdAt: b.createdAt,
        updatedAt: b.updatedAt,
      })),
      quickPresets: quickPresets.map((p) => ({
        id: p.id,
        title: p.title,
        type: p.type,
        amount: p.amount,
        categoryId: p.categoryId,
        walletId: p.walletId,
        note: p.note ?? "",
        sortOrder: p.sortOrder ?? 0,
      })),
    };
    return JSON.stringify(payload, null, 2);
  },

  parseAndValidateBackupJson(rawJson) {
    try {
      const byteLength = new TextEncoder().encode(rawJson).length;
      if (byteLength > MAX_JSON_BYTES) {
        return { ok: false, error: "Ukuran file backup terlalu besar (maks 10 MB)" };
      }

      const payload = JSON.parse(rawJson);
      if (!payload || typeof payload !== "object") {
        return { ok: false, error: "Format file JSON tidak valid" };
      }
      if (payload.schemaVersion !== 1) {
        return { ok: false, error: `Versi skema backup tidak didukung: ${payload.schemaVersion}` };
      }
      if (!Array.isArray(payload.wallets) || payload.wallets.length === 0) {
        return { ok: false, error: "Backup tidak memiliki data dompet" };
      }
      if (!Array.isArray(payload.categories) || payload.categories.length === 0) {
        return { ok: false, error: "Backup tidak memiliki data kategori" };
      }

      const validWalletTypes = new Set(Object.values(WalletType));
      const validTxTypes = new Set(Object.values(TransactionType));

      const walletIds = new Set();
      const wallets = [];
      for (const w of payload.wallets) {
        if (!w || !String(w.id ?? "").trim() || !String(w.name ?? "").trim()) {
          return { ok: false, error: "Data dompet tidak valid" };
        }
        if (!validWalletTypes.has(w.type)) {
          return { ok: false, error: `Tipe dompet tidak valid: ${w.type}` };
        }
        if (!Number.isSafeInteger(w.initialBalance)) {
          return { ok: false, error: "Saldo awal dompet harus bilangan bulat" };
        }
        if (walletIds.has(w.id)) {
          return { ok: false, error: "Duplikasi ID dompet terdeteksi" };
        }
        walletIds.add(w.id);
        wallets.push({
          id: w.id,
          name: w.name,
          type: w.type,
          initialBalance: w.initialBalance,
          colorToken: w.colorToken || "emerald",
          iconKey: w.iconKey || "wallet",
          isArchived: Boolean(w.isArchived),
          createdAt: Number(w.createdAt) || Date.now(),
          updatedAt: Number(w.updatedAt) || Date.now(),
        });
      }

      const categoryIds = new Set();
      const categories = [];
      for (const c of payload.categories) {
        if (!c || !String(c.id ?? "").trim() || !String(c.name ?? "").trim()) {
          return { ok: false, error: "Data kategori tidak valid" };
        }
        if (c.type !== TransactionType.INCOME && c.type !== TransactionType.EXPENSE) {
          return { ok: false, error: "Tipe kategori tidak valid" };
        }
        if (categoryIds.has(c.id)) {
          return { ok: false, error: "Duplikasi ID kategori terdeteksi" };
        }
        categoryIds.add(c.id);
        categories.push({
          id: c.id,
          name: c.name,
          type: c.type,
          iconKey: c.iconKey || "other",
          colorToken: c.colorToken || "slate",
          sortOrder: Number.isFinite(c.sortOrder) ? c.sortOrder : 99,
          isDefault: Boolean(c.isDefault),
        });
      }

      const rawTransactions = Array.isArray(payload.transactions) ? payload.transactions : [];
      const transactions = [];
      for (const t of rawTransactions) {
        if (!t || !String(t.id ?? "").trim()) {
          return { ok: false, error: "ID transaksi kosong" };
        }
        if (!Number.isSafeInteger(t.amount) || t.amount <= 0) {
          return { ok: false, error: "Nominal transaksi harus lebih dari 0" };
        }
        if (!validTxTypes.has(t.type)) {
          return { ok: false, error: `Tipe transaksi tidak valid: ${t.type}` };
        }
        if (!walletIds.has(t.walletId)) {
          return { ok: false, error: "Referensi dompet tidak ditemukan pada transaksi" };
        }
        if (t.type === TransactionType.TRANSFER) {
          if (!t.targetWalletId || !walletIds.has(t.targetWalletId) || t.targetWalletId === t.walletId) {
            return { ok: false, error: "Dompet tujuan transfer tidak valid" };
          }
        } else if (!t.categoryId || !categoryIds.has(t.categoryId)) {
          return { ok: false, error: "Referensi kategori tidak ditemukan pada transaksi" };
        }
        transactions.push({
          id: t.id,
          type: t.type,
          amount: t.amount,
          walletId: t.walletId,
          targetWalletId: t.type === TransactionType.TRANSFER ? t.targetWalletId : null,
          categoryId: t.type === TransactionType.TRANSFER ? null : t.categoryId,
          note: String(t.note ?? "").slice(0, 120),
          occurredAt: Number(t.occurredAt) || Date.now(),
          createdAt: Number(t.createdAt) || Date.now(),
          updatedAt: Number(t.updatedAt) || Date.now(),
          deletedAt: t.deletedAt ?? null,
        });
      }

      const rawBudgets = Array.isArray(payload.budgets) ? payload.budgets : [];
      const budgets = [];
      for (const b of rawBudgets) {
        if (!b || !String(b.id ?? "").trim() || !Number.isSafeInteger(b.limitAmount) || b.limitAmount <= 0) {
          return { ok: false, error: "Data anggaran tidak valid" };
        }
        if (!categoryIds.has(b.categoryId)) {
          return { ok: false, error: "Referensi kategori anggaran tidak ditemukan" };
        }
        if (!/^\d{4}-\d{2}$/.test(String(b.monthKey ?? ""))) {
          return { ok: false, error: "Format bulan anggaran tidak valid" };
        }
        budgets.push({
          id: b.id,
          categoryId: b.categoryId,
          monthKey: b.monthKey,
          limitAmount: b.limitAmount,
          createdAt: Number(b.createdAt) || Date.now(),
          updatedAt: Number(b.updatedAt) || Date.now(),
        });
      }

      const rawPresets = Array.isArray(payload.quickPresets) ? payload.quickPresets : [];
      const quickPresets = [];
      for (const p of rawPresets) {
        if (!p || !String(p.id ?? "").trim() || !String(p.title ?? "").trim()) continue;
        if (!Number.isSafeInteger(p.amount) || p.amount <= 0) continue;
        if (!categoryIds.has(p.categoryId) || !walletIds.has(p.walletId)) continue;
        if (p.type !== TransactionType.EXPENSE && p.type !== TransactionType.INCOME) continue;
        quickPresets.push({
          id: p.id,
          title: p.title,
          type: p.type,
          amount: p.amount,
          categoryId: p.categoryId,
          walletId: p.walletId,
          note: String(p.note ?? "").slice(0, 120),
          sortOrder: Number.isFinite(p.sortOrder) ? p.sortOrder : 0,
        });
      }

      return {
        ok: true,
        data: { wallets, categories, transactions, budgets, quickPresets },
      };
    } catch (err) {
      return { ok: false, error: err?.message || "Gagal membaca file JSON backup" };
    }
  },

  escapeCsvCell(raw) {
    const cleaned = String(raw ?? "").replace(/\r\n/g, " ").replace(/\n/g, " ");
    const safe =
      cleaned.length > 0 && ["=", "+", "-", "@"].includes(cleaned[0])
        ? `'${cleaned}`
        : cleaned;
    if (safe.includes(",") || safe.includes('"')) {
      return `"${safe.replace(/"/g, '""')}"`;
    }
    return safe;
  },

  exportTransactionsCsv(transactions, walletsById, categoriesById) {
    const lines = ["Tanggal,Tipe,Nominal,Dompet,Dompet Tujuan,Kategori,Catatan"];
    const sorted = transactions
      .filter((tx) => tx.deletedAt == null)
      .slice()
      .sort((a, b) => b.occurredAt - a.occurredAt);

    for (const tx of sorted) {
      const dateText = DateFormatter.formatCsvDateTime(tx.occurredAt);
      const walletName = walletsById.get(tx.walletId)?.name ?? "-";
      const targetName = tx.targetWalletId ? (walletsById.get(tx.targetWalletId)?.name ?? "-") : "-";
      const categoryName =
        tx.type === TransactionType.TRANSFER
          ? "Transfer"
          : (tx.categoryId ? (categoriesById.get(tx.categoryId)?.name ?? "Lainnya") : "Lainnya");
      const cells = [
        dateText,
        tx.type,
        String(tx.amount),
        walletName,
        targetName,
        categoryName,
        tx.note ?? "",
      ].map((c) => this.escapeCsvCell(c));
      lines.push(cells.join(","));
    }
    return lines.join("\n") + "\n";
  },
};

export function createId(prefix = "id") {
  if (typeof globalThis.crypto?.randomUUID === "function") {
    return globalThis.crypto.randomUUID();
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
}

export async function hashPin(pin) {
  const salted = `sakuku-local-pin-v1:${pin}`;
  if (globalThis.crypto?.subtle) {
    const buf = await globalThis.crypto.subtle.digest("SHA-256", new TextEncoder().encode(salted));
    return Array.from(new Uint8Array(buf))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  }
  // Fallback deterministic FNV-1a mix for non-HTTPS local LAN preview
  let h1 = 0x811c9dc5;
  let h2 = 0x9e3779b9;
  for (let i = 0; i < salted.length; i++) {
    const c = salted.charCodeAt(i);
    h1 = Math.imul(h1 ^ c, 0x01000193);
    h2 = Math.imul(h2 ^ (c + i), 0x85ebca6b);
  }
  return `${(h1 >>> 0).toString(16).padStart(8, "0")}${(h2 >>> 0).toString(16).padStart(8, "0")}`;
}
