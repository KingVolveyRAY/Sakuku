package com.sakuku.app.data.backup

import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ValidatedBackupData(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val quickPresets: List<QuickPresetEntity>,
    val schedules: List<ScheduleEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList()
)

object BackupService {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val csvDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private const val MAX_JSON_BYTES = 10 * 1024 * 1024 // 10 MB safety limit

    fun encodeBackupJson(
        wallets: List<WalletEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        quickPresets: List<QuickPresetEntity>,
        schedules: List<ScheduleEntity> = emptyList(),
        savingsGoals: List<SavingsGoalEntity> = emptyList(),
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val payload = BackupPayload(
            schemaVersion = 2,
            exportedAt = exportedAt,
            wallets = wallets.map { it.toBackup() },
            categories = categories.map { it.toBackup() },
            transactions = transactions.map { it.toBackup() },
            budgets = budgets.map { it.toBackup() },
            quickPresets = quickPresets.map { it.toBackup() },
            schedules = schedules.map { it.toBackup() },
            savingsGoals = savingsGoals.map { it.toBackup() }
        )
        return json.encodeToString(payload)
    }

    fun parseAndValidateBackupJson(rawJson: String): Result<ValidatedBackupData> = runCatching {
        require(rawJson.toByteArray(Charsets.UTF_8).size <= MAX_JSON_BYTES) {
            "Ukuran file backup terlalu besar (maks 10 MB)"
        }
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        require(payload.schemaVersion in 1..2) {
            "Versi skema backup tidak didukung: ${payload.schemaVersion}"
        }
        require(payload.wallets.isNotEmpty()) { "Backup tidak memiliki data dompet" }
        require(payload.categories.isNotEmpty()) { "Backup tidak memiliki data kategori" }

        val wallets = payload.wallets.map { item ->
            require(item.id.isNotBlank() && item.name.isNotBlank()) { "Data dompet tidak valid" }
            WalletType.valueOf(item.type)
            item.toEntity()
        }
        val walletIds = wallets.map { it.id }.toSet()
        require(walletIds.size == wallets.size) { "Duplikasi ID dompet terdeteksi" }

        val categories = payload.categories.map { item ->
            require(item.id.isNotBlank() && item.name.isNotBlank()) { "Data kategori tidak valid" }
            val txType = TransactionType.valueOf(item.type)
            require(txType == TransactionType.INCOME || txType == TransactionType.EXPENSE) {
                "Tipe kategori tidak valid"
            }
            item.toEntity()
        }
        val categoryIds = categories.map { it.id }.toSet()
        require(categoryIds.size == categories.size) { "Duplikasi ID kategori terdeteksi" }

        val transactions = payload.transactions.map { item ->
            require(item.id.isNotBlank()) { "ID transaksi kosong" }
            require(item.amount > 0L) { "Nominal transaksi harus lebih dari 0" }
            val txType = TransactionType.valueOf(item.type)
            require(item.walletId in walletIds) { "Referensi dompet tidak ditemukan pada transaksi" }
            if (txType == TransactionType.TRANSFER) {
                val targetId = item.targetWalletId
                require(targetId != null && targetId in walletIds && targetId != item.walletId) {
                    "Dompet tujuan transfer tidak valid"
                }
            } else {
                val catId = item.categoryId
                require(catId != null && catId in categoryIds) {
                    "Referensi kategori tidak ditemukan pada transaksi"
                }
            }
            item.toEntity()
        }

        val budgets = payload.budgets.map { item ->
            require(item.id.isNotBlank() && item.limitAmount > 0L) { "Data anggaran tidak valid" }
            require(item.categoryId in categoryIds) { "Referensi kategori anggaran tidak ditemukan" }
            require(Regex("^\\d{4}-\\d{2}$").matches(item.monthKey)) { "Format bulan anggaran tidak valid" }
            item.toEntity()
        }

        val quickPresets = payload.quickPresets.mapNotNull { item ->
            if (item.id.isBlank() || item.title.isBlank() || item.amount <= 0L) return@mapNotNull null
            if (item.categoryId !in categoryIds || item.walletId !in walletIds) return@mapNotNull null
            TransactionType.valueOf(item.type)
            item.toEntity()
        }

        val schedules = payload.schedules.mapNotNull { item ->
            if (item.id.isBlank() || item.title.isBlank()) return@mapNotNull null
            item.toEntity()
        }

        val savingsGoals = payload.savingsGoals.mapNotNull { item ->
            if (item.id.isBlank() || item.title.isBlank() || item.targetAmount <= 0L) return@mapNotNull null
            item.toEntity()
        }

        ValidatedBackupData(
            wallets = wallets,
            categories = categories,
            transactions = transactions,
            budgets = budgets,
            quickPresets = quickPresets,
            schedules = schedules,
            savingsGoals = savingsGoals
        )
    }

    fun exportTransactionsCsv(
        transactions: List<TransactionEntity>,
        walletsById: Map<String, WalletEntity>,
        categoriesById: Map<String, CategoryEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Tanggal,Tipe,Nominal,Dompet,Dompet Tujuan,Kategori,Catatan")
        val sorted = transactions
            .filter { it.deletedAt == null }
            .sortedByDescending { it.occurredAt }

        for (tx in sorted) {
            val dateText = Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).format(csvDateFormatter)
            val walletName = walletsById[tx.walletId]?.name ?: "-"
            val targetName = tx.targetWalletId?.let { walletsById[it]?.name } ?: "-"
            val categoryName = if (tx.type == TransactionType.TRANSFER) {
                "Transfer"
            } else {
                tx.categoryId?.let { categoriesById[it]?.name } ?: "Lainnya"
            }
            val row = listOf(
                dateText,
                tx.type.name,
                tx.amount.toString(),
                walletName,
                targetName,
                categoryName,
                tx.note
            ).joinToString(",") { escapeCsvCell(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsvCell(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace("\n", " ")
        val safe = if (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@')) {
            "'$cleaned"
        } else {
            cleaned
        }
        return if (safe.contains(',') || safe.contains('"')) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }
}
