package com.sakuku.app.data.backup

import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val wallets: List<BackupWallet>,
    val categories: List<BackupCategory>,
    val transactions: List<BackupTransaction>,
    val budgets: List<BackupBudget>,
    val quickPresets: List<BackupQuickPreset> = emptyList()
)

@Serializable
data class BackupWallet(
    val id: String,
    val name: String,
    val type: String,
    val initialBalance: Long,
    val colorToken: String,
    val iconKey: String,
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupCategory(
    val id: String,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorToken: String,
    val sortOrder: Int,
    val isDefault: Boolean = false
)

@Serializable
data class BackupTransaction(
    val id: String,
    val type: String,
    val amount: Long,
    val walletId: String,
    val targetWalletId: String? = null,
    val categoryId: String? = null,
    val note: String = "",
    val occurredAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
data class BackupBudget(
    val id: String,
    val categoryId: String,
    val monthKey: String,
    val limitAmount: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupQuickPreset(
    val id: String,
    val title: String,
    val type: String,
    val amount: Long,
    val categoryId: String,
    val walletId: String,
    val note: String = "",
    val sortOrder: Int = 0
)

fun WalletEntity.toBackup() = BackupWallet(
    id = id,
    name = name,
    type = type.name,
    initialBalance = initialBalance,
    colorToken = colorToken,
    iconKey = iconKey,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BackupWallet.toEntity() = WalletEntity(
    id = id,
    name = name,
    type = WalletType.valueOf(type),
    initialBalance = initialBalance,
    colorToken = colorToken,
    iconKey = iconKey,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CategoryEntity.toBackup() = BackupCategory(
    id = id,
    name = name,
    type = type.name,
    iconKey = iconKey,
    colorToken = colorToken,
    sortOrder = sortOrder,
    isDefault = isDefault
)

fun BackupCategory.toEntity() = CategoryEntity(
    id = id,
    name = name,
    type = TransactionType.valueOf(type),
    iconKey = iconKey,
    colorToken = colorToken,
    sortOrder = sortOrder,
    isDefault = isDefault
)

fun TransactionEntity.toBackup() = BackupTransaction(
    id = id,
    type = type.name,
    amount = amount,
    walletId = walletId,
    targetWalletId = targetWalletId,
    categoryId = categoryId,
    note = note,
    occurredAt = occurredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun BackupTransaction.toEntity() = TransactionEntity(
    id = id,
    type = TransactionType.valueOf(type),
    amount = amount,
    walletId = walletId,
    targetWalletId = targetWalletId,
    categoryId = categoryId,
    note = note,
    occurredAt = occurredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun BudgetEntity.toBackup() = BackupBudget(
    id = id,
    categoryId = categoryId,
    monthKey = monthKey,
    limitAmount = limitAmount,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BackupBudget.toEntity() = BudgetEntity(
    id = id,
    categoryId = categoryId,
    monthKey = monthKey,
    limitAmount = limitAmount,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun QuickPresetEntity.toBackup() = BackupQuickPreset(
    id = id,
    title = title,
    type = type.name,
    amount = amount,
    categoryId = categoryId,
    walletId = walletId,
    note = note,
    sortOrder = sortOrder
)

fun BackupQuickPreset.toEntity() = QuickPresetEntity(
    id = id,
    title = title,
    type = TransactionType.valueOf(type),
    amount = amount,
    categoryId = categoryId,
    walletId = walletId,
    note = note,
    sortOrder = sortOrder
)
