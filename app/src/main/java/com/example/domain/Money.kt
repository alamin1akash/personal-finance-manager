package com.example.domain

import com.example.util.CurrencyFormatter
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Exact integer minor-unit (poysha) money arithmetic helper.
 * 1 BDT (৳1.00) = 100 poysha.
 * All financial calculations run strictly on Long poysha values to avoid floating-point drift.
 */
object Money {
    const val MINOR_UNITS_PER_TAKA = 100L

    private val englishFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toPoysha(amountBdt: Double): Long {
        if (!amountBdt.isFinite()) return 0L
        return BigDecimal.valueOf(amountBdt)
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun fromPoysha(poysha: Long): Double =
        BigDecimal.valueOf(poysha, 2).toDouble()

    /**
     * Parses a user-entered string (supporting Bengali digits, commas, currency symbol)
     * directly into exact poysha without intermediate Float/Double conversion.
     */
    fun parseToPoysha(raw: String): Long? {
        val cleaned = CurrencyFormatter.toEnglishDigits(raw)
            .replace("৳", "")
            .replace("BDT", "", ignoreCase = true)
            .replace("Tk.", "", ignoreCase = true)
            .replace("Tk", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun add(a: Long, b: Long): Long = Math.addExact(a, b)

    fun subtract(a: Long, b: Long): Long = Math.subtractExact(a, b)

    fun formatPoysha(poysha: Long, isBengali: Boolean = false): String {
        val isNegative = poysha < 0
        val absValue = if (poysha == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(poysha)
        val takaPart = absValue / MINOR_UNITS_PER_TAKA
        val poyshaPart = absValue % MINOR_UNITS_PER_TAKA
        val formattedWhole = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(takaPart)
        val formattedDec = String.format(Locale.US, "%02d", poyshaPart)
        val combined = "$formattedWhole.$formattedDec"
        val localized = if (isBengali) toBengaliDigits(combined) else combined
        return if (isNegative) "-৳ $localized" else "৳ $localized"
    }

    fun formatPlainDecimal(poysha: Long): String =
        BigDecimal.valueOf(poysha, 2).toPlainString()

    private fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(bengaliDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }
}
