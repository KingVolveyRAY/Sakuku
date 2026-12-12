package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.domain.BudgetAlertLevel
import com.sakuku.app.domain.BudgetProgressItem
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.CategoryBreakdownCard
import com.sakuku.app.ui.components.EmptyStateView
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens

@Composable
fun AnggaranScreen(
    state: MainUiState,
    onShiftCycle: (Int) -> Unit,
    onResetCycle: () -> Unit,
    onSaveBudget: (categoryId: String, limitAmount: Long) -> Unit,
    onDeleteBudget: (budgetId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val blur = state.preferences.privacyBlurEnabled
    val expenseCategories = remember(state.categories) {
        state.categories.filter { it.type == TransactionType.EXPENSE }
    }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var dialogCategoryId by remember { mutableStateOf(expenseCategories.firstOrNull()?.id ?: "") }
    var dialogLimitDigits by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    fun openAddOrEditBudget(existing: BudgetProgressItem?) {
        dialogCategoryId = existing?.category?.id ?: expenseCategories.firstOrNull()?.id.orEmpty()
        dialogLimitDigits = existing?.budget?.limitAmount?.toString() ?: ""
        dialogError = null
        showBudgetDialog = true
    }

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
        item(key = "budget_cycle") {
            CycleHeaderBar(
                cycleLabel = state.activeCycle.label,
                isCurrentCycle = state.cycleOffset == 0,
                onPrev = { onShiftCycle(-1) },
                onNext = { onShiftCycle(1) },
                onReset = onResetCycle
            )
        }

        if (state.budgetProgress.isNotEmpty()) {
            item(key = "budget_overall_pace") {
                val totalLimit = state.budgetProgress.sumOf { it.budget.limitAmount }
                val totalSpent = state.budgetProgress.sumOf { it.spentAmount }
                val overallPct = if (totalLimit > 0L) ((totalSpent * 100.0) / totalLimit).toInt() else 0
                val progressFraction = if (totalLimit > 0L) (totalSpent.toFloat() / totalLimit.toFloat()).coerceIn(0f, 1f) else 0f
                val paceColor = when {
                    overallPct >= 100 -> colors.expense
                    overallPct >= 80 -> colors.warning
                    else -> colors.primary
                }

                LiquidGlassCard(
                    shape = RoundedCornerShape(SakuKuRadius.card),
                    isHero = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SakuKuSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WordRevealHeading(
                                text = "Total Anggaran Kategori",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "$overallPct%",
                                style = SakuKuNumericStyles.sectionAmount,
                                color = paceColor
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = paceColor,
                            trackColor = colors.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Terpakai: ${MoneyFormatter.formatRupiah(totalSpent, blur)}",
                                style = SakuKuNumericStyles.captionAmount,
                                color = colors.textMuted
                            )
                            Text(
                                text = "Batas: ${MoneyFormatter.formatRupiah(totalLimit, blur)}",
                                style = SakuKuNumericStyles.captionAmount,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        if (state.expenseBreakdown.isNotEmpty()) {
            item(key = "expense_breakdown") {
                CategoryBreakdownCard(items = state.expenseBreakdown, privacyBlur = blur)
            }
        }

        item(key = "budget_list_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WordRevealHeading(
                    text = "Batas per Kategori",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                OutlinedButton(
                    onClick = { openAddOrEditBudget(null) },
                    enabled = expenseCategories.isNotEmpty(),
                    shape = RoundedCornerShape(SakuKuRadius.input),
                    modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Atur Anggaran")
                }
            }
        }

        if (state.budgetProgress.isEmpty()) {
            item(key = "budget_empty") {
                EmptyStateView(
                    title = "Belum ada anggaran untuk siklus ini",
                    description = "Pasang batas belanja per kategori agar Anda mendapat tanda peringatan saat mendekati 80%.",
                    icon = Icons.Outlined.PieChartOutline,
                    actionLabel = "Buat Anggaran Pertama",
                    onAction = { openAddOrEditBudget(null) }
                )
            }
        } else {
            items(state.budgetProgress, key = { it.budget.id }) { item ->
                BudgetRowCard(
                    item = item,
                    privacyBlur = blur,
                    onClick = { openAddOrEditBudget(item) },
                    onDelete = { onDeleteBudget(item.budget.id) }
                )
            }
        }
    }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Atur Anggaran Kategori") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Pilih kategori pengeluaran (${state.activeCycle.label})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(expenseCategories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = dialogCategoryId == cat.id,
                                onClick = { dialogCategoryId = cat.id },
                                label = { Text(cat.name) },
                                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = dialogLimitDigits,
                        onValueChange = { raw ->
                            dialogLimitDigits = MoneyFormatter.sanitizeDigits(raw)
                            dialogError = null
                        },
                        label = { Text("Batas Anggaran (Rp)") },
                        placeholder = { Text("Contoh: 1500000") },
                        supportingText = {
                            val parsed = MoneyFormatter.parsePositiveRupiahInput(dialogLimitDigits)
                            if (dialogError != null) {
                                Text(text = dialogError!!, color = colors.expense)
                            } else if (parsed != null) {
                                Text(text = MoneyFormatter.formatRupiah(parsed))
                            }
                        },
                        isError = dialogError != null,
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
                        if (dialogCategoryId.isBlank()) {
                            dialogError = "Pilih kategori terlebih dahulu"
                        } else if (parsed == null) {
                            dialogError = "Nominal batas harus lebih dari Rp 0"
                        } else {
                            onSaveBudget(dialogCategoryId, parsed)
                            showBudgetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun BudgetRowCard(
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
    val fraction = (item.percentage.toFloat() / 100f).coerceIn(0f, 1f)

    LiquidGlassCard(
        shape = RoundedCornerShape(SakuKuRadius.card),
        accentBorderColor = if (item.alertLevel == BudgetAlertLevel.EXCEEDED) colors.expense else null,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(SakuKuSpacing.md),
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
                Spacer(modifier = Modifier.size(10.dp))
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
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.defaultMinSize(
                        minWidth = SakuKuSpacing.minTouch,
                        minHeight = SakuKuSpacing.minTouch
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus anggaran ${item.category.name}",
                        tint = colors.textMuted
                    )
                }
            }

            LinearProgressIndicator(
                progress = { fraction },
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
