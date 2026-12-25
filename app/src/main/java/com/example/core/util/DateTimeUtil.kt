package com.example.core.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateTimeUtil {
    const val DHAKA_TIMEZONE_ID = "Asia/Dhaka"

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val bnMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val enMonths = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun dhakaTimeZone(): TimeZone = TimeZone.getTimeZone(DHAKA_TIMEZONE_ID)

    fun nowEpochMillis(): Long = System.currentTimeMillis()

    fun todayDateIso(): String = formatDateIso(nowEpochMillis())

    fun formatDateIso(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = dhakaTimeZone()
        return sdf.format(Date(epochMillis))
    }

    fun parseIsoToEpochMillis(dateIso: String): Long? = runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = dhakaTimeZone()
        sdf.parse(dateIso.trim())?.time
    }.getOrNull()

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance(dhakaTimeZone())
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun yearMonthPrefix(year: Int, month1Based: Int): String =
        "${year.toString().padStart(4, '0')}-${month1Based.toString().padStart(2, '0')}"

    fun monthYearLabel(year: Int, month1Based: Int, isBengali: Boolean): String {
        val idx = (month1Based - 1).coerceIn(0, 11)
        val monthName = if (isBengali) bnMonths[idx] else enMonths[idx]
        val yearStr = localizeDigits(year.toString(), isBengali)
        return "$monthName $yearStr"
    }

    fun formatDateTime(epochMillis: Long, isBengali: Boolean): String {
        val date = Date(epochMillis)
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        sdf.timeZone = dhakaTimeZone()
        val formatted = sdf.format(date)
        return if (isBengali) localizeDigits(formatted, true) else formatted
    }

    fun formatDate(epochMillis: Long, isBengali: Boolean): String {
        val date = Date(epochMillis)
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        sdf.timeZone = dhakaTimeZone()
        val formatted = sdf.format(date)
        return if (isBengali) localizeDigits(formatted, true) else formatted
    }

    fun formatDateIsoDisplay(dateIso: String, isBengali: Boolean): String {
        val ms = parseIsoToEpochMillis(dateIso) ?: return localizeDigits(dateIso, isBengali)
        return formatDate(ms, isBengali)
    }

    fun normalizeDigits(input: String): String {
        return input.map { ch ->
            when (ch) {
                '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
                '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
                else -> ch
            }
        }.joinToString("")
    }

    fun localizeDigits(input: String, isBengali: Boolean): String {
        if (!isBengali) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
