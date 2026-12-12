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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.domain.BudgetAlertLevel
import com.sakuku.app.domain.BudgetProgressItem
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.ScheduleCalculator
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.RiwayatSegment
import com.sakuku.app.ui.components.CategoryBreakdownCard
import com.sakuku.app.ui.components.EmptyStateView
import com.sakuku.app.ui.components.GlassCircleButton
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.ObserveScrollForDock
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val histLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", histLocale)
private val monthHeaderFmt = DateTimeFormatter.ofPattern("MMMM yyyy", histLocale)
private val dayNameShortFmt = DateTimeFormatter.ofPattern("EEE", histLocale)
private val timeShortFmt = DateTimeFormatter.ofPattern("HH:mm", histLocale)

@Composable
fun RiwayatScreen(
    state: MainUiState,
    activeSegment: RiwayatSegment,
    onDockCompactChange: (Boolean) -> Unit,
    onSelectSegment: (RiwayatSegment) -> Unit,
    onShiftCycle: (Int) -> Unit,
    onResetCycle: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenNewTransaction: () -> Unit,
    onSaveBudget: (categoryId: String, limitAmount: Long) -> Unit,
    onDeleteBudget: (budgetId: String) -> Unit,
    onSaveSavingsGoal: (id: String?, title: String, target: Long, current: Long) -> Unit,
    onTopUpSavingsGoal: (SavingsGoalEntity, Long) -> Unit,
    onDeleteSavingsGoal: (String) -> Unit,
    onEditSchedule: (ScheduleEntity) -> Unit,
    onOpenNewSchedule: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val blur = state.preferences.privacyBlurEnabled
    val listState = rememberLazyListState()
    ObserveScrollForDock(listState = listState, onDockCompactChange = onDockCompactChange)
    var visibleTxLimit by rememberSaveable(state.cycleOffset, activeSegment) { mutableIntStateOf(15) }
    val walletsById = state.walletsWithBalance.associateBy { it.wallet.id }
    val categoriesById = state.categories.associateBy { it.id }
    val expenseCategories = remember(state.categories) {
        state.categories.filter { it.type == TransactionType.EXPENSE }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedWalletId by rememberSaveable { mutableStateOf<String?>(null) }
    var scheduleStatusFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, ON_TIME, LATE

    var showBudgetDialog by remember { mutableStateOf(false) }
    var dialogCategoryId by remember { mutableStateOf(expenseCategories.firstOrNull()?.id ?: "") }
    var dialogLimitDigits by remember { mutableStateOf("") }
    var dialogBudgetErr by remember { mutableStateOf<String?>(null) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var topUpGoalTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    fun openBudgetEditor(existing: BudgetProgressItem?) {
        dialogCategoryId = existing?.category?.id ?: expenseCategories.firstOrNull()?.id.orEmpty()
        dialogLimitDigits = existing?.budget?.limitAmount?.toString() ?: ""
        dialogBudgetErr = null
        showBudgetDialog = true
    }

    val selectedType = selectedTypeName?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }

    val filteredTransactions = remember(
        state.cycleTransactions, searchQuery, selectedType, selectedWalletId, categoriesById, walletsById
    ) {
        val q = searchQuery.trim().lowercase()
        state.cycleTransactions.filter { tx ->
            if (selectedType != null && tx.type != selectedType) return@filter false
            if (selectedWalletId != null && tx.walletId != selectedWalletId && tx.targetWalletId != selectedWalletId) {
                return@filter false
            }
            if (q.isNotEmpty()) {
                val catName = tx.categoryId?.let { categoriesById[it]?.name } ?: "Pindah Saldo"
                val walletName = walletsById[tx.walletId]?.wallet?.name ?: ""
                if (!(tx.note.lowercase().contains(q) || catName.lowercase().contains(q) || walletName.lowercase().contains(q))) {
                    return@filter false
                }
            }
            true
        }
    }

    val visibleFilteredTxs = remember(filteredTransactions, visibleTxLimit) {
        filteredTransactions.take(visibleTxLimit)
    }

    val groupedTxs = remember(visibleFilteredTxs) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        visibleFilteredTxs.groupBy { tx ->
            Instant.ofEpochMilli(tx.occurredAt).atZone(zone).toLocalDate()
        }.entries.map { (date, list) ->
            val label = when (date) {
                today -> "Hari Ini"
                today.minusDays(1) -> "Kemarin"
                else -> date.format(dayHeaderFmt)
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(histLocale) else it.toString() }
            }
            Triple(date.toString(), label, list)
        }
    }

    val filteredSchedules = remember(state.schedules, searchQuery, scheduleStatusFilter) {
        val q = searchQuery.trim().lowercase()
        state.schedules
            .sortedWith(compareByDescending<ScheduleEntity> { it.dateEpochDay }.thenByDescending { it.startMinute })
            .filter { item ->
                when (scheduleStatusFilter) {
                    "ON_TIME" -> item.status == ScheduleStatus.ON_TIME || item.status == ScheduleStatus.DONE
                    "LATE" -> item.status == ScheduleStatus.LATE
                    else -> true
                }
            }
            .filter { item ->
                if (q.isEmpty()) true
                else item.title.lowercase().contains(q) ||
                    item.location.lowercase().contains(q) ||
                    item.note.lowercase().contains(q)
            }
    }

    val groupedSchedules = remember(filteredSchedules) {
        filteredSchedules.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) }
            .entries.map { (ym, list) ->
                val label = ym.atDay(1).format(monthHeaderFmt)
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(histLocale) else it.toString() }
                Triple(ym.toString(), "$label · ${list.size} sesi", list)
            }
    }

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Top circular glass action buttons (Screenshot 2)
        item(key = "riwayat_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleButton(
                        icon = Icons.AutoMirrored.Outlined.TrendingUp,
                        contentDescription = "Buka Anggaran & Statistik",
                        onClick = { onSelectSegment(RiwayatSegment.ANGGARAN) },
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassCircleButton(
                        icon = Icons.Outlined.Download,
                        contentDescription = "Export CSV Transaksi",
                        onClick = onExportCsv,
                        size = 44.dp
                    )
                }
                Text(
                    text = state.activeCycle.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                WordRevealHeading(
                    text = "Riwayat",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = colors.textPrimary
                )
            }
        }

        // Top 3-Segment Frosted Glass Pill Switch (exact Screenshot 2 aesthetic!)
        item(key = "riwayat_segments") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceVariant)
                    .border(BorderStroke(1.dp, colors.glassRimTop.copy(alpha = 0.16f)), RoundedCornerShape(24.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RiwayatSegment.entries.forEach { seg ->
                    val active = activeSegment == seg
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (active) {
                                    if (colors.isDark) Color(0xFF475569).copy(alpha = 0.72f)
                                    else Color.White
                                } else Color.Transparent
                            )
                            .clickable { onSelectSegment(seg) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = seg.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.textPrimary else colors.textMuted
                        )
                    }
                }
            }
        }

        when (activeSegment) {
            RiwayatSegment.TRANSAKSI -> {
                item(key = "tx_cycle") {
                    CycleHeaderBar(
                        cycleLabel = state.activeCycle.label,
                        isCurrentCycle = state.cycleOffset == 0,
                        onPrev = { onShiftCycle(-1) },
                        onNext = { onShiftCycle(1) },
                        onReset = onResetCycle
                    )
                }

                item(key = "tx_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari catatan, kategori, atau dompet") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item(key = "tx_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedType == null,
                                    onClick = { selectedTypeName = null },
                                    label = { Text("Semua") },
                                    modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accentBlueSoft,
                                        selectedLabelColor = colors.accentBlue
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedType == TransactionType.EXPENSE,
                                    onClick = {
                                        selectedTypeName = if (selectedType == TransactionType.EXPENSE) null else TransactionType.EXPENSE.name
                                    },
                                    label = { Text("Keluar") },
                                    modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.expenseSoft,
                                        selectedLabelColor = colors.expense
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedType == TransactionType.INCOME,
                                    onClick = {
                                        selectedTypeName = if (selectedType == TransactionType.INCOME) null else TransactionType.INCOME.name
                                    },
                                    label = { Text("Masuk") },
                                    modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.incomeSoft,
                                        selectedLabelColor = colors.income
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedType == TransactionType.TRANSFER,
                                    onClick = {
                                        selectedTypeName = if (selectedType == TransactionType.TRANSFER) null else TransactionType.TRANSFER.name
                                    },
                                    label = { Text("Transfer") },
                                    modifier = Modifier.defaultMinSize(minHeight = 42.dp)
                                )
                            }
                            items(state.walletsWithBalance.filter { !it.wallet.isArchived }, key = { it.wallet.id }) { item ->
                                FilterChip(
                                    selected = selectedWalletId == item.wallet.id,
                                    onClick = {
                                        selectedWalletId = if (selectedWalletId == item.wallet.id) null else item.wallet.id
                                    },
                                    label = { Text(item.wallet.name) },
                                    modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primarySoft,
                                        selectedLabelColor = colors.primary
                                    )
                                )
                            }
                        }
                    }
                }

                item(key = "tx_summary_line") {
                    val netFiltered = filteredTransactions.sumOf { tx ->
                        when (tx.type) {
                            TransactionType.INCOME -> tx.amount
                            TransactionType.EXPENSE -> -tx.amount
                            TransactionType.TRANSFER -> 0L
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredTransactions.size} transaksi di periode ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        Text(
                            text = "Netto ${MoneyFormatter.formatRupiah(netFiltered, blur)}",
                            style = SakuKuNumericStyles.captionAmount,
                            color = if (netFiltered >= 0) colors.income else colors.expense
                        )
                    }
                }

                if (filteredTransactions.isEmpty()) {
                    item(key = "tx_empty") {
                        val hasFilters = searchQuery.isNotBlank() || selectedType != null || selectedWalletId != null
                        EmptyStateView(
                            title = if (hasFilters) "Tidak ada transaksi yang cocok" else "Belum ada transaksi di periode ini",
                            description = if (hasFilters) {
                                "Ubah kata kunci pencarian atau reset filter untuk melihat seluruh catatan."
                            } else {
                                "Mulai catat pemasukan atau pengeluaran agar riwayat keuangan tersimpan rapi."
                            },
                            actionLabel = if (hasFilters) "Reset Filter" else "Tambah Transaksi",
                            onAction = {
                                if (hasFilters) {
                                    searchQuery = ""
                                    selectedTypeName = null
                                    selectedWalletId = null
                                } else {
                                    onOpenNewTransaction()
                                }
                            }
                        )
                    }
                } else {
                    for ((dateKey, dateLabel, itemsInDay) in groupedTxs) {
                        item(key = "tx_hdr_$dateKey") {
                            Text(
                                text = "$dateLabel · ${itemsInDay.size} catatan",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        item(key = "tx_grp_$dateKey") {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    itemsInDay.forEachIndexed { idx, tx ->
                                        CompactTransactionLine(
                                            tx = tx,
                                            walletName = walletsById[tx.walletId]?.wallet?.name ?: "-",
                                            targetWalletName = tx.targetWalletId?.let { walletsById[it]?.wallet?.name },
                                            categoryName = tx.categoryId?.let { categoriesById[it]?.name },
                                            iconKey = if (tx.type == TransactionType.TRANSFER) "transfer" else (tx.categoryId?.let { categoriesById[it]?.iconKey } ?: "other"),
                                            privacyBlur = blur,
                                            onClick = { onEditTransaction(tx) }
                                        )
                                        if (idx < itemsInDay.lastIndex) {
                                            HorizontalDivider(
                                                color = colors.border.copy(alpha = 0.45f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (filteredTransactions.size > visibleTxLimit) {
                        item(key = "tx_load_more") {
                            val remaining = filteredTransactions.size - visibleTxLimit
                            OutlinedButton(
                                onClick = { visibleTxLimit += 15 },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                            ) {
                                Text("Tampilkan lebih banyak ($remaining lagi)")
                            }
                        }
                    }
                }
            }

            RiwayatSegment.ANGGARAN -> {
                item(key = "bud_cycle") {
                    CycleHeaderBar(
                        cycleLabel = state.activeCycle.label,
                        isCurrentCycle = state.cycleOffset == 0,
                        onPrev = { onShiftCycle(-1) },
                        onNext = { onShiftCycle(1) },
                        onReset = onResetCycle
                    )
                }

                // Savings Goals Section inside Anggaran & Target
                item(key = "goals_hdr") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WordRevealHeading(
                            text = "Target Tabungan",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        OutlinedButton(
                            onClick = {
                                editingGoal = null
                                showGoalDialog = true
                            },
                            shape = RoundedCornerShape(SakuKuRadius.input),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Target Baru")
                        }
                    }
                }

                if (state.savingsGoals.isEmpty()) {
                    item(key = "goals_empty") {
                        EmptyStateView(
                            title = "Belum ada target tabungan",
                            description = "Buat celengan tujuan seperti Dana Darurat, Laptop, atau Liburan dan pantau progresnya.",
                            icon = Icons.Outlined.Savings,
                            actionLabel = "Buat Target Pertama",
                            onAction = {
                                editingGoal = null
                                showGoalDialog = true
                            }
                        )
                    }
                } else {
                    items(state.savingsGoals, key = { "goal_${it.goal.id}" }) { item ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            onClick = { topUpGoalTarget = item.goal }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Savings,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.goal.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "Terkumpul ${item.percentage}% · Sisa ${MoneyFormatter.formatRupiah(item.remainingAmount, blur)}",
                                            style = SakuKuNumericStyles.captionAmount,
                                            color = colors.textMuted
                                        )
                                    }
                                    TextButton(onClick = { topUpGoalTarget = item.goal }) {
                                        Text("+ Tabung", color = colors.primary)
                                    }
                                    IconButton(onClick = { onDeleteSavingsGoal(item.goal.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus target ${item.goal.title}",
                                            tint = colors.textMuted
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                                    color = colors.primary,
                                    trackColor = colors.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = MoneyFormatter.formatRupiah(item.goal.currentAmount, blur),
                                        style = SakuKuNumericStyles.captionAmount,
                                        color = colors.primary
                                    )
                                    Text(
                                        text = "Target ${MoneyFormatter.formatRupiah(item.goal.targetAmount, blur)}",
                                        style = SakuKuNumericStyles.captionAmount,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.expenseBreakdown.isNotEmpty()) {
                    item(key = "bud_breakdown") {
                        CategoryBreakdownCard(items = state.expenseBreakdown, privacyBlur = blur)
                    }
                }

                item(key = "bud_list_hdr") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WordRevealHeading(
                            text = "Anggaran per Kategori",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        OutlinedButton(
                            onClick = { openBudgetEditor(null) },
                            enabled = expenseCategories.isNotEmpty(),
                            shape = RoundedCornerShape(SakuKuRadius.input),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Atur Batas")
                        }
                    }
                }

                if (state.budgetProgress.isEmpty()) {
                    item(key = "bud_empty") {
                        EmptyStateView(
                            title = "Belum ada anggaran di siklus ini",
                            description = "Pasang batas belanja per kategori agar mendapat peringatan saat mendekati 80%.",
                            icon = Icons.Outlined.PieChartOutline,
                            actionLabel = "Buat Anggaran Pertama",
                            onAction = { openBudgetEditor(null) }
                        )
                    }
                } else {
                    items(state.budgetProgress, key = { "bud_${it.budget.id}" }) { item ->
                        BudgetCompactCard(
                            item = item,
                            privacyBlur = blur,
                            onClick = { openBudgetEditor(item) },
                            onDelete = { onDeleteBudget(item.budget.id) }
                        )
                    }
                }
            }

            RiwayatSegment.JADWAL -> {
                item(key = "sched_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari jadwal, lokasi, atau catatan") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Secondary pill switch matching Screenshot 2 (`Semua` | `Tepat waktu` | `Terlambat`)
                item(key = "sched_pill_filter") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        val opts = listOf("ALL" to "Semua", "ON_TIME" to "Tepat waktu", "LATE" to "Terlambat")
                        opts.forEach { (key, label) ->
                            val selected = scheduleStatusFilter == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (selected) {
                                            if (colors.isDark) Color(0xFF283553) else Color.White
                                        } else Color.Transparent
                                    )
                                    .clickable { scheduleStatusFilter = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) colors.textPrimary else colors.textMuted
                                )
                            }
                        }
                    }
                }

                item(key = "sched_summary") {
                    Text(
                        text = "${filteredSchedules.size} dari ${state.schedules.size} jadwal · ${state.scheduleStats.lateCount} terlambat",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (groupedSchedules.isEmpty()) {
                    item(key = "sched_hist_empty") {
                        EmptyStateView(
                            title = "Belum ada riwayat jadwal",
                            description = "Jadwal kerja, rapat, dan pengingat tagihan Anda akan terekam rapi per bulan di sini.",
                            icon = Icons.Outlined.CalendarMonth,
                            actionLabel = "Tambah Jadwal",
                            onAction = onOpenNewSchedule
                        )
                    }
                } else {
                    for ((monthKey, headerLabel, itemsInMonth) in groupedSchedules) {
                        item(key = "shdr_$monthKey") {
                            Text(
                                text = headerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        item(key = "sgrp_$monthKey") {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    itemsInMonth.forEachIndexed { idx, sched ->
                                        val date = LocalDate.ofEpochDay(sched.dateEpochDay)
                                        val dayShort = date.format(dayNameShortFmt)
                                            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(histLocale) else it.toString() }
                                        val (pillText, pillColor, pillBg) = when (sched.status) {
                                            ScheduleStatus.ON_TIME, ScheduleStatus.DONE -> Triple("Tepat", colors.primary, colors.primarySoft)
                                            ScheduleStatus.LATE -> Triple("Terlambat", colors.warning, colors.warningSoft)
                                            ScheduleStatus.UPCOMING -> Triple("Terjadwal", colors.accentBlue, colors.accentBlueSoft)
                                        }
                                        val subText = if (sched.completedAt != null) {
                                            val doneTime = Instant.ofEpochMilli(sched.completedAt)
                                                .atZone(ZoneId.systemDefault())
                                                .format(timeShortFmt)
                                            "Selesai $doneTime"
                                        } else {
                                            ScheduleCalculator.formatTimeRange(sched.startMinute, sched.endMinute)
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onEditSchedule(sched) }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(colors.surfaceVariant),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(text = dayShort.take(3), fontSize = 11.sp, color = colors.textMuted)
                                                Text(
                                                    text = date.dayOfMonth.toString(),
                                                    style = SakuKuNumericStyles.sectionAmount,
                                                    color = colors.textPrimary
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sched.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = colors.textPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (sched.location.isNotBlank()) "$subText · ${sched.location}" else subText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(pillBg)
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = pillText,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = pillColor
                                                )
                                            }
                                        }
                                        if (idx < itemsInMonth.lastIndex) {
                                            HorizontalDivider(
                                                color = colors.border.copy(alpha = 0.5f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Add/Edit Budget
    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Atur Anggaran Kategori") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(expenseCategories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = dialogCategoryId == cat.id,
                                onClick = { dialogCategoryId = cat.id },
                                label = { Text(cat.name) },
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = dialogLimitDigits,
                        onValueChange = {
                            dialogLimitDigits = MoneyFormatter.sanitizeDigits(it)
                            dialogBudgetErr = null
                        },
                        label = { Text("Batas Anggaran (Rp)") },
                        isError = dialogBudgetErr != null,
                        supportingText = {
                            val parsed = MoneyFormatter.parsePositiveRupiahInput(dialogLimitDigits)
                            if (dialogBudgetErr != null) Text(dialogBudgetErr!!, color = colors.expense)
                            else if (parsed != null) Text(MoneyFormatter.formatRupiah(parsed))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = MoneyFormatter.parsePositiveRupiahInput(dialogLimitDigits)
                        if (dialogCategoryId.isBlank()) dialogBudgetErr = "Pilih kategori terlebih dahulu"
                        else if (parsed == null) dialogBudgetErr = "Nominal batas harus lebih dari Rp 0"
                        else {
                            onSaveBudget(dialogCategoryId, parsed)
                            showBudgetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text("Batal") } }
        )
    }

    // Dialog: Create Savings Goal
    if (showGoalDialog) {
        var goalTitle by remember { mutableStateOf(editingGoal?.title ?: "") }
        var targetDigits by remember { mutableStateOf(editingGoal?.targetAmount?.toString() ?: "") }
        var currentDigits by remember { mutableStateOf((editingGoal?.currentAmount ?: 0L).toString()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "Target Tabungan Baru" else "Ubah Target") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it.take(40); err = null },
                        label = { Text("Nama Target") },
                        placeholder = { Text("Contoh: Dana Darurat / Gadget") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetDigits,
                        onValueChange = { targetDigits = MoneyFormatter.sanitizeDigits(it); err = null },
                        label = { Text("Target Dana (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            MoneyFormatter.parsePositiveRupiahInput(targetDigits)?.let { Text(MoneyFormatter.formatRupiah(it)) }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = currentDigits,
                        onValueChange = { currentDigits = it.filter { c -> c.isDigit() }.take(12) },
                        label = { Text("Saldo Terkumpul Saat Ini (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = colors.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = MoneyFormatter.parsePositiveRupiahInput(targetDigits)
                        if (goalTitle.isBlank()) err = "Nama target wajib diisi"
                        else if (target == null) err = "Target dana harus lebih dari Rp 0"
                        else {
                            onSaveSavingsGoal(editingGoal?.id, goalTitle.trim(), target, currentDigits.toLongOrNull() ?: 0L)
                            showGoalDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("Batal") } }
        )
    }

    // Dialog: Top Up Savings Goal
    val topUpTarget = topUpGoalTarget
    if (topUpTarget != null) {
        var addDigits by remember(topUpTarget.id) { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { topUpGoalTarget = null },
            title = { Text("Tabung ke ${topUpTarget.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Terkumpul saat ini: ${MoneyFormatter.formatRupiah(topUpTarget.currentAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    OutlinedTextField(
                        value = addDigits,
                        onValueChange = { addDigits = MoneyFormatter.sanitizeDigits(it); err = null },
                        label = { Text("Nominal Tambah (Rp)") },
                        placeholder = { Text("Contoh: 100000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = err != null,
                        supportingText = {
                            if (err != null) Text(err!!, color = colors.expense)
                            else MoneyFormatter.parsePositiveRupiahInput(addDigits)?.let { Text(MoneyFormatter.formatRupiah(it)) }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = MoneyFormatter.parsePositiveRupiahInput(addDigits)
                        if (parsed == null) err = "Masukkan nominal lebih dari Rp 0"
                        else {
                            onTopUpSavingsGoal(topUpTarget, parsed)
                            topUpGoalTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) { Text("Tambah") }
            },
            dismissButton = { TextButton(onClick = { topUpGoalTarget = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun BudgetCompactCard(
    item: BudgetProgressItem,
    privacyBlur: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val statusColor = when (item.alertLevel) {
        BudgetAlertLevel.SAFE -> colors.primary
        BudgetAlertLevel.WARNING -> colors.warning
        BudgetAlertLevel.EXCEEDED -> colors.expense
    }
    val statusText = when (item.alertLevel) {
        BudgetAlertLevel.SAFE -> "AMAN · ${item.percentage}%"
        BudgetAlertLevel.WARNING -> "PERINGATAN · ${item.percentage}%"
        BudgetAlertLevel.EXCEEDED -> "MELEBIHI · ${item.percentage}%"
    }
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        accentBorderColor = if (item.alertLevel == BudgetAlertLevel.EXCEEDED) colors.expense else null,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = IconCatalog.resolve(item.category.iconKey),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = statusText,
                        style = SakuKuNumericStyles.captionAmount,
                        color = statusColor
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus anggaran ${item.category.name}",
                        tint = colors.textMuted
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                color = statusColor,
                trackColor = colors.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${MoneyFormatter.formatRupiah(item.spentAmount, privacyBlur)} / ${MoneyFormatter.formatRupiah(item.budget.limitAmount, privacyBlur)}",
                    style = SakuKuNumericStyles.captionAmount,
                    color = colors.textMuted
                )
                val remText = if (item.remainingAmount >= 0) {
                    "Sisa ${MoneyFormatter.formatRupiah(item.remainingAmount, privacyBlur)}"
                } else {
                    "Lebih ${MoneyFormatter.formatRupiah(-item.remainingAmount, privacyBlur)}"
                }
                Text(
                    text = remText,
                    style = SakuKuNumericStyles.captionAmount,
                    color = if (item.remainingAmount >= 0) colors.textPrimary else colors.expense
                )
            }
        }
    }
}
