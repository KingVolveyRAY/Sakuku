package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.WalletWithBalance
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.EmptyStateView
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.TransactionRowCard
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens

@Composable
fun BerandaScreen(
    state: MainUiState,
    onTogglePrivacyBlur: () -> Unit,
    onShiftCycle: (Int) -> Unit,
    onResetCycle: () -> Unit,
    onOpenNewTransaction: () -> Unit,
    onSelectPreset: (QuickPresetEntity) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onViewAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val blur = state.preferences.privacyBlurEnabled
    val walletsById = state.walletsWithBalance.associateBy { it.wallet.id }
    val categoriesById = state.categories.associateBy { it.id }
    val activeWallets = state.walletsWithBalance.filter { !it.wallet.isArchived }
    val recentTransactions = state.cycleTransactions.take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = SakuKuSpacing.md,
            end = SakuKuSpacing.md,
            top = SakuKuSpacing.sm,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.md)
    ) {
        item(key = "header_cycle") {
            CycleHeaderBar(
                cycleLabel = state.activeCycle.label,
                isCurrentCycle = state.cycleOffset == 0,
                onPrev = { onShiftCycle(-1) },
                onNext = { onShiftCycle(1) },
                onReset = onResetCycle
            )
        }

        item(key = "hero_balance") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(SakuKuRadius.card),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SakuKuSpacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Saldo Aktif",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                        IconButton(
                            onClick = onTogglePrivacyBlur,
                            modifier = Modifier.defaultMinSize(
                                minWidth = SakuKuSpacing.minTouch,
                                minHeight = SakuKuSpacing.minTouch
                            )
                        ) {
                            Icon(
                                imageVector = if (blur) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (blur) "Tampilkan saldo" else "Samarkan saldo",
                                tint = colors.textMuted
                            )
                        }
                    }

                    Text(
                        text = MoneyFormatter.formatRupiah(state.summary.totalBalance, blur),
                        style = SakuKuNumericStyles.heroAmount,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(SakuKuSpacing.md))
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(SakuKuSpacing.md))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)
                    ) {
                        SummaryStatColumn(
                            label = "Masuk",
                            value = "+${MoneyFormatter.formatRupiah(state.summary.cycleIncome, blur)}",
                            valueColor = colors.income,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatColumn(
                            label = "Keluar",
                            value = "-${MoneyFormatter.formatRupiah(state.summary.cycleExpense, blur)}",
                            valueColor = colors.expense,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatColumn(
                            label = "Selisih",
                            value = MoneyFormatter.formatRupiah(state.summary.netCashflow, blur),
                            valueColor = if (state.summary.netCashflow >= 0) colors.income else colors.expense,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (activeWallets.isNotEmpty()) {
            item(key = "wallets_section") {
                Column(verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)) {
                    Text(
                        text = "Dompet Anda",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)
                    ) {
                        items(activeWallets, key = { it.wallet.id }) { item ->
                            WalletMiniCard(item = item, privacyBlur = blur)
                        }
                    }
                }
            }
        }

        if (state.quickPresets.isNotEmpty()) {
            item(key = "quick_presets_section") {
                Column(verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)) {
                    Text(
                        text = "Template Catat Cepat",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)
                    ) {
                        items(state.quickPresets, key = { it.id }) { preset ->
                            Surface(
                                onClick = { onSelectPreset(preset) },
                                shape = RoundedCornerShape(SakuKuRadius.chip),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FlashOn,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = preset.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = MoneyFormatter.formatRupiah(preset.amount, blur),
                                            style = SakuKuNumericStyles.captionAmount,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "recent_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Transaksi Siklus Ini",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                if (state.cycleTransactions.isNotEmpty()) {
                    TextButton(
                        onClick = onViewAllHistory,
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Text(text = "Lihat Semua", color = colors.primary)
                    }
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item(key = "recent_empty") {
                EmptyStateView(
                    title = "Belum ada catatan di siklus ini",
                    description = "Catat pemasukan, pengeluaran, atau pindah saldo antar dompet dalam hitungan detik.",
                    actionLabel = "Catat Transaksi Pertama",
                    onAction = onOpenNewTransaction
                )
            }
        } else {
            items(recentTransactions, key = { it.id }) { tx ->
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

@Composable
fun CycleHeaderBar(
    cycleLabel: String,
    isCurrentCycle: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SakuKuRadius.input),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier.defaultMinSize(
                    minWidth = SakuKuSpacing.minTouch,
                    minHeight = SakuKuSpacing.minTouch
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = "Siklus sebelumnya",
                    tint = colors.textPrimary
                )
            }

            TextButton(
                onClick = onReset,
                enabled = !isCurrentCycle,
                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
            ) {
                Text(
                    text = if (isCurrentCycle) cycleLabel else "$cycleLabel (Kembali)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrentCycle) colors.textPrimary else colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.defaultMinSize(
                    minWidth = SakuKuSpacing.minTouch,
                    minHeight = SakuKuSpacing.minTouch
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Siklus berikutnya",
                    tint = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun SummaryStatColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = SakuKuNumericStyles.rowAmount,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WalletMiniCard(
    item: WalletWithBalance,
    privacyBlur: Boolean
) {
    val colors = SakuKuThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(SakuKuRadius.input),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.width(156.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = IconCatalog.resolve(item.wallet.iconKey),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = item.wallet.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = MoneyFormatter.formatRupiah(item.currentBalance, privacyBlur),
                style = SakuKuNumericStyles.rowAmount,
                color = if (item.currentBalance >= 0) colors.textPrimary else colors.expense,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
