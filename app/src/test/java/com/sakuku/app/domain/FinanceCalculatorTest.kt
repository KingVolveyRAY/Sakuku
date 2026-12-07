package com.sakuku.app.domain

import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCalculatorTest {

    private val zone = ZoneId.of("Asia/Jakarta")
    private val wallets = listOf(
        WalletEntity("w1", "Tunai", WalletType.CASH, 100_000L, "emerald", "wallet", false, 1L, 1L),
        WalletEntity("w2", "BCA", WalletType.BANK, 1_000_000L, "navy", "bank", false, 1L, 1L)
    )
    private val categories = listOf(
        CategoryEntity("c_food", "Makan", TransactionType.EXPENSE, "food", "amber", 1, true),
        CategoryEntity("c_trans", "Transport", TransactionType.EXPENSE, "transport", "blue", 2, true),
        CategoryEntity("c_salary", "Gaji", TransactionType.INCOME, "salary", "emerald", 1, true)
    ).associateBy { it.id }

    @Test
    fun `wallet balances and cycle summary calculate income expense transfer and ignore deleted`() {
        val now = ZonedDateTime.of(2026, 12, 10, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val cycle = PaydayCycle.calculateCycle(now, paydayStartDay = 1, cycleOffset = 0, zoneId = zone)

        val txs = listOf(
            TransactionEntity("t1", TransactionType.INCOME, 500_000L, "w2", null, "c_salary", "Bonus", now, now, now),
            TransactionEntity("t2", TransactionType.EXPENSE, 50_000L, "w1", null, "c_food", "Bakso", now, now, now),
            TransactionEntity("t3", TransactionType.TRANSFER, 200_000L, "w2", "w1", null, "Tarik tunai", now, now, now),
            TransactionEntity("t4", TransactionType.EXPENSE, 99_000L, "w1", null, "c_food", "Deleted", now, now, now, deletedAt = now)
        )

        val balances = FinanceCalculator.computeWalletBalances(wallets, txs).associateBy { it.wallet.id }
        // w1: 100k - 50k + 200k = 250k
        assertEquals(250_000L, balances["w1"]?.currentBalance)
        // w2: 1000k + 500k - 200k = 1300k
        assertEquals(1_300_000L, balances["w2"]?.currentBalance)

        val summary = FinanceCalculator.computeCycleSummary(balances.values.toList(), txs, cycle)
        assertEquals(1_550_000L, summary.totalBalance)
        assertEquals(500_000L, summary.cycleIncome)
        assertEquals(50_000L, summary.cycleExpense)
        assertEquals(450_000L, summary.netCashflow)
    }

    @Test
    fun `budget progress flags safe warning and exceeded levels accurately`() {
        val now = ZonedDateTime.of(2026, 12, 10, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val cycle = PaydayCycle.calculateCycle(now, paydayStartDay = 1, cycleOffset = 0, zoneId = zone)

        val budgets = listOf(
            BudgetEntity("b1", "c_food", cycle.monthKey, 100_000L, 1L, 1L),
            BudgetEntity("b2", "c_trans", cycle.monthKey, 100_000L, 1L, 1L)
        )
        val txs = listOf(
            TransactionEntity("t1", TransactionType.EXPENSE, 85_000L, "w1", null, "c_food", "", now, now, now),
            TransactionEntity("t2", TransactionType.EXPENSE, 120_000L, "w1", null, "c_trans", "", now, now, now)
        )

        val progress = FinanceCalculator.computeBudgetProgress(budgets, categories, txs, cycle)
            .associateBy { it.category.id }

        assertEquals(85, progress["c_food"]?.percentage)
        assertEquals(BudgetAlertLevel.WARNING, progress["c_food"]?.alertLevel)
        assertEquals(15_000L, progress["c_food"]?.remainingAmount)

        assertEquals(120, progress["c_trans"]?.percentage)
        assertEquals(BudgetAlertLevel.EXCEEDED, progress["c_trans"]?.alertLevel)
        assertEquals(-20_000L, progress["c_trans"]?.remainingAmount)
    }

    @Test
    fun `validateTransactionInput blocks same wallet transfer and category mismatch`() {
        val sameWallet = FinanceCalculator.validateTransactionInput(
            type = TransactionType.TRANSFER,
            amount = 50_000L,
            walletId = "w1",
            targetWalletId = "w1",
            categoryId = null,
            categoryType = null,
            note = ""
        )
        assertTrue(sameWallet is ValidationResult.Invalid)
        assertEquals("targetWallet", (sameWallet as ValidationResult.Invalid).field)

        val mismatchCat = FinanceCalculator.validateTransactionInput(
            type = TransactionType.EXPENSE,
            amount = 20_000L,
            walletId = "w1",
            targetWalletId = null,
            categoryId = "c_salary",
            categoryType = TransactionType.INCOME,
            note = ""
        )
        assertTrue(mismatchCat is ValidationResult.Invalid)
        assertEquals("category", (mismatchCat as ValidationResult.Invalid).field)
    }
}
