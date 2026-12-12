package com.sakuku.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        QuickPresetEntity::class,
        ScheduleEntity::class,
        SavingsGoalEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(SakuKuConverters::class)
abstract class SakuKuDatabase : RoomDatabase() {
    abstract fun dao(): SakuKuDao

    companion object {
        @Volatile
        private var INSTANCE: SakuKuDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `schedules` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `date_epoch_day` INTEGER NOT NULL,
                        `start_minute` INTEGER NOT NULL,
                        `end_minute` INTEGER NOT NULL,
                        `location` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `amount` INTEGER,
                        `reminder_minutes_before` INTEGER NOT NULL,
                        `dynamic_island_enabled` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `completed_at` INTEGER,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_schedules_date_epoch_day` ON `schedules` (`date_epoch_day`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_schedules_status` ON `schedules` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `target_amount` INTEGER NOT NULL,
                        `current_amount` INTEGER NOT NULL,
                        `icon_key` TEXT NOT NULL,
                        `color_token` TEXT NOT NULL,
                        `deadline_epoch_day` INTEGER,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SakuKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): SakuKuDatabase {
            lateinit var db: SakuKuDatabase
            db = Room.databaseBuilder(
                appContext,
                SakuKuDatabase::class.java,
                "sakuku.db"
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(db.dao())
                        }
                    }
                })
                .build()
            return db
        }

        suspend fun seedInitialData(dao: SakuKuDao) {
            val now = System.currentTimeMillis()
            val wallets = DefaultSeedData.wallets(now)
            val categories = DefaultSeedData.categories()
            val presets = DefaultSeedData.quickPresets()
            dao.insertWallets(wallets)
            dao.insertCategories(categories)
            dao.insertQuickPresets(presets)
        }
    }
}

object DefaultSeedData {
    fun wallets(now: Long): List<WalletEntity> = listOf(
        WalletEntity(
            id = "wallet_cash",
            name = "Tunai",
            type = WalletType.CASH,
            initialBalance = 0L,
            colorToken = "emerald",
            iconKey = "wallet",
            createdAt = now,
            updatedAt = now
        ),
        WalletEntity(
            id = "wallet_bank",
            name = "Rekening Bank",
            type = WalletType.BANK,
            initialBalance = 0L,
            colorToken = "navy",
            iconKey = "bank",
            createdAt = now + 1,
            updatedAt = now + 1
        ),
        WalletEntity(
            id = "wallet_ewallet",
            name = "E-Wallet",
            type = WalletType.EWALLET,
            initialBalance = 0L,
            colorToken = "amber",
            iconKey = "ewallet",
            createdAt = now + 2,
            updatedAt = now + 2
        )
    )

    fun categories(): List<CategoryEntity> = listOf(
        CategoryEntity("cat_food", "Makan & Minum", TransactionType.EXPENSE, "food", "amber", 1, true),
        CategoryEntity("cat_transport", "Transportasi", TransactionType.EXPENSE, "transport", "blue", 2, true),
        CategoryEntity("cat_shopping", "Belanja", TransactionType.EXPENSE, "shopping", "rose", 3, true),
        CategoryEntity("cat_bills", "Tagihan & Utilitas", TransactionType.EXPENSE, "bill", "slate", 4, true),
        CategoryEntity("cat_health", "Kesehatan", TransactionType.EXPENSE, "health", "emerald", 5, true),
        CategoryEntity("cat_fun", "Hiburan", TransactionType.EXPENSE, "fun", "teal", 6, true),
        CategoryEntity("cat_exp_other", "Lainnya", TransactionType.EXPENSE, "other", "slate", 7, true),
        CategoryEntity("cat_salary", "Gaji", TransactionType.INCOME, "salary", "emerald", 1, true),
        CategoryEntity("cat_sidejob", "Usaha / Sampingan", TransactionType.INCOME, "sidejob", "blue", 2, true),
        CategoryEntity("cat_gift", "Bonus / Hadiah", TransactionType.INCOME, "gift", "amber", 3, true),
        CategoryEntity("cat_inc_other", "Lainnya", TransactionType.INCOME, "other", "slate", 4, true)
    )

    fun quickPresets(): List<QuickPresetEntity> = listOf(
        QuickPresetEntity(
            id = "preset_coffee",
            title = "Kopi",
            type = TransactionType.EXPENSE,
            amount = 18_000L,
            categoryId = "cat_food",
            walletId = "wallet_ewallet",
            note = "Kopi harian",
            sortOrder = 1
        ),
        QuickPresetEntity(
            id = "preset_lunch",
            title = "Makan Siang",
            type = TransactionType.EXPENSE,
            amount = 25_000L,
            categoryId = "cat_food",
            walletId = "wallet_cash",
            note = "Makan siang",
            sortOrder = 2
        ),
        QuickPresetEntity(
            id = "preset_parking",
            title = "Parkir",
            type = TransactionType.EXPENSE,
            amount = 5_000L,
            categoryId = "cat_transport",
            walletId = "wallet_cash",
            note = "Parkir",
            sortOrder = 3
        )
    )
}
