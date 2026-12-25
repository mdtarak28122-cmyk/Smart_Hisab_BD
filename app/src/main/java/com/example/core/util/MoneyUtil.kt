package com.example.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Decimal-safe monetary helpers.
 * All financial values in Smart Hisab BD are stored as integer paisa (Long):
 * 100 paisa = 1.00 BDT (৳). Floating-point arithmetic is never used.
 */
object MoneyUtil {
    const val PAISA_PER_TAKA = 100L

    fun formatBdt(
        amountPaisa: Long,
        isBengali: Boolean,
        currencySymbol: String = "৳",
        showDecimals: Boolean = false
    ): String {
        val bd = BigDecimal.valueOf(amountPaisa).divide(BigDecimal.valueOf(PAISA_PER_TAKA), 2, RoundingMode.HALF_UP)
        val isNegative = amountPaisa < 0L
        val absValue = bd.abs()

        val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("BD").build())
        nf.minimumFractionDigits = if (showDecimals || (amountPaisa % PAISA_PER_TAKA != 0L)) 2 else 0
        nf.maximumFractionDigits = 2
        val raw = nf.format(absValue)
        val localized = DateTimeUtil.localizeDigits(raw, isBengali)
        val prefix = if (isNegative) "-$currencySymbol" else currencySymbol
        return "$prefix$localized"
    }

    fun parseTakaToPaisa(input: String): Long? {
        val normalized = input.trim()
            .replace("৳", "")
            .replace(",", "")
            .map { ch ->
                when (ch) {
                    '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
                    '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
                    else -> ch
                }
            }.joinToString("")
        if (normalized.isEmpty()) return null
        return runCatching {
            BigDecimal(normalized)
                .multiply(BigDecimal.valueOf(PAISA_PER_TAKA))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }
}
