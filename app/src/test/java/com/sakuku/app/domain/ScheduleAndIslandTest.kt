package com.sakuku.app.domain

import com.sakuku.app.data.backup.BackupService
import com.sakuku.app.data.local.DefaultSeedData
import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.notification.DynamicIslandPayloadBuilder
import com.sakuku.app.ui.components.DayTimePhase
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleAndIslandTest {

    @Test
    fun indonesianHolidays_december2026IncludesChristmasAndNewYearEve() {
        val list = IndonesianHolidays.forMonth(YearMonth.of(2026, 12))
        assertEquals(3, list.size)
        assertTrue(list.any { it.date == LocalDate.of(2026, 12, 24) && it.kind == HolidayKind.JOINT_LEAVE })
        assertTrue(list.any { it.date == LocalDate.of(2026, 12, 25) && it.kind == HolidayKind.NATIONAL })
        assertTrue(list.any { it.date == LocalDate.of(2026, 12, 31) && it.kind == HolidayKind.OBSERVANCE })
    }

    @Test
    fun scheduleStats_computesCompletionAndOnTimeRatio() {
        val dec12 = LocalDate.of(2026, 12, 12).toEpochDay()
        val items = listOf(
            ScheduleEntity("s1", "Shift Pagi", ScheduleCategory.WORK, dec12, 480, 960, status = ScheduleStatus.ON_TIME, createdAt = 1L, updatedAt = 1L),
            ScheduleEntity("s2", "Rapat Sprint", ScheduleCategory.MEETING, dec12, 600, 660, status = ScheduleStatus.ON_TIME, createdAt = 1L, updatedAt = 1L),
            ScheduleEntity("s3", "Bayar Listrik", ScheduleCategory.BILL, dec12, 720, 750, amount = 350_000L, status = ScheduleStatus.UPCOMING, createdAt = 1L, updatedAt = 1L),
            ScheduleEntity("s4", "Evaluasi", ScheduleCategory.WORK, dec12, 900, 960, status = ScheduleStatus.LATE, createdAt = 1L, updatedAt = 1L)
        )
        val stats = ScheduleCalculator.computeStats(items, YearMonth.of(2026, 12))
        assertEquals(4, stats.totalCount)
        assertEquals(3, stats.completedCount)
        assertEquals(2, stats.onTimeCount)
        assertEquals(1, stats.lateCount)
        assertEquals(75, stats.completionPercent)
        assertEquals(66, stats.onTimePercent)
        assertEquals(350_000L, stats.unpaidBillsAmount)
    }

    @Test
    fun savingsGoalProgress_calculatesPercentageAndRemaining() {
        val goals = listOf(
            SavingsGoalEntity("g1", "Dana Darurat", targetAmount = 10_000_000L, currentAmount = 4_500_000L, createdAt = 1L, updatedAt = 1L),
            SavingsGoalEntity("g2", "Laptop", targetAmount = 5_000_000L, currentAmount = 6_000_000L, createdAt = 2L, updatedAt = 2L)
        )
        val progress = ScheduleCalculator.computeSavingsProgress(goals)
        assertEquals(45, progress[0].percentage)
        assertEquals(5_500_000L, progress[0].remainingAmount)
        assertEquals(100, progress[1].percentage)
        assertEquals(0L, progress[1].remainingAmount)
    }

    @Test
    fun backupService_supportsV2RoundTripAndV1BackwardCompat() {
        val now = 1_700_000_000_000L
        val wallets = DefaultSeedData.wallets(now)
        val categories = DefaultSeedData.categories()
        val schedules = listOf(
            ScheduleEntity("s1", "Shift Pagi", ScheduleCategory.WORK, LocalDate.of(2026, 12, 12).toEpochDay(), 540, 1020, createdAt = now, updatedAt = now)
        )
        val goals = listOf(
            SavingsGoalEntity("g1", "Tabungan Nikah", 20_000_000L, 2_000_000L, createdAt = now, updatedAt = now)
        )

        val encodedV2 = BackupService.encodeBackupJson(
            wallets = wallets,
            categories = categories,
            transactions = emptyList(),
            budgets = emptyList(),
            quickPresets = emptyList(),
            schedules = schedules,
            savingsGoals = goals,
            exportedAt = now
        )
        val parsedV2 = BackupService.parseAndValidateBackupJson(encodedV2).getOrThrow()
        assertEquals(1, parsedV2.schedules.size)
        assertEquals("Shift Pagi", parsedV2.schedules.first().title)
        assertEquals(1, parsedV2.savingsGoals.size)
        assertEquals("Tabungan Nikah", parsedV2.savingsGoals.first().title)

        // Simulate legacy v1 backup JSON without schedules or savingsGoals
        val legacyV1 = encodedV2
            .replace("\"schemaVersion\": 2", "\"schemaVersion\": 1")
            .replace("\"schedules\":", "\"ignored_schedules\":")
            .replace("\"savingsGoals\":", "\"ignored_goals\":")
        val parsedV1 = BackupService.parseAndValidateBackupJson(legacyV1).getOrThrow()
        assertEquals(wallets.size, parsedV1.wallets.size)
        assertTrue(parsedV1.schedules.isEmpty())
        assertTrue(parsedV1.savingsGoals.isEmpty())
    }

    @Test
    fun hyperOsPayloadBuilder_producesValidSuperIslandJson() {
        val raw = DynamicIslandPayloadBuilder.buildHyperOsFocusParamJson(
            title = "Rapat Produk",
            subtitle = "09:00 - 10:00 · Kantor",
            shortChip = "15m",
            targetMillis = System.currentTimeMillis() + 900_000L,
            progressPercent = 40
        )
        val obj = Json.parseToJsonElement(raw).jsonObject
        assertEquals("1", obj["protocol"]?.jsonPrimitive?.content)
        val paramV2 = obj["param_v2"]?.jsonObject
        assertNotNull(paramV2)
        val island = paramV2!!["param_island"]?.jsonObject
        assertNotNull(island)
        val small = island!!["smallIslandArea"]?.jsonObject
            ?.get("combinePicInfo")?.jsonObject
            ?.get("title")?.jsonPrimitive?.content
        assertEquals("15m", small)
    }

    @Test
    fun dayTimePhase_mapsAllHoursToAccurateAtmosphere() {
        assertEquals(DayTimePhase.MORNING, DayTimePhase.fromHour(5))
        assertEquals(DayTimePhase.MORNING, DayTimePhase.fromHour(10))
        assertEquals(DayTimePhase.NOON, DayTimePhase.fromHour(11))
        assertEquals(DayTimePhase.NOON, DayTimePhase.fromHour(14))
        assertEquals(DayTimePhase.EVENING, DayTimePhase.fromHour(15))
        assertEquals(DayTimePhase.EVENING, DayTimePhase.fromHour(17))
        assertEquals(DayTimePhase.NIGHT, DayTimePhase.fromHour(18))
        assertEquals(DayTimePhase.NIGHT, DayTimePhase.fromHour(21))
        assertEquals(DayTimePhase.NIGHT, DayTimePhase.fromHour(0))
        assertEquals(DayTimePhase.NIGHT, DayTimePhase.fromHour(4))
    }
}
