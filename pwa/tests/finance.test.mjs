import test from "node:test";
import assert from "node:assert/strict";
import {
  BackupService,
  BudgetAlertLevel,
  FinanceCalculator,
  MoneyFormatter,
  PaydayCycle,
  TransactionType,
  WalletType,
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
