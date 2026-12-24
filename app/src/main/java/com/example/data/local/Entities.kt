package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "suppliers",
    indices = [
        Index(value = ["name"]),
        Index(value = ["normalized_name"])
    ]
)
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "normalized_name") val normalizedName: String,
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "active_ingredients",
    indices = [
        Index(value = ["name_en"], unique = true),
        Index(value = ["name_ar"]),
        Index(value = ["normalized_en"]),
        Index(value = ["normalized_ar"])
    ]
)
data class ActiveIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "normalized_en") val normalizedEn: String,
    @ColumnInfo(name = "normalized_ar") val normalizedAr: String,
    @ColumnInfo(name = "is_compound") val isCompound: Boolean = false,
    @ColumnInfo(name = "components_text") val componentsText: String = "",
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ingredient_aliases",
    foreignKeys = [
        ForeignKey(
            entity = ActiveIngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredient_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["ingredient_id"]),
        Index(value = ["normalized_alias"])
    ]
)
data class IngredientAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "ingredient_id") val ingredientId: Long,
    @ColumnInfo(name = "alias_text") val aliasText: String,
    @ColumnInfo(name = "normalized_alias") val normalizedAlias: String,
    val language: String = "ar"
)

@Entity(
    tableName = "dosage_forms",
    indices = [Index(value = ["name_en"], unique = true)]
)
data class DosageFormEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 100,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false
)

@Entity(
    tableName = "measurement_units",
    indices = [Index(value = ["symbol"], unique = true)]
)
data class MeasurementUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val symbol: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 100,
    @ColumnInfo(name = "is_compound") val isCompound: Boolean = false,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false
)

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "flag_emoji") val flagEmoji: String = "",
    val symbol: String = "",
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 100,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false
)

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplier_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = DosageFormEntity::class,
            parentColumns = ["id"],
            childColumns = ["dosage_form_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CurrencyEntity::class,
            parentColumns = ["code"],
            childColumns = ["currency_code"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["supplier_id"]),
        Index(value = ["dosage_form_id"]),
        Index(value = ["currency_code"]),
        Index(value = ["expiry_date_epoch_day"]),
        Index(value = ["name_ar"]),
        Index(value = ["name_en"]),
        Index(value = ["normalized_search"])
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "supplier_id") val supplierId: Long,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "normalized_search") val normalizedSearch: String,
    @ColumnInfo(name = "strength_value") val strengthValue: Double? = null,
    @ColumnInfo(name = "strength_unit") val strengthUnit: String? = null,
    @ColumnInfo(name = "ingredient_ar") val ingredientAr: String = "",
    @ColumnInfo(name = "ingredient_en") val ingredientEn: String = "",
    @ColumnInfo(name = "is_compound_ingredient") val isCompoundIngredient: Boolean = false,
    @ColumnInfo(name = "compound_components") val compoundComponents: String = "",
    val quantity: Double = 0.0,
    @ColumnInfo(name = "dosage_form_id") val dosageFormId: Long? = null,
    @ColumnInfo(name = "dosage_form_ar") val dosageFormAr: String = "",
    @ColumnInfo(name = "dosage_form_en") val dosageFormEn: String = "",
    val price: Double = 0.0,
    @ColumnInfo(name = "currency_code") val currencyCode: String = "YER",
    @ColumnInfo(name = "expiry_date_epoch_day") val expiryDateEpochDay: Long? = null,
    @ColumnInfo(name = "quotation_date_epoch_day") val quotationDateEpochDay: Long? = null,
    @ColumnInfo(name = "image_path") val imagePath: String? = null,
    @ColumnInfo(name = "thumbnail_path") val thumbnailPath: String? = null,
    @ColumnInfo(name = "audio_path") val audioPath: String? = null,
    @ColumnInfo(name = "audio_file_name") val audioFileName: String? = null,
    @ColumnInfo(name = "audio_mime_type") val audioMimeType: String? = null,
    @ColumnInfo(name = "audio_size_bytes") val audioSizeBytes: Long? = null,
    @ColumnInfo(name = "audio_duration_ms") val audioDurationMs: Long? = null,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "product_ingredients",
    primaryKeys = ["product_id", "ingredient_id"],
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ActiveIngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredient_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["product_id"]),
        Index(value = ["ingredient_id"])
    ]
)
data class ProductIngredientEntity(
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "ingredient_id") val ingredientId: Long,
    @ColumnInfo(name = "display_order") val displayOrder: Int = 0,
    @ColumnInfo(name = "strength_note") val strengthNote: String = ""
)

@Entity(
    tableName = "product_media",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["product_id"])]
)
data class ProductMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "media_type") val mediaType: String, // IMAGE or AUDIO
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "file_name") val fileName: String = "",
    @ColumnInfo(name = "mime_type") val mimeType: String = "",
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long = 0L,
    @ColumnInfo(name = "duration_ms") val durationMs: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expiry_alert_settings")
data class ExpiryAlertSettingsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "alerts_enabled") val alertsEnabled: Boolean = true,
    @ColumnInfo(name = "early_alert_days") val earlyAlertDays: Int = 60,
    @ColumnInfo(name = "early_alert_value") val earlyAlertValue: Int = 2,
    @ColumnInfo(name = "early_alert_unit") val earlyAlertUnit: String = "MONTHS", // DAYS, MONTHS, YEARS
    @ColumnInfo(name = "important_days") val importantDays: Int = 30,
    @ColumnInfo(name = "urgent_days") val urgentDays: Int = 7,
    @ColumnInfo(name = "critical_days") val criticalDays: Int = 1,
    @ColumnInfo(name = "expired_alert_enabled") val expiredAlertEnabled: Boolean = true,
    @ColumnInfo(name = "persistent_status_notification") val persistentStatusNotification: Boolean = false,
    @ColumnInfo(name = "exact_alarm_enabled") val exactAlarmEnabled: Boolean = false,
    @ColumnInfo(name = "max_audio_size_mb") val maxAudioSizeMb: Int = 25,
    @ColumnInfo(name = "check_hour") val checkHour: Int = 9,
    @ColumnInfo(name = "check_minute") val checkMinute: Int = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scheduled_expiry_alerts",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["product_id", "alert_level", "expiry_date_epoch_day"], unique = true),
        Index(value = ["trigger_time_millis"])
    ]
)
data class ScheduledExpiryAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "alert_level") val alertLevel: String,
    @ColumnInfo(name = "expiry_date_epoch_day") val expiryDateEpochDay: Long,
    @ColumnInfo(name = "scheduled_epoch_day") val scheduledEpochDay: Long,
    @ColumnInfo(name = "trigger_time_millis") val triggerTimeMillis: Long,
    @ColumnInfo(name = "is_triggered") val isTriggered: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notification_history",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["product_id", "alert_level", "expiry_date_epoch_day"], unique = true),
        Index(value = ["supplier_id"]),
        Index(value = ["sent_at_millis"]),
        Index(value = ["is_read"])
    ]
)
data class NotificationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "supplier_id") val supplierId: Long? = null,
    @ColumnInfo(name = "product_name_snapshot") val productNameSnapshot: String,
    @ColumnInfo(name = "supplier_name_snapshot") val supplierNameSnapshot: String,
    @ColumnInfo(name = "alert_level") val alertLevel: String,
    @ColumnInfo(name = "expiry_date_epoch_day") val expiryDateEpochDay: Long,
    @ColumnInfo(name = "days_remaining") val daysRemaining: Long,
    val title: String,
    val message: String,
    @ColumnInfo(name = "sent_at_millis") val sentAtMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "is_read") val isRead: Boolean = false
)
