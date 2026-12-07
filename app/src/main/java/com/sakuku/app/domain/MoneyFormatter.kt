package com.sakuku.app.domain

import com.sakuku.app.data.local.TransactionType

object MoneyFormatter {
    private const val MAX_AMOUNT = 999_999_999_999L

    fun formatRupiah(amount: Long, showMask: Boolean = false): String {
        if (showMask) return "Rp ••••••"
        val isNegative = amount < 0
        val absValue = kotlin.math.abs(amount)
        val formattedDigits = formatThousands(absValue)
        return if (isNegative) "-Rp $formattedDigits" else "Rp $formattedDigits"
    }

    fun formatSignedRupiah(amount: Long, type: TransactionType, showMask: Boolean = false): String {
        if (showMask) {
            return when (type) {
                TransactionType.INCOME -> "+Rp ••••••"
                TransactionType.EXPENSE -> "-Rp ••••••"
                TransactionType.TRANSFER -> "Rp ••••••"
            }
        }
        val formatted = formatThousands(kotlin.math.abs(amount))
        return when (type) {
            TransactionType.INCOME -> "+Rp $formatted"
            TransactionType.EXPENSE -> "-Rp $formatted"
            TransactionType.TRANSFER -> "Rp $formatted"
        }
    }

    fun formatThousands(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val sb = StringBuilder(raw.length + raw.length / 3)
        var count = 0
        for (i in raw.length - 1 downTo 0) {
            sb.append(raw[i])
            count++
            if (count == 3 && i > 0) {
                sb.append('.')
                count = 0
            }
        }
        return sb.reverse().toString()
    }

    /** Parses user-entered digits safely; returns null if empty, zero, negative, or over cap. */
    fun parsePositiveRupiahInput(rawInput: String): Long? {
        val digitsOnly = rawInput.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return null
        val parsed = digitsOnly.toLongOrNull() ?: return null
        if (parsed <= 0L || parsed > MAX_AMOUNT) return null
        return parsed
    }

    fun sanitizeDigits(rawInput: String): String {
        val digits = rawInput.filter { it.isDigit() }.trimStart('0')
        if (digits.isEmpty()) return ""
        return digits.take(12)
    }
}
