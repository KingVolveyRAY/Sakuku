package com.sakuku.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector

object IconCatalog {
    fun resolve(key: String): ImageVector = when (key.lowercase()) {
        "wallet", "cash" -> Icons.Outlined.AccountBalanceWallet
        "bank" -> Icons.Outlined.AccountBalance
        "ewallet" -> Icons.Outlined.Smartphone
        "food" -> Icons.Outlined.Restaurant
        "transport" -> Icons.Outlined.DirectionsCar
        "shopping" -> Icons.Outlined.ShoppingBag
        "bill" -> Icons.AutoMirrored.Outlined.ReceiptLong
        "health" -> Icons.Outlined.LocalHospital
        "fun" -> Icons.Outlined.Movie
        "salary", "work" -> Icons.Outlined.Work
        "sidejob" -> Icons.AutoMirrored.Outlined.TrendingUp
        "gift" -> Icons.Outlined.CardGiftcard
        "transfer" -> Icons.Outlined.SwapHoriz
        "savings" -> Icons.Outlined.Savings
        "meeting" -> Icons.Outlined.Groups
        "schedule", "calendar" -> Icons.Outlined.CalendarMonth
        "personal" -> Icons.Outlined.EventAvailable
        else -> Icons.Outlined.Category
    }

    val categoryOptions: List<Pair<String, String>> = listOf(
        "food" to "Makan",
        "transport" to "Transport",
        "shopping" to "Belanja",
        "bill" to "Tagihan",
        "health" to "Kesehatan",
        "fun" to "Hiburan",
        "salary" to "Gaji",
        "sidejob" to "Usaha",
        "gift" to "Bonus",
        "savings" to "Tabungan",
        "other" to "Lainnya"
    )

    val colorTokenOptions: List<Pair<String, String>> = listOf(
        "emerald" to "Hijau",
        "amber" to "Kuning",
        "blue" to "Biru",
        "rose" to "Merah",
        "teal" to "Teal",
        "purple" to "Ungu",
        "slate" to "Netral"
    )
}
