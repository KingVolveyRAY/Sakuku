package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.domain.HolidayKind
import com.sakuku.app.domain.IndonesianHolidays
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.ScheduleCalculator
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.DonutProgressRing
import com.sakuku.app.ui.components.EmptyStateView
import com.sakuku.app.ui.components.GlassCircleButton
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.ObserveScrollForDock
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val calLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy", calLocale)
private val dayShortFmt = DateTimeFormatter.ofPattern("EEE, d MMM", calLocale)

@Composable
fun JadwalScreen(
    state: MainUiState,
    onDockCompactChange: (Boolean) -> Unit,
    onAddScheduleForDate: (LocalDate) -> Unit,
    onEditSchedule: (ScheduleEntity) -> Unit,
    onCompleteSchedule: (ScheduleEntity, Boolean) -> Unit,
    onReopenSchedule: (ScheduleEntity) -> Unit,
    onPinToIsland: (ScheduleEntity) -> Unit,
    onToggleHolidays: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val listState = rememberLazyListState()
    ObserveScrollForDock(listState = listState, onDockCompactChange = onDockCompactChange)
    val today = remember { LocalDate.now() }
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }
    var filterBySelectedDay by remember { mutableStateOf(false) }

    val monthLabel = remember(displayedMonth) {
        displayedMonth.atDay(1).format(monthYearFmt)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(calLocale) else it.toString() }
    }
    val holidaysInMonth = remember(displayedMonth) { IndonesianHolidays.forMonth(displayedMonth) }
    val holidaysByDate = remember(displayedMonth) { IndonesianHolidays.byDateMap(displayedMonth) }
    val scheduleDatesSet = remember(state.schedules) {
        state.schedules.map { LocalDate.ofEpochDay(it.dateEpochDay) }.toSet()
    }
    val monthStats = remember(state.schedules, displayedMonth) {
        ScheduleCalculator.computeStats(state.schedules, displayedMonth)
    }

    val visibleSchedules = remember(state.schedules, displayedMonth, selectedDate, filterBySelectedDay) {
        if (filterBySelectedDay) {
            state.schedules.filter { it.dateEpochDay == selectedDate.toEpochDay() }
        } else {
            val start = displayedMonth.atDay(1).toEpochDay()
            val end = displayedMonth.atEndOfMonth().toEpochDay()
            state.schedules.filter { it.dateEpochDay in start..end }
        }
    }

    val calendarCells = remember(displayedMonth) { buildMonthGridCells(displayedMonth) }
    val topPadding = if (state.activeIsland != null) 74.dp else 10.dp

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = SakuKuSpacing.md,
            end = SakuKuSpacing.md,
            top = topPadding,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.md)
    ) {
        // Header row matching Screenshot 1
        item(key = "jadwal_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    GlassCircleButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Tambah jadwal baru",
                        onClick = { onAddScheduleForDate(selectedDate) },
                        size = 44.dp
                    )
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                WordRevealHeading(
                    text = "Jadwal",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = colors.textPrimary
                )
            }
        }

        // Monthly Calendar Glass Card matching Screenshot 1
        item(key = "jadwal_calendar_card") {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Month navigation header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant)
                                .clickable { displayedMonth = displayedMonth.minusMonths(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = "Bulan sebelumnya",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant)
                                    .clickable { displayedMonth = displayedMonth.plusMonths(1) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = "Bulan berikutnya",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(if (filterBySelectedDay) colors.accentBlue else colors.accentBlue.copy(alpha = 0.80f))
                                    .clickable { filterBySelectedDay = !filterBySelectedDay }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Toggle filter hari",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (filterBySelectedDay) "Hari" else "Bulan",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Weekday labels Sen..Min
                    val weekdays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdays.forEachIndexed { idx, dayName ->
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (idx == 6) colors.expense else colors.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar weeks
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        calendarCells.chunked(7).forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { cellDate ->
                                    val inMonth = cellDate.month == displayedMonth.month
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == today
                                    val holiday = if (state.preferences.showIndonesianHolidays) holidaysByDate[cellDate] else null
                                    val hasSchedule = cellDate in scheduleDatesSet
                                    val isSunday = cellDate.dayOfWeek == DayOfWeek.SUNDAY

                                    val cellBg = when {
                                        isSelected -> colors.accentBlue.copy(alpha = 0.24f)
                                        holiday?.kind == HolidayKind.NATIONAL || holiday?.kind == HolidayKind.JOINT_LEAVE ->
                                            colors.expense.copy(alpha = 0.14f)
                                        holiday?.kind == HolidayKind.OBSERVANCE ->
                                            colors.accentPurple.copy(alpha = 0.14f)
                                        else -> Color.Transparent
                                    }
                                    val cellBorder = if (isSelected || isToday) {
                                        BorderStroke(
                                            1.dp,
                                            if (isSelected) colors.accentBlue.copy(alpha = 0.72f)
                                            else colors.textMuted.copy(alpha = 0.45f)
                                        )
                                    } else null

                                    val numColor = when {
                                        !inMonth -> colors.textMuted.copy(alpha = 0.35f)
                                        isSunday || holiday?.kind == HolidayKind.NATIONAL || holiday?.kind == HolidayKind.JOINT_LEAVE ->
                                            colors.expense
                                        else -> colors.textPrimary
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cellBg)
                                            .let { m -> if (cellBorder != null) m.border(cellBorder, RoundedCornerShape(12.dp)) else m }
                                            .clickable {
                                                selectedDate = cellDate
                                                if (!inMonth) {
                                                    displayedMonth = YearMonth.from(cellDate)
                                                }
                                                filterBySelectedDay = true
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = cellDate.dayOfMonth.toString(),
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = numColor
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.height(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasSchedule) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.5.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.accentBlue)
                                                )
                                            }
                                            if (holiday != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (holiday.kind == HolidayKind.OBSERVANCE) colors.accentPurple
                                                            else colors.expense
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Legend row (matches Screenshot 1!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CalendarLegendDot(color = colors.accentBlue, label = "Ada jadwal")
                        CalendarLegendDot(color = colors.expense, label = "Libur / cuti")
                        CalendarLegendDot(color = colors.accentPurple, label = "Perayaan")
                    }

                    // National holidays list for displayed month
                    if (state.preferences.showIndonesianHolidays && holidaysInMonth.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (holiday in holidaysInMonth) {
                                val badgeColor = if (holiday.kind == HolidayKind.OBSERVANCE) {
                                    colors.accentPurple
                                } else {
                                    colors.expense
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(badgeColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = holiday.date.dayOfMonth.toString(),
                                            style = SakuKuNumericStyles.captionAmount,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                    Text(
                                        text = holiday.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = holiday.kind.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border.copy(alpha = 0.65f))

                    // Toggle row matching Screenshot 1 bottom inside calendar card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BeachAccess,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Hari libur nasional",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Dataset lokal Indonesia 2025-2027",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Hari ini",
                                tint = colors.accentBlue,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable {
                                        displayedMonth = YearMonth.now()
                                        selectedDate = today
                                        filterBySelectedDay = false
                                    }
                            )
                            Switch(
                                checked = state.preferences.showIndonesianHolidays,
                                onCheckedChange = onToggleHolidays,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = colors.primary,
                                    checkedThumbColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Attendance / Completion Ratio Glass Card matching bottom of Screenshot 1!
        item(key = "jadwal_ratio_card") {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DonutProgressRing(
                        progress = if (monthStats.totalCount == 0) 0f else monthStats.completionPercent / 100f,
                        color = colors.primary,
                        trackColor = colors.surfaceVariant,
                        size = 56.dp,
                        strokeWidth = 6.dp
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rasio selesai",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        Text(
                            text = "${monthStats.completionPercent}%",
                            style = SakuKuNumericStyles.heroAmount.copy(fontSize = 26.sp),
                            color = colors.textPrimary
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(42.dp),
                        color = colors.border.copy(alpha = 0.7f)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sesi selesai",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        Text(
                            text = "${monthStats.completedCount} / ${monthStats.totalCount}",
                            style = SakuKuNumericStyles.heroAmount.copy(fontSize = 24.sp),
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Schedule list header
        item(key = "jadwal_list_hdr") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val hdrTitle = if (filterBySelectedDay) {
                    "Agenda · ${selectedDate.format(dayShortFmt)}"
                } else {
                    "Agenda $monthLabel"
                }
                WordRevealHeading(
                    text = hdrTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                if (filterBySelectedDay) {
                    Text(
                        text = "Tampilkan bulan",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentBlue,
                        modifier = Modifier
                            .clickable { filterBySelectedDay = false }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (visibleSchedules.isEmpty()) {
            item(key = "jadwal_empty") {
                EmptyStateView(
                    title = if (filterBySelectedDay) "Belum ada jadwal pada tanggal ini" else "Belum ada jadwal di $monthLabel",
                    description = "Atur jadwal kerja, rapat, atau pengingat tagihan agar selalu muncul tepat waktu di Dynamic Island.",
                    icon = Icons.Outlined.CalendarMonth,
                    actionLabel = "Tambah Jadwal",
                    onAction = { onAddScheduleForDate(selectedDate) }
                )
            }
        } else {
            items(visibleSchedules, key = { it.id }) { schedule ->
                ScheduleRowCard(
                    schedule = schedule,
                    privacyBlur = state.preferences.privacyBlurEnabled,
                    onClick = { onEditSchedule(schedule) },
                    onComplete = { withTx -> onCompleteSchedule(schedule, withTx) },
                    onReopen = { onReopenSchedule(schedule) },
                    onPinIsland = { onPinToIsland(schedule) }
                )
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    val colors = SakuKuThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
    }
}

@Composable
fun ScheduleRowCard(
    schedule: ScheduleEntity,
    privacyBlur: Boolean,
    onClick: () -> Unit,
    onComplete: (Boolean) -> Unit,
    onReopen: () -> Unit,
    onPinIsland: () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val date = LocalDate.ofEpochDay(schedule.dateEpochDay)
    val dayShort = date.format(DateTimeFormatter.ofPattern("EEE", calLocale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(calLocale) else it.toString() }
    val timeRange = ScheduleCalculator.formatTimeRange(schedule.startMinute, schedule.endMinute)
    val catLabel = when (schedule.category) {
        ScheduleCategory.WORK -> "Kerja"
        ScheduleCategory.MEETING -> "Rapat"
        ScheduleCategory.BILL -> "Tagihan"
        ScheduleCategory.PERSONAL -> "Pribadi"
    }
    val (statusLabel, statusColor, statusBg) = when (schedule.status) {
        ScheduleStatus.UPCOMING -> Triple("Terjadwal", colors.accentBlue, colors.accentBlueSoft)
        ScheduleStatus.ON_TIME, ScheduleStatus.DONE -> Triple("Tepat", colors.primary, colors.primarySoft)
        ScheduleStatus.LATE -> Triple("Terlambat", colors.warning, colors.warningSoft)
    }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Rounded square date badge matching Screenshot 2
                Column(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceVariant),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dayShort.take(3),
                        fontSize = 11.sp,
                        color = colors.textMuted
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = SakuKuNumericStyles.sectionAmount,
                        color = colors.textPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = schedule.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildString {
                        append(timeRange)
                        append(" · ")
                        append(catLabel)
                        if (schedule.location.isNotBlank()) {
                            append(" · ")
                            append(schedule.location)
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (schedule.amount != null && schedule.amount > 0L) {
                        Text(
                            text = MoneyFormatter.formatRupiah(schedule.amount, privacyBlur),
                            style = SakuKuNumericStyles.captionAmount,
                            color = if (schedule.category == ScheduleCategory.BILL) colors.warning else colors.primary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }

            // Action chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (schedule.status == ScheduleStatus.UPCOMING) {
                    SmallGlassActionPill(
                        label = "Pin Island",
                        icon = Icons.Outlined.NotificationsActive,
                        tint = colors.accentBlue,
                        onClick = onPinIsland,
                        modifier = Modifier.weight(1f)
                    )
                    SmallGlassActionPill(
                        label = if (schedule.amount != null && schedule.amount > 0L) "Selesai + Catat" else "Selesai",
                        icon = Icons.Outlined.Check,
                        tint = colors.primary,
                        onClick = { onComplete(schedule.amount != null && schedule.amount > 0L) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    SmallGlassActionPill(
                        label = "Buka Kembali",
                        icon = Icons.Outlined.Refresh,
                        tint = colors.textMuted,
                        onClick = onReopen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallGlassActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = if (colors.isDark) 0.14f else 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1
        )
    }
}

private fun buildMonthGridCells(month: YearMonth): List<LocalDate> {
    val firstOfMonth = month.atDay(1)
    val shiftBack = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val startDate = firstOfMonth.minusDays(shiftBack.toLong())
    val daysInMonth = month.lengthOfMonth()
    val totalNeeded = shiftBack + daysInMonth
    val totalCells = if (totalNeeded <= 35) 35 else 42
    return (0 until totalCells).map { startDate.plusDays(it.toLong()) }
}
