package com.sakuku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.domain.CategoryBreakdownItem
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import com.sakuku.app.ui.theme.categoryAccentColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indoLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", indoLocale)

@Composable
fun TransactionRowCard(
    transaction: TransactionEntity,
    wallet: WalletEntity?,
    targetWallet: WalletEntity?,
    category: CategoryEntity?,
    privacyBlur: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val title = when (transaction.type) {
        TransactionType.TRANSFER -> "Pindah Saldo"
        else -> category?.name ?: "Lainnya"
    }
    val subtitle = buildString {
        if (transaction.type == TransactionType.TRANSFER) {
            append(wallet?.name ?: "-")
            append(" -> ")
            append(targetWallet?.name ?: "-")
        } else {
            append(wallet?.name ?: "-")
        }
        if (transaction.note.isNotBlank()) {
            append(" · ")
            append(transaction.note)
        }
    }

    val timeLabel = Instant.ofEpochMilli(transaction.occurredAt)
        .atZone(ZoneId.systemDefault())
        .format(timeFormatter)

    val amountColor = when (transaction.type) {
        TransactionType.INCOME -> colors.income
        TransactionType.EXPENSE -> colors.expense
        TransactionType.TRANSFER -> colors.transfer
    }
    val badgeBg = when (transaction.type) {
        TransactionType.INCOME -> colors.incomeSoft
        TransactionType.EXPENSE -> colors.expenseSoft
        TransactionType.TRANSFER -> colors.surfaceVariant
    }
    val directionIcon = when (transaction.type) {
        TransactionType.INCOME -> Icons.Outlined.ArrowDownward
        TransactionType.EXPENSE -> Icons.Outlined.ArrowUpward
        TransactionType.TRANSFER -> Icons.Outlined.SwapHoriz
    }
    val itemIcon = if (transaction.type == TransactionType.TRANSFER) {
        Icons.Outlined.SwapHoriz
    } else {
        IconCatalog.resolve(category?.iconKey ?: "other")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SakuKuRadius.input))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(SakuKuRadius.input),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                .padding(horizontal = SakuKuSpacing.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(SakuKuRadius.chip))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = itemIcon,
                    contentDescription = null,
                    tint = amountColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$subtitle · $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(SakuKuSpacing.sm))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = directionIcon,
                    contentDescription = when (transaction.type) {
                        TransactionType.INCOME -> "Masuk"
                        TransactionType.EXPENSE -> "Keluar"
                        TransactionType.TRANSFER -> "Transfer"
                    },
                    tint = amountColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = MoneyFormatter.formatSignedRupiah(
                        amount = transaction.amount,
                        type = transaction.type,
                        showMask = privacyBlur
                    ),
                    style = SakuKuNumericStyles.rowAmount,
                    color = amountColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CategoryBreakdownCard(
    items: List<CategoryBreakdownItem>,
    privacyBlur: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SakuKuRadius.card),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SakuKuSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Proporsi Pengeluaran",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )

            // Accessible proportional stacked bar paired with full numeric breakdown rows below
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surfaceVariant),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (item in items) {
                    val weightValue = item.percentage.coerceAtLeast(2).toFloat()
                    Box(
                        modifier = Modifier
                            .weight(weightValue)
                            .height(14.dp)
                            .background(categoryAccentColor(item.colorToken, colors.isDark))
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (item in items) {
                    val dotColor = categoryAccentColor(item.colorToken, colors.isDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = IconCatalog.resolve(item.iconKey),
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.percentage}%",
                            style = SakuKuNumericStyles.captionAmount,
                            color = colors.textMuted
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = MoneyFormatter.formatRupiah(item.totalAmount, privacyBlur),
                            style = SakuKuNumericStyles.rowAmount,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}
