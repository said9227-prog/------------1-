package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.example.util.DateUtils

enum class AlertLevel(val labelAr: String, val severityRank: Int) {
    VALID("صالحة", 0),
    EARLY("تنبيه مبكر", 1),
    IMPORTANT("تنبيه مهم", 2),
    URGENT("تنبيه عاجل", 3),
    CRITICAL("شديد الأهمية", 4),
    EXPIRED("منتهية الصلاحية", 5);

    companion object {
        fun fromName(name: String): AlertLevel = entries.firstOrNull { it.name == name } ?: VALID
    }
}

enum class ExpiryBucket(val labelAr: String) {
    ALL("الكل"),
    APPROACHING("قريبة من الانتهاء"),
    URGENT("عاجلة الانتهاء"),
    EXPIRED("منتهية الصلاحية"),
    VALID("صالحة"),
    NO_EXPIRY("بدون تاريخ")
}

enum class AlertPeriodUnit(val labelAr: String, val approxDays: Int) {
    DAYS("يوم", 1),
    MONTHS("شهر", 30),
    YEARS("سنة", 365);

    companion object {
        fun fromName(name: String): AlertPeriodUnit = entries.firstOrNull { it.name == name } ?: MONTHS
    }
}

data class ExpiryEvaluation(
    val level: AlertLevel,
    val bucket: ExpiryBucket,
    val daysRemaining: Long?
)

object ExpiryEvaluator {
    fun evaluate(
        expiryEpochDay: Long?,
        settings: ExpiryAlertSettingsEntity,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): ExpiryEvaluation {
        if (expiryEpochDay == null) {
            return ExpiryEvaluation(AlertLevel.VALID, ExpiryBucket.NO_EXPIRY, null)
        }
        val remaining = DateUtils.daysUntil(expiryEpochDay, todayEpochDay)
        return when {
            remaining < 0 -> ExpiryEvaluation(AlertLevel.EXPIRED, ExpiryBucket.EXPIRED, remaining)
            remaining <= settings.criticalDays.coerceAtLeast(0) ->
                ExpiryEvaluation(AlertLevel.CRITICAL, ExpiryBucket.URGENT, remaining)
            remaining <= settings.urgentDays.coerceAtLeast(settings.criticalDays) ->
                ExpiryEvaluation(AlertLevel.URGENT, ExpiryBucket.URGENT, remaining)
            remaining <= settings.importantDays.coerceAtLeast(settings.urgentDays) ->
                ExpiryEvaluation(AlertLevel.IMPORTANT, ExpiryBucket.APPROACHING, remaining)
            remaining <= settings.earlyAlertDays.coerceAtLeast(settings.importantDays) ->
                ExpiryEvaluation(AlertLevel.EARLY, ExpiryBucket.APPROACHING, remaining)
            else -> ExpiryEvaluation(AlertLevel.VALID, ExpiryBucket.VALID, remaining)
        }
    }
}

data class ProductListItem(
    @Embedded val product: ProductEntity,
    @ColumnInfo(name = "supplier_name") val supplierName: String,
    @ColumnInfo(name = "supplier_phone") val supplierPhone: String = "",
    @ColumnInfo(name = "supplier_email") val supplierEmail: String = "",
    @ColumnInfo(name = "supplier_address") val supplierAddress: String = "",
    @ColumnInfo(name = "currency_flag") val currencyFlag: String = "",
    @ColumnInfo(name = "currency_name_ar") val currencyNameAr: String = ""
)

data class SupplierWithCount(
    @Embedded val supplier: SupplierEntity,
    @ColumnInfo(name = "product_count") val productCount: Int
)

data class IngredientSuggestion(
    val id: Long,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "is_compound") val isCompound: Boolean,
    @ColumnInfo(name = "components_text") val componentsText: String,
    @ColumnInfo(name = "matched_alias") val matchedAlias: String? = null
)

data class ProductFormDraft(
    val id: Long = 0L,
    val supplierId: Long? = null,
    val nameAr: String = "",
    val nameEn: String = "",
    val strengthValueText: String = "",
    val strengthUnit: String = "mg",
    val ingredientAr: String = "",
    val ingredientEn: String = "",
    val selectedIngredientIds: List<Long> = emptyList(),
    val isCompoundIngredient: Boolean = false,
    val compoundComponents: String = "",
    val quantityText: String = "",
    val dosageFormId: Long? = null,
    val dosageFormAr: String = "",
    val dosageFormEn: String = "",
    val priceText: String = "",
    val currencyCode: String = "YER",
    val expiryDateEpochDay: Long? = null,
    val quotationDateEpochDay: Long? = null,
    val imagePath: String? = null,
    val thumbnailPath: String? = null,
    val audioPath: String? = null,
    val audioFileName: String? = null,
    val audioMimeType: String? = null,
    val audioSizeBytes: Long? = null,
    val audioDurationMs: Long? = null,
    val notes: String = ""
)
