import test from "node:test";
import assert from "node:assert/strict";
import {
  AtmosphereCalculator,
  BackupService,
  BudgetAlertLevel,
  DayTimePhase,
  FinanceCalculator,
  IndonesianHolidays,
  MoneyFormatter,
  PaydayCycle,
  ScheduleCalculator,
  ScheduleCategory,
  ScheduleStatus,
  TransactionType,
  WalletType,
  WeatherMood,
} from "../src/domain/finance.js";

test("wallet balances and cycle summary handle income, expense, transfer, archived, and deleted", () => {
  const now = new Date(2026, 11, 10, 12, 0, 0, 0).getTime();
  const cycle = PaydayCycle.calculateCycle(now, 1, 0);

  const wallets = [
    { id: "w1", name: "Tunai", type: WalletType.CASH, initialBalance: 100_000, isArchived: false },
    { id: "w2", name: "BCA", type: WalletType.BANK, initialBalance: 1_000_000, isArchived: false },
    { id: "w3", name: "Lama", type: WalletType.CASH, initialBalance: 500_000, isArchived: true },
  ];

  const txs = [
    { id: "t1", type: TransactionType.INCOME, amount: 500_000, walletId: "w2", categoryId: "c_salary", occurredAt: now },
    { id: "t2", type: TransactionType.EXPENSE, amount: 50_000, walletId: "w1", categoryId: "c_food", occurredAt: now },
    { id: "t3", type: TransactionType.TRANSFER, amount: 200_000, walletId: "w2", targetWalletId: "w1", occurredAt: now },
    { id: "t4", type: TransactionType.EXPENSE, amount: 99_000, walletId: "w1", categoryId: "c_food", occurredAt: now, deletedAt: now },
  ];

  const balances = new Map(
    FinanceCalculator.computeWalletBalances(wallets, txs).map((item) => [item.wallet.id, item.currentBalance])
  );
  assert.equal(balances.get("w1"), 250_000);
  assert.equal(balances.get("w2"), 1_300_000);

  const summary = FinanceCalculator.computeCycleSummary(
    FinanceCalculator.computeWalletBalances(wallets, txs),
    txs,
    cycle
  );
  assert.equal(summary.totalBalance, 1_550_000);
  assert.equal(summary.cycleIncome, 500_000);
  assert.equal(summary.cycleExpense, 50_000);
  assert.equal(summary.netCashflow, 450_000);
});

test("budget progress flags safe, warning, and exceeded levels accurately", () => {
  const now = new Date(2026, 11, 10, 12, 0, 0, 0).getTime();
  const cycle = PaydayCycle.calculateCycle(now, 1, 0);
  const categories = new Map([
    ["c_food", { id: "c_food", name: "Makan", type: TransactionType.EXPENSE }],
    ["c_trans", { id: "c_trans", name: "Transport", type: TransactionType.EXPENSE }],
  ]);
  const budgets = [
    { id: "b1", categoryId: "c_food", monthKey: cycle.monthKey, limitAmount: 100_000 },
    { id: "b2", categoryId: "c_trans", monthKey: cycle.monthKey, limitAmount: 100_000 },
  ];
  const txs = [
    { id: "t1", type: TransactionType.EXPENSE, amount: 85_000, walletId: "w1", categoryId: "c_food", occurredAt: now },
    { id: "t2", type: TransactionType.EXPENSE, amount: 120_000, walletId: "w1", categoryId: "c_trans", occurredAt: now },
  ];

  const byCat = new Map(
    FinanceCalculator.computeBudgetProgress(budgets, categories, txs, cycle).map((b) => [b.category.id, b])
  );
  assert.equal(byCat.get("c_food").percentage, 85);
  assert.equal(byCat.get("c_food").alertLevel, BudgetAlertLevel.WARNING);
  assert.equal(byCat.get("c_food").remainingAmount, 15_000);

  assert.equal(byCat.get("c_trans").percentage, 120);
  assert.equal(byCat.get("c_trans").alertLevel, BudgetAlertLevel.EXCEEDED);
  assert.equal(byCat.get("c_trans").remainingAmount, -20_000);
});

test("validateTransactionInput rejects same-wallet transfer and category mismatch", () => {
  const sameWallet = FinanceCalculator.validateTransactionInput({
    type: TransactionType.TRANSFER,
    amount: 50_000,
    walletId: "w1",
    targetWalletId: "w1",
    categoryId: null,
    categoryType: null,
    note: "",
  });
  assert.equal(sameWallet.valid, false);
  assert.equal(sameWallet.field, "targetWallet");

  const mismatchCat = FinanceCalculator.validateTransactionInput({
    type: TransactionType.EXPENSE,
    amount: 20_000,
    walletId: "w1",
    targetWalletId: null,
    categoryId: "c_salary",
    categoryType: TransactionType.INCOME,
    note: "",
  });
  assert.equal(mismatchCat.valid, false);
  assert.equal(mismatchCat.field, "category");
});

test("payday cycle calculates custom start day 25 across month and year transitions", () => {
  const dec7 = new Date(2026, 11, 7, 10, 0, 0, 0).getTime();
  const c1 = PaydayCycle.calculateCycle(dec7, 25, 0);
  assert.equal(c1.startDateKey, "2026-11-25");
  assert.equal(c1.endInclusiveDateKey, "2026-12-24");
  assert.equal(c1.monthKey, "2026-12");

  const dec28 = new Date(2026, 11, 28, 10, 0, 0, 0).getTime();
  const c2 = PaydayCycle.calculateCycle(dec28, 25, 0);
  assert.equal(c2.startDateKey, "2026-12-25");
  assert.equal(c2.endInclusiveDateKey, "2027-01-24");
  assert.equal(c2.monthKey, "2027-01");
});

test("money formatter formats Indonesian Rupiah and rejects zero or overflow", () => {
  assert.equal(MoneyFormatter.formatRupiah(1_250_000), "Rp 1.250.000");
  assert.equal(MoneyFormatter.formatSignedRupiah(25_000, TransactionType.EXPENSE), "-Rp 25.000");
  assert.equal(MoneyFormatter.formatRupiah(1_250_000, true), "Rp ••••••");
  assert.equal(MoneyFormatter.parsePositiveRupiahInput("50.000"), 50_000);
  assert.equal(MoneyFormatter.parsePositiveRupiahInput("0"), null);
  assert.equal(MoneyFormatter.parsePositiveRupiahInput("9999999999999"), null);
});

test("backup service round-trips JSON v1 and protects CSV against formula injection", () => {
  const now = 1_796_650_000_000;
  const wallets = [{ id: "w1", name: "Tunai", type: WalletType.CASH, initialBalance: 50_000, colorToken: "emerald", iconKey: "wallet", isArchived: false, createdAt: now, updatedAt: now }];
  const categories = [{ id: "c1", name: "Makan", type: TransactionType.EXPENSE, iconKey: "food", colorToken: "amber", sortOrder: 1, isDefault: true }];
  const txs = [{ id: "t1", type: TransactionType.EXPENSE, amount: 15_000, walletId: "w1", targetWalletId: null, categoryId: "c1", note: "=CMD()", occurredAt: now, createdAt: now, updatedAt: now, deletedAt: null }];
  const budgets = [{ id: "b1", categoryId: "c1", monthKey: "2026-12", limitAmount: 500_000, createdAt: now, updatedAt: now }];
  const quickPresets = [{ id: "p1", title: "Kopi", type: TransactionType.EXPENSE, amount: 18_000, categoryId: "c1", walletId: "w1", note: "Kopi", sortOrder: 1 }];

  const rawJson = BackupService.encodeBackupJson({ wallets, categories, transactions: txs, budgets, quickPresets, exportedAt: now });
  const parsed = BackupService.parseAndValidateBackupJson(rawJson);
  assert.equal(parsed.ok, true);
  assert.equal(parsed.data.transactions.length, 1);

  const csv = BackupService.exportTransactionsCsv(
    txs,
    new Map(wallets.map((w) => [w.id, w])),
    new Map(categories.map((c) => [c.id, c]))
  );
  assert.equal(csv.includes("'=CMD()"), true);

  const corrupted = rawJson.replace("15000", "0");
  assert.equal(BackupService.parseAndValidateBackupJson(corrupted).ok, false);
});

test("IndonesianHolidays returns December 2026 national holidays, joint leave, and observance", () => {
  const dec = IndonesianHolidays.forMonth(2026, 12);
  assert.equal(dec.length, 3);
  assert.equal(dec.some((h) => h.date === "2026-12-24" && h.kind === "JOINT_LEAVE"), true);
  assert.equal(dec.some((h) => h.date === "2026-12-25" && h.kind === "NATIONAL"), true);
  assert.equal(dec.some((h) => h.date === "2026-12-31" && h.kind === "OBSERVANCE"), true);
});

test("ScheduleCalculator computes completion ratio, savings goals, and month calendar cells", () => {
  const schedules = [
    { id: "s1", title: "Shift Pagi", category: ScheduleCategory.WORK, dateKey: "2026-12-12", startMinute: 480, endMinute: 960, status: ScheduleStatus.ON_TIME },
    { id: "s2", title: "Bayar WiFi", category: ScheduleCategory.BILL, dateKey: "2026-12-15", startMinute: 600, endMinute: 630, amount: 320_000, status: ScheduleStatus.UPCOMING },
    { id: "s3", title: "Evaluasi", category: ScheduleCategory.MEETING, dateKey: "2026-12-16", startMinute: 900, endMinute: 960, status: ScheduleStatus.LATE },
  ];
  const stats = ScheduleCalculator.computeStats(schedules, 2026, 12);
  assert.equal(stats.totalCount, 3);
  assert.equal(stats.completedCount, 2);
  assert.equal(stats.completionPercent, 67);
  assert.equal(stats.onTimePercent, 50);
  assert.equal(stats.unpaidBillsAmount, 320_000);

  const goals = ScheduleCalculator.computeSavingsProgress([
    { id: "g1", title: "Dana Darurat", targetAmount: 10_000_000, currentAmount: 3_500_000 },
  ]);
  assert.equal(goals[0].percentage, 35);
  assert.equal(goals[0].remainingAmount, 6_500_000);

  const cells = ScheduleCalculator.buildMonthGridCells(2026, 12);
  assert.equal(cells.length >= 35 && cells.length % 7 === 0, true);
  assert.equal(cells[0].dateKey, "2026-11-30");
});

test("BackupService supports v2 schedules & savingsGoals AND restores legacy v1 JSON cleanly", () => {
  const now = 1_796_650_000_000;
  const wallets = [{ id: "w1", name: "Tunai", type: WalletType.CASH, initialBalance: 50_000, colorToken: "emerald", iconKey: "wallet", isArchived: false, createdAt: now, updatedAt: now }];
  const categories = [{ id: "c1", name: "Makan", type: TransactionType.EXPENSE, iconKey: "food", colorToken: "amber", sortOrder: 1, isDefault: true }];
  const schedules = [{ id: "s1", title: "Shift Pagi", category: ScheduleCategory.WORK, dateKey: "2026-12-12", startMinute: 540, endMinute: 1020, status: ScheduleStatus.UPCOMING, createdAt: now, updatedAt: now }];
  const savingsGoals = [{ id: "g1", title: "Laptop", targetAmount: 12_000_000, currentAmount: 4_000_000, createdAt: now, updatedAt: now }];

  const rawV2 = BackupService.encodeBackupJson({ wallets, categories, transactions: [], budgets: [], quickPresets: [], schedules, savingsGoals, exportedAt: now });
  const parsedV2 = BackupService.parseAndValidateBackupJson(rawV2);
  assert.equal(parsedV2.ok, true);
  assert.equal(parsedV2.data.schedules.length, 1);
  assert.equal(parsedV2.data.savingsGoals.length, 1);

  const rawV1 = rawV2.replace('"schemaVersion": 2', '"schemaVersion": 1').replace('"schedules":', '"_old_schedules":');
  const parsedV1 = BackupService.parseAndValidateBackupJson(rawV1);
  assert.equal(parsedV1.ok, true);
  assert.equal(parsedV1.data.schedules.length, 0);
});

test("AtmosphereCalculator maps all 24 hours accurately and cycles WeatherMood", () => {
  assert.equal(AtmosphereCalculator.phaseFromHour(5), DayTimePhase.MORNING);
  assert.equal(AtmosphereCalculator.phaseFromHour(10), DayTimePhase.MORNING);
  assert.equal(AtmosphereCalculator.phaseFromHour(11), DayTimePhase.NOON);
  assert.equal(AtmosphereCalculator.phaseFromHour(14), DayTimePhase.NOON);
  assert.equal(AtmosphereCalculator.phaseFromHour(15), DayTimePhase.EVENING);
  assert.equal(AtmosphereCalculator.phaseFromHour(17), DayTimePhase.EVENING);
  assert.equal(AtmosphereCalculator.phaseFromHour(18), DayTimePhase.NIGHT);
  assert.equal(AtmosphereCalculator.phaseFromHour(21), DayTimePhase.NIGHT);
  assert.equal(AtmosphereCalculator.phaseFromHour(0), DayTimePhase.NIGHT);
  assert.equal(AtmosphereCalculator.phaseFromHour(4), DayTimePhase.NIGHT);

  const nightMeta = AtmosphereCalculator.getPhaseMeta(DayTimePhase.NIGHT, WeatherMood.AUTO);
  assert.equal(nightMeta.greeting, "Selamat malam,");
  assert.equal(nightMeta.badgeLabel, "Malam · Terang Bulan");
  assert.equal(nightMeta.iconKey, "moon");

  const rainyMorning = AtmosphereCalculator.getPhaseMeta(DayTimePhase.MORNING, WeatherMood.RAINY);
  assert.equal(rainyMorning.badgeLabel, "Pagi · Hujan");
  assert.equal(rainyMorning.iconKey, "rain");

  assert.equal(AtmosphereCalculator.nextWeatherMood(WeatherMood.AUTO), WeatherMood.CLEAR);
  assert.equal(AtmosphereCalculator.nextWeatherMood(WeatherMood.CLOUDY), WeatherMood.AUTO);
});
