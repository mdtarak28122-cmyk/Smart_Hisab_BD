package com.example.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateTimeUtil {
    const val DHAKA_TIMEZONE_ID = "Asia/Dhaka"

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun dhakaTimeZone(): TimeZone = TimeZone.getTimeZone(DHAKA_TIMEZONE_ID)

    fun nowEpochMillis(): Long = System.currentTimeMillis()

    fun todayDateIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = dhakaTimeZone()
        return sdf.format(Date())
    }

    fun formatDateTime(epochMillis: Long, isBengali: Boolean): String {
        val date = Date(epochMillis)
        val pattern = if (isBengali) "dd MMM yyyy, hh:mm a" else "dd MMM yyyy, hh:mm a"
        val sdf = SimpleDateFormat(pattern, Locale.US)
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
