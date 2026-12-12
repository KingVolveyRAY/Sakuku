package com.sakuku.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TransactionType {
    EXPENSE,
    INCOME,
    TRANSFER
}

enum class WalletType {
    CASH,
    BANK,
    EWALLET
}

enum class ScheduleCategory {
    WORK,
    MEETING,
    BILL,
    PERSONAL
}

enum class ScheduleStatus {
    UPCOMING,
    ON_TIME,
    LATE,
    DONE
}

class SakuKuConverters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromWalletType(value: WalletType): String = value.name

    @TypeConverter
    fun toWalletType(value: String): WalletType = WalletType.valueOf(value)

    @TypeConverter
    fun fromScheduleCategory(value: ScheduleCategory): String = value.name

    @TypeConverter
    fun toScheduleCategory(value: String): ScheduleCategory = runCatching {
        ScheduleCategory.valueOf(value)
    }.getOrDefault(ScheduleCategory.WORK)

    @TypeConverter
    fun fromScheduleStatus(value: ScheduleStatus): String = value.name

    @TypeConverter
    fun toScheduleStatus(value: String): ScheduleStatus = runCatching {
        ScheduleStatus.valueOf(value)
    }.getOrDefault(ScheduleStatus.UPCOMING)
}

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: WalletType,
    @ColumnInfo(name = "initial_balance") val initialBalance: Long,
    @ColumnInfo(name = "color_token") val colorToken: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: TransactionType,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "color_token") val colorToken: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["wallet_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["target_wallet_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["occurred_at"]),
        Index(value = ["wallet_id"]),
        Index(value = ["target_wallet_id"]),
        Index(value = ["category_id"]),
        Index(value = ["deleted_at"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    val amount: Long,
    @ColumnInfo(name = "wallet_id") val walletId: String,
    @ColumnInfo(name = "target_wallet_id") val targetWalletId: String? = null,
    @ColumnInfo(name = "category_id") val categoryId: String? = null,
    val note: String = "",
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["category_id", "month_key"], unique = true)
    ]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "month_key") val monthKey: String,
    @ColumnInfo(name = "limit_amount") val limitAmount: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "quick_presets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["wallet_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["category_id"]),
        Index(value = ["wallet_id"])
    ]
)
data class QuickPresetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: TransactionType,
    val amount: Long,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "wallet_id") val walletId: String,
    val note: String = "",
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)

@Entity(
    tableName = "schedules",
    indices = [
        Index(value = ["date_epoch_day"]),
        Index(value = ["status"])
    ]
)
data class ScheduleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: ScheduleCategory = ScheduleCategory.WORK,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    @ColumnInfo(name = "start_minute") val startMinute: Int,
    @ColumnInfo(name = "end_minute") val endMinute: Int,
    val location: String = "",
    val note: String = "",
    val amount: Long? = null,
    @ColumnInfo(name = "reminder_minutes_before") val reminderMinutesBefore: Int = 15,
    @ColumnInfo(name = "dynamic_island_enabled") val dynamicIslandEnabled: Boolean = true,
    val status: ScheduleStatus = ScheduleStatus.UPCOMING,
    @ColumnInfo(name = "completed_at") val completedAt: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "target_amount") val targetAmount: Long,
    @ColumnInfo(name = "current_amount") val currentAmount: Long = 0L,
    @ColumnInfo(name = "icon_key") val iconKey: String = "savings",
    @ColumnInfo(name = "color_token") val colorToken: String = "emerald",
    @ColumnInfo(name = "deadline_epoch_day") val deadlineEpochDay: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
