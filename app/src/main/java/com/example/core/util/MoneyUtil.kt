package com.example.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Decimal-safe monetary and quantity helpers.
 * All financial values in Smart Hisab BD are stored as integer paisa (Long):
 * 100 paisa = 1.00 BDT (৳). Quantities are stored as milli-units (Long):
 * 1000 milli = 1.000 unit. Floating-point arithmetic is never used for math.
 */
object MoneyUtil {
    const val PAISA_PER_TAKA = 100L
    const val MILLI_PER_UNIT = 1000L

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
        val normalized = DateTimeUtil.normalizeDigits(input.trim())
            .replace("৳", "")
            .replace(",", "")
        if (normalized.isEmpty()) return null
        return runCatching {
            BigDecimal(normalized)
                .multiply(BigDecimal.valueOf(PAISA_PER_TAKA))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }

    fun formatPaisaForInput(amountPaisa: Long): String {
        return BigDecimal.valueOf(amountPaisa)
            .divide(BigDecimal.valueOf(PAISA_PER_TAKA), 2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun parseDecimalToMilli(input: String): Long? {
        val normalized = DateTimeUtil.normalizeDigits(input.trim()).replace(",", "")
        if (normalized.isEmpty()) return null
        return runCatching {
            BigDecimal(normalized)
                .multiply(BigDecimal.valueOf(MILLI_PER_UNIT))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()
    }

    fun formatMilli(qtyMilli: Long, isBengali: Boolean): String {
        val raw = BigDecimal.valueOf(qtyMilli)
            .divide(BigDecimal.valueOf(MILLI_PER_UNIT), 3, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
        return DateTimeUtil.localizeDigits(raw, isBengali)
    }

    fun formatMilliPlain(qtyMilli: Long): String = formatMilli(qtyMilli, false)
}
