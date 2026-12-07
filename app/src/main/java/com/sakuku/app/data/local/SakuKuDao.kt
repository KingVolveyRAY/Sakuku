package com.sakuku.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SakuKuDao {

    @Query("SELECT * FROM wallets ORDER BY is_archived ASC, created_at ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY created_at ASC")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Upsert
    suspend fun upsertWallet(wallet: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallets(wallets: List<WalletEntity>)

    @Query("SELECT * FROM categories ORDER BY type ASC, sort_order ASC, name ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sort_order ASC")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Upsert
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("SELECT COUNT(*) FROM transactions WHERE category_id = :categoryId AND deleted_at IS NULL")
    suspend fun countActiveTransactionsForCategory(categoryId: String): Int

    @Query("DELETE FROM categories WHERE id = :categoryId AND is_default = 0")
    suspend fun deleteCustomCategory(categoryId: String)

    @Query("SELECT * FROM transactions WHERE deleted_at IS NULL ORDER BY occurred_at DESC, created_at DESC")
    fun observeActiveTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted_at IS NULL ORDER BY occurred_at DESC")
    suspend fun getActiveTransactionsOnce(): List<TransactionEntity>

    @Upsert
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE id = :id")
    suspend fun softDeleteTransaction(id: String, deletedAt: Long)

    @Query("UPDATE transactions SET deleted_at = NULL, updated_at = :restoredAt WHERE id = :id")
    suspend fun restoreSoftDeletedTransaction(id: String, restoredAt: Long)

    @Query("SELECT * FROM budgets ORDER BY month_key DESC")
    fun observeAllBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsOnce(): List<BudgetEntity>

    @Upsert
    suspend fun upsertBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: String)

    @Query("SELECT * FROM quick_presets ORDER BY sort_order ASC, title ASC")
    fun observeQuickPresets(): Flow<List<QuickPresetEntity>>

    @Query("SELECT * FROM quick_presets ORDER BY sort_order ASC")
    suspend fun getQuickPresetsOnce(): List<QuickPresetEntity>

    @Upsert
    suspend fun upsertQuickPreset(preset: QuickPresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickPresets(presets: List<QuickPresetEntity>)

    @Query("DELETE FROM quick_presets WHERE id = :id")
    suspend fun deleteQuickPreset(id: String)

    @Query("DELETE FROM quick_presets")
    suspend fun clearQuickPresets()

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM wallets")
    suspend fun clearWallets()

    @Transaction
    suspend fun replaceAllData(
        wallets: List<WalletEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        presets: List<QuickPresetEntity>
    ) {
        clearQuickPresets()
        clearBudgets()
        clearTransactions()
        clearCategories()
        clearWallets()

        insertWallets(wallets)
        insertCategories(categories)
        insertTransactions(transactions)
        insertBudgets(budgets)
        insertQuickPresets(presets)
    }
}
