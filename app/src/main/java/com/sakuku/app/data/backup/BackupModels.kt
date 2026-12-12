package com.sakuku.app.data.backup

import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 2,
    val exportedAt: Long,
    val wallets: List<BackupWallet>,
    val categories: List<BackupCategory>,
    val transactions: List<BackupTransaction>,
    val budgets: List<BackupBudget>,
    val quickPresets: List<BackupQuickPreset> = emptyList(),
    val schedules: List<BackupSchedule> = emptyList(),
    val savingsGoals: List<BackupSavingsGoal> = emptyList()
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

@Serializable
data class BackupSchedule(
    val id: String,
    val title: String,
    val category: String = ScheduleCategory.WORK.name,
    val dateEpochDay: Long,
    val startMinute: Int,
    val endMinute: Int,
    val location: String = "",
    val note: String = "",
    val amount: Long? = null,
    val reminderMinutesBefore: Int = 15,
    val dynamicIslandEnabled: Boolean = true,
    val status: String = ScheduleStatus.UPCOMING.name,
    val completedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupSavingsGoal(
    val id: String,
    val title: String,
    val targetAmount: Long,
    val currentAmount: Long = 0L,
    val iconKey: String = "savings",
    val colorToken: String = "emerald",
    val deadlineEpochDay: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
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

fun ScheduleEntity.toBackup() = BackupSchedule(
    id = id,
    title = title,
    category = category.name,
    dateEpochDay = dateEpochDay,
    startMinute = startMinute,
    endMinute = endMinute,
    location = location,
    note = note,
    amount = amount,
    reminderMinutesBefore = reminderMinutesBefore,
    dynamicIslandEnabled = dynamicIslandEnabled,
    status = status.name,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BackupSchedule.toEntity() = ScheduleEntity(
    id = id,
    title = title,
    category = runCatching { ScheduleCategory.valueOf(category) }.getOrDefault(ScheduleCategory.WORK),
    dateEpochDay = dateEpochDay,
    startMinute = startMinute.coerceIn(0, 1439),
    endMinute = endMinute.coerceIn(0, 1439),
    location = location,
    note = note,
    amount = amount,
    reminderMinutesBefore = reminderMinutesBefore,
    dynamicIslandEnabled = dynamicIslandEnabled,
    status = runCatching { ScheduleStatus.valueOf(status) }.getOrDefault(ScheduleStatus.UPCOMING),
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun SavingsGoalEntity.toBackup() = BackupSavingsGoal(
    id = id,
    title = title,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    iconKey = iconKey,
    colorToken = colorToken,
    deadlineEpochDay = deadlineEpochDay,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BackupSavingsGoal.toEntity() = SavingsGoalEntity(
    id = id,
    title = title,
    targetAmount = targetAmount,
    currentAmount = currentAmount.coerceAtLeast(0L),
    iconKey = iconKey,
    colorToken = colorToken,
    deadlineEpochDay = deadlineEpochDay,
    createdAt = createdAt,
    updatedAt = updatedAt
)
