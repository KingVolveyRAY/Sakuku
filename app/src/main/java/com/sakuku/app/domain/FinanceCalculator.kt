package com.sakuku.app.domain

import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import kotlin.math.roundToInt

enum class BudgetAlertLevel {
    SAFE,
    WARNING,
    EXCEEDED
}

data class WalletWithBalance(
    val wallet: WalletEntity,
    val currentBalance: Long
)

data class CycleSummary(
    val totalBalance: Long,
    val cycleIncome: Long,
    val cycleExpense: Long,
    val netCashflow: Long
)

data class CategoryBreakdownItem(
    val categoryId: String,
    val name: String,
    val iconKey: String,
    val colorToken: String,
    val totalAmount: Long,
    val percentage: Int
)

data class BudgetProgressItem(
    val budget: BudgetEntity,
    val category: CategoryEntity,
    val spentAmount: Long,
    val remainingAmount: Long,
    val percentage: Int,
    val alertLevel: BudgetAlertLevel
)

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val field: String, val message: String) : ValidationResult()
}

object FinanceCalculator {

    fun validateTransactionInput(
        type: TransactionType,
        amount: Long?,
        walletId: String?,
        targetWalletId: String?,
        categoryId: String?,
        categoryType: TransactionType?,
        note: String
    ): ValidationResult {
        if (amount == null || amount <= 0L) {
            return ValidationResult.Invalid("amount", "Nominal harus lebih dari Rp 0")
        }
        if (walletId.isNullOrBlank()) {
            return ValidationResult.Invalid("wallet", "Pilih dompet terlebih dahulu")
        }
        if (type == TransactionType.TRANSFER) {
            if (targetWalletId.isNullOrBlank()) {
                return ValidationResult.Invalid("targetWallet", "Pilih dompet tujuan transfer")
            }
            if (targetWalletId == walletId) {
                return ValidationResult.Invalid("targetWallet", "Dompet tujuan harus berbeda dari dompet asal")
            }
        } else {
            if (categoryId.isNullOrBlank()) {
                return ValidationResult.Invalid("category", "Pilih kategori transaksi")
            }
            if (categoryType != null && categoryType != type) {
                return ValidationResult.Invalid("category", "Kategori tidak cocok dengan tipe transaksi")
            }
        }
        if (note.length > 120) {
            return ValidationResult.Invalid("note", "Catatan maksimal 120 karakter")
        }
        return ValidationResult.Valid
    }

    fun computeWalletBalances(
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>
    ): List<WalletWithBalance> {
        val activeTransactions = transactions.filter { it.deletedAt == null }
        val deltaByWallet = HashMap<String, Long>(wallets.size)

        for (tx in activeTransactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    deltaByWallet[tx.walletId] = (deltaByWallet[tx.walletId] ?: 0L) + tx.amount
                }
                TransactionType.EXPENSE -> {
                    deltaByWallet[tx.walletId] = (deltaByWallet[tx.walletId] ?: 0L) - tx.amount
                }
                TransactionType.TRANSFER -> {
                    deltaByWallet[tx.walletId] = (deltaByWallet[tx.walletId] ?: 0L) - tx.amount
                    val targetId = tx.targetWalletId
                    if (targetId != null) {
                        deltaByWallet[targetId] = (deltaByWallet[targetId] ?: 0L) + tx.amount
                    }
                }
            }
        }

        return wallets.map { wallet ->
            WalletWithBalance(
                wallet = wallet,
                currentBalance = wallet.initialBalance + (deltaByWallet[wallet.id] ?: 0L)
            )
        }
    }

    fun computeCycleSummary(
        walletsWithBalance: List<WalletWithBalance>,
        transactions: List<TransactionEntity>,
        cycle: CycleRange
    ): CycleSummary {
        val totalBalance = walletsWithBalance
            .filter { !it.wallet.isArchived }
            .sumOf { it.currentBalance }

        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.deletedAt != null) continue
            if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue
            when (tx.type) {
                TransactionType.INCOME -> income += tx.amount
                TransactionType.EXPENSE -> expense += tx.amount
                TransactionType.TRANSFER -> Unit
            }
        }

        return CycleSummary(
            totalBalance = totalBalance,
            cycleIncome = income,
            cycleExpense = expense,
            netCashflow = income - expense
        )
    }

    fun computeExpenseBreakdown(
        transactions: List<TransactionEntity>,
        categoriesById: Map<String, CategoryEntity>,
        cycle: CycleRange,
        maxPrimarySlices: Int = 5
    ): List<CategoryBreakdownItem> {
        val totals = HashMap<String, Long>()
        var grandTotal = 0L

        for (tx in transactions) {
            if (tx.deletedAt != null || tx.type != TransactionType.EXPENSE) continue
            if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue
            val catId = tx.categoryId ?: continue
            totals[catId] = (totals[catId] ?: 0L) + tx.amount
            grandTotal += tx.amount
        }

        if (grandTotal <= 0L || totals.isEmpty()) return emptyList()

        val sorted = totals.entries.sortedByDescending { it.value }
        val topEntries = sorted.take(maxPrimarySlices)
        val overflowEntries = sorted.drop(maxPrimarySlices)

        val result = topEntries.map { (catId, amount) ->
            val cat = categoriesById[catId]
            val pct = ((amount.toDouble() / grandTotal.toDouble()) * 100.0).roundToInt().coerceAtLeast(1)
            CategoryBreakdownItem(
                categoryId = catId,
                name = cat?.name ?: "Lainnya",
                iconKey = cat?.iconKey ?: "other",
                colorToken = cat?.colorToken ?: "slate",
                totalAmount = amount,
                percentage = pct
            )
        }.toMutableList()

        if (overflowEntries.isNotEmpty()) {
            val overflowSum = overflowEntries.sumOf { it.value }
            val pct = ((overflowSum.toDouble() / grandTotal.toDouble()) * 100.0).roundToInt().coerceAtLeast(1)
            result.add(
                CategoryBreakdownItem(
                    categoryId = "__overflow__",
                    name = "Kategori Lainnya",
                    iconKey = "other",
                    colorToken = "slate",
                    totalAmount = overflowSum,
                    percentage = pct
                )
            )
        }

        return result
    }

    fun computeBudgetProgress(
        budgets: List<BudgetEntity>,
        categoriesById: Map<String, CategoryEntity>,
        transactions: List<TransactionEntity>,
        cycle: CycleRange
    ): List<BudgetProgressItem> {
        val activeBudgets = budgets.filter { it.monthKey == cycle.monthKey }
        if (activeBudgets.isEmpty()) return emptyList()

        val spentByCategory = HashMap<String, Long>()
        for (tx in transactions) {
            if (tx.deletedAt != null || tx.type != TransactionType.EXPENSE) continue
            if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue
            val catId = tx.categoryId ?: continue
            spentByCategory[catId] = (spentByCategory[catId] ?: 0L) + tx.amount
        }

        return activeBudgets.mapNotNull { budget ->
            val category = categoriesById[budget.categoryId] ?: return@mapNotNull null
            val spent = spentByCategory[budget.categoryId] ?: 0L
            val pct = if (budget.limitAmount > 0L) {
                ((spent.toDouble() / budget.limitAmount.toDouble()) * 100.0).roundToInt()
            } else {
                0
            }
            val level = when {
                pct >= 100 -> BudgetAlertLevel.EXCEEDED
                pct >= 80 -> BudgetAlertLevel.WARNING
                else -> BudgetAlertLevel.SAFE
            }
            BudgetProgressItem(
                budget = budget,
                category = category,
                spentAmount = spent,
                remainingAmount = budget.limitAmount - spent,
                percentage = pct,
                alertLevel = level
            )
        }.sortedByDescending { it.percentage }
    }
}
