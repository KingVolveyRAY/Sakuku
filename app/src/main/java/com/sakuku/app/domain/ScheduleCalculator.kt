package com.sakuku.app.domain

import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

data class ScheduleStats(
    val totalCount: Int,
    val completedCount: Int,
    val onTimeCount: Int,
    val lateCount: Int,
    val upcomingCount: Int,
    val completionPercent: Int,
    val onTimePercent: Int,
    val monthSessions: Int,
    val expectedIncomeOrBills: Long,
    val unpaidBillsAmount: Long
)

data class SavingsGoalProgress(
    val goal: SavingsGoalEntity,
    val percentage: Int,
    val remainingAmount: Long
)

object ScheduleCalculator {

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val safe = minuteOfDay.coerceIn(0, 1439)
        val h = safe / 60
        val m = safe % 60
        return "%02d:%02d".format(h, m)
    }

    fun formatTimeRange(startMinute: Int, endMinute: Int): String {
        return "${formatMinuteOfDay(startMinute)} - ${formatMinuteOfDay(endMinute)}"
    }

    fun scheduleStartMillis(schedule: ScheduleEntity, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val date = LocalDate.ofEpochDay(schedule.dateEpochDay)
        val time = LocalTime.of((schedule.startMinute / 60).coerceIn(0, 23), (schedule.startMinute % 60).coerceIn(0, 59))
        return date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun scheduleReminderMillis(schedule: ScheduleEntity, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        if (schedule.reminderMinutesBefore < 0) return null
        val startMs = scheduleStartMillis(schedule, zoneId)
        return startMs - schedule.reminderMinutesBefore * 60_000L
    }

    fun computeStats(
        schedules: List<ScheduleEntity>,
        month: YearMonth = YearMonth.now()
    ): ScheduleStats {
        val total = schedules.size
        val completed = schedules.count {
            it.status == ScheduleStatus.ON_TIME || it.status == ScheduleStatus.LATE || it.status == ScheduleStatus.DONE
        }
        val onTime = schedules.count { it.status == ScheduleStatus.ON_TIME || it.status == ScheduleStatus.DONE }
        val late = schedules.count { it.status == ScheduleStatus.LATE }
        val upcoming = schedules.count { it.status == ScheduleStatus.UPCOMING }

        val completionPct = if (total == 0) 0 else ((completed * 100.0) / total).toInt().coerceIn(0, 100)
        val onTimePct = if (completed == 0) 100 else ((onTime * 100.0) / completed).toInt().coerceIn(0, 100)

        val monthStart = month.atDay(1).toEpochDay()
        val monthEnd = month.atEndOfMonth().toEpochDay()
        val monthList = schedules.filter { it.dateEpochDay in monthStart..monthEnd }
        val expectedSum = monthList.mapNotNull { it.amount }.sum()
        val unpaidBills = schedules
            .filter { it.category == ScheduleCategory.BILL && it.status == ScheduleStatus.UPCOMING }
            .mapNotNull { it.amount }
            .sum()

        return ScheduleStats(
            totalCount = total,
            completedCount = completed,
            onTimeCount = onTime,
            lateCount = late,
            upcomingCount = upcoming,
            completionPercent = completionPct,
            onTimePercent = onTimePct,
            monthSessions = monthList.size,
            expectedIncomeOrBills = expectedSum,
            unpaidBillsAmount = unpaidBills
        )
    }

    fun findNextUpcoming(
        schedules: List<ScheduleEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ScheduleEntity? {
        val todayEpoch = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().toEpochDay()
        return schedules
            .filter { it.status == ScheduleStatus.UPCOMING && it.dateEpochDay >= todayEpoch }
            .sortedWith(compareBy<ScheduleEntity> { it.dateEpochDay }.thenBy { it.startMinute })
            .firstOrNull { scheduleStartMillis(it, zoneId) >= nowMillis - 3_600_000L }
            ?: schedules
                .filter { it.status == ScheduleStatus.UPCOMING }
                .sortedWith(compareBy<ScheduleEntity> { it.dateEpochDay }.thenBy { it.startMinute })
                .firstOrNull()
    }

    fun computeCountdownChipText(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((targetMillis - nowMillis) / 60_000L).toInt()
        return when {
            diffMin <= 0 -> "Mulai"
            diffMin < 60 -> "${diffMin}m"
            diffMin < 1440 -> "${diffMin / 60}j"
            else -> "${diffMin / 1440}h"
        }
    }

    fun computeCountdownReadable(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((targetMillis - nowMillis) / 60_000L).toInt()
        return when {
            diffMin <= 0 -> "Sedang berlangsung"
            diffMin < 60 -> "$diffMin menit lagi"
            diffMin < 1440 -> {
                val h = diffMin / 60
                val m = diffMin % 60
                if (m == 0) "$h jam lagi" else "$h jam $m menit lagi"
            }
            else -> "${diffMin / 1440} hari lagi"
        }
    }

    fun computeSavingsProgress(goals: List<SavingsGoalEntity>): List<SavingsGoalProgress> {
        return goals.map { goal ->
            val pct = if (goal.targetAmount <= 0L) 0 else ((goal.currentAmount * 100.0) / goal.targetAmount).toInt().coerceIn(0, 100)
            val rem = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0L)
            SavingsGoalProgress(goal = goal, percentage = pct, remainingAmount = rem)
        }
    }
}
