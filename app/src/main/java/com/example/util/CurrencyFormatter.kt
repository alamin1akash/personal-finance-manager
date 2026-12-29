package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CurrencyFormatter {

    private val englishFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun format(amount: Double, isBengali: Boolean = false): String {
        val isNegative = amount < -0.0001
        val absAmount = kotlin.math.abs(amount)
        val formattedNumber = englishFormat.format(absAmount)
        val localized = if (isBengali) toBengaliDigits(formattedNumber) else formattedNumber
        return if (isNegative) "-৳ $localized" else "৳ $localized"
    }

    fun formatCompact(amount: Double, isBengali: Boolean = false): String {
        val isNegative = amount < -0.0001
        val absAmount = kotlin.math.abs(amount)
        val intAmount = absAmount.toLong()
        val formattedNumber = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(intAmount)
        val localized = if (isBengali) toBengaliDigits(formattedNumber) else formattedNumber
        return if (isNegative) "-৳ $localized" else "৳ $localized"
    }

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bengaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDateDMY(timestamp: Long, isBengali: Boolean = false): String {
        if (timestamp <= 0L) {
            return if (isBengali) "তারিখ নেই (স্থানান্তরিত)" else "No Date (Migrated)"
        }
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val formatted = sdf.format(Date(timestamp))
        return if (isBengali) toBengaliDigits(formatted) else formatted
    }

    fun parseDateDMY(text: String): Long? {
        val clean = toEnglishDigits(text.trim())
        if (!clean.matches(Regex("""^\d{1,2}/\d{1,2}/\d{4}$"""))) {
            return null
        }
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
            val parsedDate = sdf.parse(clean) ?: return null
            val cal = Calendar.getInstance().apply {
                time = parsedDate
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        } catch (_: Exception) {
            null
        }
    }

    fun getTodayLocalTimestamp(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDate(timestamp: Long, isBengali: Boolean = false): String {
        if (timestamp <= 0L) {
            return if (isBengali) "তারিখ নেই (স্থানান্তরিত)" else "No Date (Migrated)"
        }
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance()
        yesterday.add(Calendar.DAY_OF_YEAR, -1)

        val isToday = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        val isYesterday = cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)

        val dmyString = formatDateDMY(timestamp, isBengali)

        if (isToday) {
            return if (isBengali) "আজ ($dmyString)" else "Today ($dmyString)"
        }
        if (isYesterday) {
            return if (isBengali) "গতকাল ($dmyString)" else "Yesterday ($dmyString)"
        }

        return dmyString
    }

    fun formatDateTime(timestamp: Long, isBengali: Boolean = false): String {
        if (timestamp <= 0L) {
            return if (isBengali) "তারিখ নেই" else "No Date"
        }
        val sdf = SimpleDateFormat("dd/MM/yyyy, hh:mm a", Locale.US)
        val formatted = sdf.format(Date(timestamp))
        return if (isBengali) toBengaliDigits(formatted) else formatted
    }

    fun formatMonthYear(monthYear: String, isBengali: Boolean = false): String {
        // monthYear is "YYYY-MM"
        return try {
            val sdfInput = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = sdfInput.parse(monthYear) ?: Date()
            val sdfOutput = SimpleDateFormat("MMMM yyyy", Locale.US)
            val formatted = sdfOutput.format(date)
            if (isBengali) toBengaliDate(formatted) else formatted
        } catch (_: Exception) {
            monthYear
        }
    }

    private fun toBengaliDate(formattedDate: String): String {
        var result = formattedDate
        val fullMonths = linkedMapOf(
            "January" to "জানুয়ারি",
            "February" to "ফেব্রুয়ারি",
            "March" to "মার্চ",
            "April" to "এপ্রিল",
            "May" to "মে",
            "June" to "জুন",
            "July" to "জুলাই",
            "August" to "আগস্ট",
            "September" to "সেপ্টেম্বর",
            "October" to "অক্টোবর",
            "November" to "নভেম্বর",
            "December" to "ডিসেম্বর"
        )
        val shortMonths = linkedMapOf(
            "Jan" to "জানু",
            "Feb" to "ফেব্রু",
            "Mar" to "মার্চ",
            "Apr" to "এপ্রিল",
            "Jun" to "জুন",
            "Jul" to "জুলাই",
            "Aug" to "আগস্ট",
            "Sep" to "সেপ্টে",
            "Oct" to "অক্টো",
            "Nov" to "নভে",
            "Dec" to "ডিসে"
        )
        for ((en, bn) in fullMonths) {
            result = result.replace(Regex("""\b$en\b"""), bn)
        }
        for ((en, bn) in shortMonths) {
            result = result.replace(Regex("""\b$en\b"""), bn)
        }
        return toBengaliDigits(result)
    }
}
