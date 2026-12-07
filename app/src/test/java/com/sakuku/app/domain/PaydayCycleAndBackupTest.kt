package com.sakuku.app.domain

import com.sakuku.app.data.backup.BackupService
import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaydayCycleAndBackupTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun `payday cycle with start day 25 spans previous month 25 to current month 24`() {
        val dec7 = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val cycle = PaydayCycle.calculateCycle(dec7, paydayStartDay = 25, cycleOffset = 0, zoneId = zone)

        assertEquals(LocalDate.of(2026, 11, 25), cycle.startDate)
        assertEquals(LocalDate.of(2026, 12, 24), cycle.endInclusiveDate)
        assertEquals("2026-12", cycle.monthKey)

        val dec28 = ZonedDateTime.of(2026, 12, 28, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val nextCycle = PaydayCycle.calculateCycle(dec28, paydayStartDay = 25, cycleOffset = 0, zoneId = zone)
        assertEquals(LocalDate.of(2026, 12, 25), nextCycle.startDate)
        assertEquals(LocalDate.of(2027, 1, 24), nextCycle.endInclusiveDate)
        assertEquals("2027-01", nextCycle.monthKey)
    }

    @Test
    fun `money formatter formats Indonesian Rupiah and rejects zero or overflow`() {
        assertEquals("Rp 1.250.000", MoneyFormatter.formatRupiah(1_250_000L))
        assertEquals("-Rp 25.000", MoneyFormatter.formatSignedRupiah(25_000L, TransactionType.EXPENSE))
        assertEquals("Rp ••••••", MoneyFormatter.formatRupiah(1_250_000L, showMask = true))
        assertEquals(50_000L, MoneyFormatter.parsePositiveRupiahInput("50.000"))
        assertNull(MoneyFormatter.parsePositiveRupiahInput("0"))
        assertNull(MoneyFormatter.parsePositiveRupiahInput("9999999999999"))
    }

    @Test
    fun `backup service round trips JSON and protects CSV against formula injection`() {
        val now = 1_796_650_000_000L
        val wallets = listOf(WalletEntity("w1", "Tunai", WalletType.CASH, 50_000L, "emerald", "wallet", false, now, now))
        val categories = listOf(CategoryEntity("c1", "Makan", TransactionType.EXPENSE, "food", "amber", 1, true))
        val txs = listOf(
            TransactionEntity("t1", TransactionType.EXPENSE, 15_000L, "w1", null, "c1", "=CMD()", now, now, now)
        )
        val budgets = listOf(BudgetEntity("b1", "c1", "2026-12", 500_000L, now, now))
        val presets = listOf(QuickPresetEntity("p1", "Kopi", TransactionType.EXPENSE, 18_000L, "c1", "w1", "Kopi", 1))

        val rawJson = BackupService.encodeBackupJson(wallets, categories, txs, budgets, presets, exportedAt = now)
        val parsed = BackupService.parseAndValidateBackupJson(rawJson)
        assertTrue(parsed.isSuccess)
        assertEquals(1, parsed.getOrThrow().transactions.size)

        val csv = BackupService.exportTransactionsCsv(txs, wallets.associateBy { it.id }, categories.associateBy { it.id }, zone)
        assertTrue(csv.contains("'=CMD()"))

        val corrupted = rawJson.replace("15000", "0")
        assertTrue(BackupService.parseAndValidateBackupJson(corrupted).isFailure)
    }
}
