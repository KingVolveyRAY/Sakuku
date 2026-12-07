package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.EmptyStateView
import com.sakuku.app.ui.components.TransactionRowCard
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indoDateLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", indoDateLocale)

@Composable
fun RiwayatScreen(
    state: MainUiState,
    onShiftCycle: (Int) -> Unit,
    onResetCycle: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenNewTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val blur = state.preferences.privacyBlurEnabled
    val walletsById = state.walletsWithBalance.associateBy { it.wallet.id }
    val categoriesById = state.categories.associateBy { it.id }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedWalletId by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedType = selectedTypeName?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }

    val filteredTransactions = remember(
        state.cycleTransactions,
        searchQuery,
        selectedType,
        selectedWalletId,
        categoriesById,
        walletsById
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
                val matches = tx.note.lowercase().contains(q) ||
                    catName.lowercase().contains(q) ||
                    walletName.lowercase().contains(q)
                if (!matches) return@filter false
            }
            true
        }
    }

    val groupedByDate = remember(filteredTransactions) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        filteredTransactions.groupBy { tx ->
            Instant.ofEpochMilli(tx.occurredAt).atZone(zone).toLocalDate()
        }.entries.map { (date, list) ->
            val label = when (date) {
                today -> "Hari Ini"
                today.minusDays(1) -> "Kemarin"
                else -> date.format(dayHeaderFormatter)
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(indoDateLocale) else it.toString() }
            }
            Triple(date.toString(), label, list)
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() || selectedType != null || selectedWalletId != null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = SakuKuSpacing.md,
            end = SakuKuSpacing.md,
            top = SakuKuSpacing.sm,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)
    ) {
        item(key = "history_cycle") {
            CycleHeaderBar(
                cycleLabel = state.activeCycle.label,
                isCurrentCycle = state.cycleOffset == 0,
                onPrev = { onShiftCycle(-1) },
                onNext = { onShiftCycle(1) },
                onReset = onResetCycle
            )
        }

        item(key = "history_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari catatan, kategori, atau dompet") },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Outlined.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "history_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedType == null,
                            onClick = { selectedTypeName = null },
                            label = { Text("Semua Tipe") },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primarySoft,
                                selectedLabelColor = colors.primary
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
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch),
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
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch),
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
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedWalletId == null,
                            onClick = { selectedWalletId = null },
                            label = { Text("Semua Dompet") },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        )
                    }
                    items(state.walletsWithBalance.filter { !it.wallet.isArchived }, key = { it.wallet.id }) { item ->
                        FilterChip(
                            selected = selectedWalletId == item.wallet.id,
                            onClick = {
                                selectedWalletId = if (selectedWalletId == item.wallet.id) null else item.wallet.id
                            },
                            label = { Text(item.wallet.name) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primarySoft,
                                selectedLabelColor = colors.primary
                            )
                        )
                    }
                }
            }
        }

        item(key = "history_count_bar") {
            val netFiltered = filteredTransactions.sumOf { tx ->
                when (tx.type) {
                    TransactionType.INCOME -> tx.amount
                    TransactionType.EXPENSE -> -tx.amount
                    TransactionType.TRANSFER -> 0L
                }
            }
            Surface(
                shape = RoundedCornerShape(SakuKuRadius.chip),
                color = colors.surfaceVariant,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredTransactions.size} transaksi",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted
                    )
                    Text(
                        text = "Arus bersih: ${MoneyFormatter.formatRupiah(netFiltered, blur)}",
                        style = SakuKuNumericStyles.captionAmount,
                        color = if (netFiltered >= 0) colors.income else colors.expense
                    )
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item(key = "history_empty") {
                if (hasActiveFilters) {
                    EmptyStateView(
                        title = "Tidak ada transaksi yang cocok",
                        description = "Coba ubah kata kunci pencarian atau reset filter untuk melihat seluruh catatan.",
                        actionLabel = "Reset Filter",
                        onAction = {
                            searchQuery = ""
                            selectedTypeName = null
                            selectedWalletId = null
                        }
                    )
                } else {
                    EmptyStateView(
                        title = "Belum ada transaksi di periode ini",
                        description = "Mulai catat pemasukan atau pengeluaran agar riwayat keuangan tercatat rapi.",
                        actionLabel = "Tambah Transaksi",
                        onAction = onOpenNewTransaction
                    )
                }
            }
        } else {
            for ((dateKey, dateLabel, itemsInDay) in groupedByDate) {
                item(key = "date_hdr_$dateKey") {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = SakuKuSpacing.sm, bottom = 2.dp)
                    )
                }
                items(itemsInDay, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        wallet = walletsById[tx.walletId]?.wallet,
                        targetWallet = tx.targetWalletId?.let { walletsById[it]?.wallet },
                        category = tx.categoryId?.let { categoriesById[it] },
                        privacyBlur = blur,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }
}
