package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object FormatUtils {
    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val integerOrDecimalFormat = DecimalFormat("#,##0.####", usSymbols)
    private val plainNumberFormat = DecimalFormat("0.####", usSymbols)

    /**
     * Wraps Latin/numeric tokens with Unicode LTR Isolate (U+2066...U+2069)
     * so strings like "1,200 YER" or "250 mg/5ml" never reverse in RTL Arabic layouts.
     */
    fun ltr(text: String): String = "\u2066$text\u2069"

    fun formatNumber(value: Double): String = plainNumberFormat.format(value)

    fun formatGrouped(value: Double): String = integerOrDecimalFormat.format(value)

    fun formatPrice(price: Double, currencyCode: String): String {
        val code = currencyCode.ifBlank { "YER" }
        return ltr("${integerOrDecimalFormat.format(price)} $code")
    }

    fun formatStrength(value: Double?, unit: String?): String {
        if (value == null) return ""
        val formattedVal = plainNumberFormat.format(value)
        val trimmedUnit = unit?.trim().orEmpty()
        return if (trimmedUnit.isNotEmpty()) ltr("$formattedVal $trimmedUnit") else ltr(formattedVal)
    }

    fun formatQuantity(qty: Double): String = ltr(integerOrDecimalFormat.format(qty))

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return ltr("0 KB")
        return when {
            bytes < 1024 -> ltr("$bytes B")
            bytes < 1024 * 1024 -> ltr(String.format(Locale.US, "%.1f KB", bytes / 1024.0))
            else -> ltr(String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0)))
        }
    }

    fun parseFlexibleNumber(raw: String): Double? {
        val normalized = raw
            .replace('٠', '0').replace('١', '1').replace('٢', '2')
            .replace('٣', '3').replace('٤', '4').replace('٥', '5')
            .replace('٦', '6').replace('٧', '7').replace('٨', '8')
            .replace('٩', '9').replace('٫', '.').replace('٬', ',')
            .replace(",", "")
            .trim()
        if (normalized.isEmpty()) return null
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
