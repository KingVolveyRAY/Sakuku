package com.sakuku.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CycleRange(
    val startMillis: Long,
    val endExclusiveMillis: Long,
    val monthKey: String,
    val label: String,
    val startDate: LocalDate,
    val endInclusiveDate: LocalDate
)

object PaydayCycle {
    private val indoLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", indoLocale)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", indoLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indoLocale)

    fun clampPaydayStartDay(day: Int): Int = day.coerceIn(1, 28)

    fun calculateCycle(
        referenceMillis: Long,
        paydayStartDay: Int,
        cycleOffset: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CycleRange {
        val safeDay = clampPaydayStartDay(paydayStartDay)
        val refDate = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()

        val baseMonth = if (safeDay == 1) {
            YearMonth.from(refDate)
        } else {
            // If today is >= paydayStartDay (e.g. 25 Nov), this cycle anchors to next month (Dec) as primary spending month.
            if (refDate.dayOfMonth >= safeDay) {
                YearMonth.from(refDate).plusMonths(1)
            } else {
                YearMonth.from(refDate)
            }
        }

        val targetAnchorMonth = baseMonth.plusMonths(cycleOffset.toLong())

        val startDate = if (safeDay == 1) {
            targetAnchorMonth.atDay(1)
        } else {
            targetAnchorMonth.minusMonths(1).atDay(safeDay)
        }

        val endExclusiveDate = if (safeDay == 1) {
            targetAnchorMonth.plusMonths(1).atDay(1)
        } else {
            targetAnchorMonth.atDay(safeDay)
        }

        val endInclusiveDate = endExclusiveDate.minusDays(1)
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endExclusiveMillis = endExclusiveDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthKey = targetAnchorMonth.toString() // YYYY-MM

        val label = if (safeDay == 1) {
            targetAnchorMonth.atDay(1).format(monthYearFormatter)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(indoLocale) else it.toString() }
        } else if (startDate.year == endInclusiveDate.year) {
            "${startDate.format(shortDateFormatter)} - ${endInclusiveDate.format(fullDateFormatter)}"
        } else {
            "${startDate.format(fullDateFormatter)} - ${endInclusiveDate.format(fullDateFormatter)}"
        }

        return CycleRange(
            startMillis = startMillis,
            endExclusiveMillis = endExclusiveMillis,
            monthKey = monthKey,
            label = label,
            startDate = startDate,
            endInclusiveDate = endInclusiveDate
        )
    }
}
