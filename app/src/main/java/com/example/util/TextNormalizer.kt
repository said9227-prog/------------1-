package com.example.util

/**
 * Normalizes Arabic and English pharmaceutical names so instant search works
 * smoothly regardless of Hamza variants, Ta Marbuta, Alef Maqsura, diacritics,
 * or capitalization.
 */
object TextNormalizer {
    private val ARABIC_DIACRITICS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val MULTI_SPACE = Regex("\\s+")

    fun normalize(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val cleaned = input.trim().lowercase()
            .replace(ARABIC_DIACRITICS, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ـ', ' ')
        return MULTI_SPACE.replace(cleaned, " ").trim()
    }

    fun buildProductSearchIndex(
        nameAr: String,
        nameEn: String,
        ingredientAr: String,
        ingredientEn: String,
        strengthValue: Double?,
        strengthUnit: String?,
        supplierName: String,
        aliases: List<String> = emptyList()
    ): String {
        val parts = mutableListOf<String>()
        if (nameAr.isNotBlank()) parts += normalize(nameAr)
        if (nameEn.isNotBlank()) parts += normalize(nameEn)
        if (ingredientAr.isNotBlank()) parts += normalize(ingredientAr)
        if (ingredientEn.isNotBlank()) parts += normalize(ingredientEn)
        if (strengthValue != null) {
            val s = FormatUtils.formatNumber(strengthValue)
            parts += s
            if (!strengthUnit.isNullOrBlank()) {
                parts += normalize("$s ${strengthUnit.trim()}")
                parts += normalize("$s${strengthUnit.trim()}")
            }
        }
        if (supplierName.isNotBlank()) parts += normalize(supplierName)
        aliases.forEach { alias ->
            val norm = normalize(alias)
            if (norm.isNotEmpty()) parts += norm
        }
        return parts.joinToString(" | ")
    }
}
