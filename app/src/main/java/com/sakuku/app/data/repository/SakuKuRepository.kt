package com.sakuku.app.data.repository

import com.sakuku.app.data.backup.BackupService
import com.sakuku.app.data.backup.ValidatedBackupData
import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.DefaultSeedData
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.SakuKuDao
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import com.sakuku.app.data.preferences.ThemeMode
import com.sakuku.app.data.preferences.UserPreferences
import com.sakuku.app.data.preferences.UserPreferencesRepository
import com.sakuku.app.domain.FinanceCalculator
import com.sakuku.app.domain.ValidationResult
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SakuKuRepository(
    private val dao: SakuKuDao,
    private val prefsRepo: UserPreferencesRepository
) {
    private val seedMutex = Mutex()

    val wallets: Flow<List<WalletEntity>> = dao.observeAllWallets()
    val categories: Flow<List<CategoryEntity>> = dao.observeAllCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.observeActiveTransactions()
    val budgets: Flow<List<BudgetEntity>> = dao.observeAllBudgets()
    val quickPresets: Flow<List<QuickPresetEntity>> = dao.observeQuickPresets()
    val preferences: Flow<UserPreferences> = prefsRepo.preferences

    suspend fun ensureSeeded() = seedMutex.withLock {
        val existingWallets = dao.getAllWalletsOnce()
        val existingCategories = dao.getAllCategoriesOnce()
        if (existingWallets.isEmpty() && existingCategories.isEmpty()) {
            val now = System.currentTimeMillis()
            dao.insertWallets(DefaultSeedData.wallets(now))
            dao.insertCategories(DefaultSeedData.categories())
            dao.insertQuickPresets(DefaultSeedData.quickPresets())
        } else if (existingCategories.isEmpty()) {
            dao.insertCategories(DefaultSeedData.categories())
        }
    }

    suspend fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        amount: Long?,
        walletId: String?,
        targetWalletId: String?,
        categoryId: String?,
        note: String,
        occurredAt: Long
    ): Result<String> {
        val categoriesById = dao.getAllCategoriesOnce().associateBy { it.id }
        val category = categoryId?.let { categoriesById[it] }
        val validation = FinanceCalculator.validateTransactionInput(
            type = type,
            amount = amount,
            walletId = walletId,
            targetWalletId = targetWalletId,
            categoryId = categoryId,
            categoryType = category?.type,
            note = note.trim()
        )
        if (validation is ValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException("${validation.field}:${validation.message}"))
        }

        val now = System.currentTimeMillis()
        val id = existingId ?: UUID.randomUUID().toString()
        val entity = TransactionEntity(
            id = id,
            type = type,
            amount = amount!!,
            walletId = walletId!!,
            targetWalletId = if (type == TransactionType.TRANSFER) targetWalletId else null,
            categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
            note = note.trim().take(120),
            occurredAt = occurredAt,
            createdAt = now,
            updatedAt = now,
            deletedAt = null
        )
        dao.upsertTransaction(entity)
        prefsRepo.setLastWalletId(walletId)
        return Result.success(id)
    }

    suspend fun softDeleteTransaction(id: String) {
        dao.softDeleteTransaction(id, System.currentTimeMillis())
    }

    suspend fun restoreSoftDeletedTransaction(id: String) {
        dao.restoreSoftDeletedTransaction(id, System.currentTimeMillis())
    }

    suspend fun saveWallet(
        existingId: String?,
        name: String,
        type: WalletType,
        initialBalance: Long,
        iconKey: String,
        colorToken: String,
        isArchived: Boolean = false
    ): Result<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama dompet wajib diisi"))
        }
        val now = System.currentTimeMillis()
        val existing = existingId?.let { id -> dao.getAllWalletsOnce().firstOrNull { it.id == id } }
        val entity = WalletEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            name = trimmed.take(30),
            type = type,
            initialBalance = initialBalance,
            colorToken = colorToken,
            iconKey = iconKey,
            isArchived = isArchived,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertWallet(entity)
        return Result.success(Unit)
    }

    suspend fun setWalletArchived(wallet: WalletEntity, archived: Boolean): Result<Unit> {
        val allWallets = dao.getAllWalletsOnce()
        val activeCount = allWallets.count { !it.isArchived }
        if (archived && activeCount <= 1 && !wallet.isArchived) {
            return Result.failure(IllegalStateException("Minimal harus ada 1 dompet aktif"))
        }
        dao.upsertWallet(wallet.copy(isArchived = archived, updatedAt = System.currentTimeMillis()))
        return Result.success(Unit)
    }

    suspend fun saveCustomCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorToken: String
    ): Result<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Nama kategori wajib diisi"))
        if (type == TransactionType.TRANSFER) return Result.failure(IllegalArgumentException("Tipe kategori tidak valid"))

        val existing = dao.getAllCategoriesOnce()
        val nextSort = (existing.filter { it.type == type }.maxOfOrNull { it.sortOrder } ?: 0) + 1
        dao.upsertCategory(
            CategoryEntity(
                id = UUID.randomUUID().toString(),
                name = trimmed.take(28),
                type = type,
                iconKey = iconKey,
                colorToken = colorToken,
                sortOrder = nextSort,
                isDefault = false
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteCustomCategory(category: CategoryEntity): Result<Unit> {
        if (category.isDefault) {
            return Result.failure(IllegalStateException("Kategori bawaan tidak bisa dihapus"))
        }
        val usedCount = dao.countActiveTransactionsForCategory(category.id)
        if (usedCount > 0) {
            return Result.failure(IllegalStateException("Kategori masih dipakai oleh $usedCount transaksi"))
        }
        dao.deleteCustomCategory(category.id)
        return Result.success(Unit)
    }

    suspend fun saveBudget(categoryId: String, monthKey: String, limitAmount: Long): Result<Unit> {
        if (limitAmount <= 0L) {
            return Result.failure(IllegalArgumentException("Batas anggaran harus lebih dari Rp 0"))
        }
        val existing = dao.getAllBudgetsOnce().firstOrNull {
            it.categoryId == categoryId && it.monthKey == monthKey
        }
        val now = System.currentTimeMillis()
        dao.upsertBudget(
            BudgetEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                categoryId = categoryId,
                monthKey = monthKey,
                limitAmount = limitAmount,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteBudget(id: String) {
        dao.deleteBudget(id)
    }

    suspend fun saveQuickPreset(
        title: String,
        type: TransactionType,
        amount: Long,
        categoryId: String,
        walletId: String,
        note: String
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return Result.failure(IllegalArgumentException("Nama template wajib diisi"))
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Nominal template harus lebih dari Rp 0"))
        val nextSort = (dao.getQuickPresetsOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        dao.upsertQuickPreset(
            QuickPresetEntity(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle.take(24),
                type = type,
                amount = amount,
                categoryId = categoryId,
                walletId = walletId,
                note = note.trim().take(120),
                sortOrder = nextSort
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteQuickPreset(id: String) {
        dao.deleteQuickPreset(id)
    }

    suspend fun exportBackupJson(): String {
        return BackupService.encodeBackupJson(
            wallets = dao.getAllWalletsOnce(),
            categories = dao.getAllCategoriesOnce(),
            transactions = dao.getActiveTransactionsOnce(),
            budgets = dao.getAllBudgetsOnce(),
            quickPresets = dao.getQuickPresetsOnce()
        )
    }

    suspend fun exportTransactionsCsv(): String {
        val wallets = dao.getAllWalletsOnce().associateBy { it.id }
        val categories = dao.getAllCategoriesOnce().associateBy { it.id }
        return BackupService.exportTransactionsCsv(
            transactions = dao.getActiveTransactionsOnce(),
            walletsById = wallets,
            categoriesById = categories
        )
    }

    fun previewBackupJson(rawJson: String): Result<ValidatedBackupData> {
        return BackupService.parseAndValidateBackupJson(rawJson)
    }

    suspend fun restoreBackup(validated: ValidatedBackupData) {
        dao.replaceAllData(
            wallets = validated.wallets,
            categories = validated.categories,
            transactions = validated.transactions,
            budgets = validated.budgets,
            presets = validated.quickPresets
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)
    suspend fun setPrivacyBlur(enabled: Boolean) = prefsRepo.setPrivacyBlur(enabled)
    suspend fun setPaydayStartDay(day: Int) = prefsRepo.setPaydayStartDay(day)
    suspend fun setBiometricLock(enabled: Boolean) = prefsRepo.setBiometricLock(enabled)
}
