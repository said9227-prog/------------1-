package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {
    @Query(
        """
        SELECT s.*, COUNT(p.id) AS product_count
        FROM suppliers s
        LEFT JOIN products p ON p.supplier_id = s.id
        GROUP BY s.id
        ORDER BY s.name ASC
        """
    )
    fun observeSuppliersWithCount(): Flow<List<SupplierWithCount>>

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun observeAllSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    suspend fun getAllSuppliers(): List<SupplierEntity>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: Long): SupplierEntity?

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    fun observeSupplierById(id: Long): Flow<SupplierEntity?>

    @Query("SELECT COUNT(*) FROM products WHERE supplier_id = :supplierId")
    suspend fun countProductsForSupplier(supplierId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("UPDATE products SET supplier_id = :toSupplierId, updated_at = :now WHERE supplier_id = :fromSupplierId")
    suspend fun transferProducts(fromSupplierId: Long, toSupplierId: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM suppliers WHERE id = :supplierId")
    suspend fun deleteSupplierById(supplierId: Long)

    @Transaction
    suspend fun transferAndDeleteSupplier(fromSupplierId: Long, toSupplierId: Long) {
        transferProducts(fromSupplierId, toSupplierId)
        deleteSupplierById(fromSupplierId)
    }
}

@Dao
interface ProductDao {
    @Query(
        """
        SELECT p.*,
               s.name AS supplier_name,
               s.phone AS supplier_phone,
               s.email AS supplier_email,
               s.address AS supplier_address,
               c.flag_emoji AS currency_flag,
               c.name_ar AS currency_name_ar
        FROM products p
        INNER JOIN suppliers s ON s.id = p.supplier_id
        INNER JOIN currencies c ON c.code = p.currency_code
        WHERE (:supplierId IS NULL OR p.supplier_id = :supplierId)
          AND (
              :query = ''
              OR p.normalized_search LIKE '%' || :query || '%'
              OR EXISTS (
                  SELECT 1 FROM product_ingredients pi
                  INNER JOIN ingredient_aliases ia ON ia.ingredient_id = pi.ingredient_id
                  WHERE pi.product_id = p.id
                    AND ia.normalized_alias LIKE '%' || :query || '%'
              )
          )
        ORDER BY p.updated_at DESC
        """
    )
    fun observeProducts(supplierId: Long?, query: String): Flow<List<ProductListItem>>

    @Query(
        """
        SELECT p.*,
               s.name AS supplier_name,
               s.phone AS supplier_phone,
               s.email AS supplier_email,
               s.address AS supplier_address,
               c.flag_emoji AS currency_flag,
               c.name_ar AS currency_name_ar
        FROM products p
        INNER JOIN suppliers s ON s.id = p.supplier_id
        INNER JOIN currencies c ON c.code = p.currency_code
        WHERE p.id = :productId
        LIMIT 1
        """
    )
    fun observeProductById(productId: Long): Flow<ProductListItem?>

    @Query(
        """
        SELECT p.*,
               s.name AS supplier_name,
               s.phone AS supplier_phone,
               s.email AS supplier_email,
               s.address AS supplier_address,
               c.flag_emoji AS currency_flag,
               c.name_ar AS currency_name_ar
        FROM products p
        INNER JOIN suppliers s ON s.id = p.supplier_id
        INNER JOIN currencies c ON c.code = p.currency_code
        WHERE p.id = :productId
        LIMIT 1
        """
    )
    suspend fun getProductDetailsById(productId: Long): ProductListItem?

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    suspend fun getProductById(productId: Long): ProductEntity?

    @Query(
        """
        SELECT p.*,
               s.name AS supplier_name,
               s.phone AS supplier_phone,
               s.email AS supplier_email,
               s.address AS supplier_address,
               c.flag_emoji AS currency_flag,
               c.name_ar AS currency_name_ar
        FROM products p
        INNER JOIN suppliers s ON s.id = p.supplier_id
        INNER JOIN currencies c ON c.code = p.currency_code
        WHERE p.expiry_date_epoch_day IS NOT NULL
        ORDER BY p.expiry_date_epoch_day ASC
        """
    )
    suspend fun getAllProductsWithExpiry(): List<ProductListItem>

    @Query("SELECT COUNT(*) FROM products WHERE expiry_date_epoch_day IS NOT NULL")
    suspend fun countMonitoredProducts(): Int

    @Query("SELECT COUNT(*) FROM products WHERE image_path = :path OR thumbnail_path = :path")
    suspend fun countImageReferences(path: String): Int

    @Query("SELECT COUNT(*) FROM products WHERE audio_path = :path")
    suspend fun countAudioReferences(path: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    @Query("DELETE FROM product_ingredients WHERE product_id = :productId")
    suspend fun clearProductIngredients(productId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductIngredients(links: List<ProductIngredientEntity>)

    @Query(
        """
        SELECT ai.* FROM active_ingredients ai
        INNER JOIN product_ingredients pi ON pi.ingredient_id = ai.id
        WHERE pi.product_id = :productId
        ORDER BY pi.display_order ASC
        """
    )
    fun observeIngredientsForProduct(productId: Long): Flow<List<ActiveIngredientEntity>>

    @Query("SELECT ingredient_id FROM product_ingredients WHERE product_id = :productId ORDER BY display_order ASC")
    suspend fun getIngredientIdsForProduct(productId: Long): List<Long>

    @Query("DELETE FROM product_media WHERE product_id = :productId")
    suspend fun clearProductMedia(productId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductMedia(media: List<ProductMediaEntity>)

    @Query("SELECT * FROM product_media WHERE product_id = :productId ORDER BY created_at DESC")
    fun observeMediaForProduct(productId: Long): Flow<List<ProductMediaEntity>>

    @Transaction
    suspend fun saveProductWithLinks(
        product: ProductEntity,
        ingredientIds: List<Long>,
        mediaList: List<ProductMediaEntity>
    ): Long {
        val productId = if (product.id == 0L) {
            insertProduct(product)
        } else {
            updateProduct(product)
            product.id
        }
        clearProductIngredients(productId)
        if (ingredientIds.isNotEmpty()) {
            insertProductIngredients(
                ingredientIds.distinct().mapIndexed { idx, ingId ->
                    ProductIngredientEntity(productId = productId, ingredientId = ingId, displayOrder = idx)
                }
            )
        }
        clearProductMedia(productId)
        if (mediaList.isNotEmpty()) {
            insertProductMedia(mediaList.map { it.copy(productId = productId) })
        }
        return productId
    }
}

@Dao
interface ActiveIngredientDao {
    @Query("SELECT COUNT(*) FROM active_ingredients")
    suspend fun countAll(): Int

    @Query(
        """
        SELECT ai.id, ai.name_en, ai.name_ar, ai.is_compound, ai.components_text,
               (SELECT ia2.alias_text FROM ingredient_aliases ia2
                WHERE ia2.ingredient_id = ai.id AND ia2.normalized_alias LIKE '%' || :query || '%'
                LIMIT 1) AS matched_alias
        FROM active_ingredients ai
        LEFT JOIN ingredient_aliases ia ON ia.ingredient_id = ai.id
        WHERE ai.normalized_en LIKE '%' || :query || '%'
           OR ai.normalized_ar LIKE '%' || :query || '%'
           OR ia.normalized_alias LIKE '%' || :query || '%'
        GROUP BY ai.id
        ORDER BY
            CASE
                WHEN ai.normalized_en = :query OR ai.normalized_ar = :query THEN 0
                WHEN ai.normalized_en LIKE :query || '%' AND ai.name_en NOT LIKE '% %' AND ai.is_compound = 0 THEN 1
                WHEN ai.normalized_ar LIKE :query || '%' AND ai.is_compound = 0 THEN 2
                WHEN ai.normalized_en LIKE :query || '%' OR ai.normalized_ar LIKE :query || '%' THEN 3
                WHEN MAX(CASE WHEN ia.normalized_alias LIKE :query || '%' THEN 1 ELSE 0 END) = 1 THEN 4
                ELSE 5
            END,
            CASE WHEN (SELECT COUNT(*) FROM ingredient_aliases ia3 WHERE ia3.ingredient_id = ai.id) >= 2 THEN 0 ELSE 1 END,
            LENGTH(ai.name_en) ASC,
            ai.name_en ASC
        LIMIT :limit
        """
    )
    suspend fun search(query: String, limit: Int = 40): List<IngredientSuggestion>

    @Query("SELECT * FROM active_ingredients WHERE normalized_en = :normEn LIMIT 1")
    suspend fun findByNormalizedEn(normEn: String): ActiveIngredientEntity?

    @Query("SELECT alias_text FROM ingredient_aliases WHERE ingredient_id IN (:ids)")
    suspend fun getAliasesForIngredients(ids: List<Long>): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ActiveIngredientEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOne(item: ActiveIngredientEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAliases(aliases: List<IngredientAliasEntity>)

    @Query("SELECT id, name_en FROM active_ingredients")
    suspend fun getAllIdAndNameEn(): List<IngredientIdNamePair>
}

data class IngredientIdNamePair(
    val id: Long,
    val name_en: String
)

@Dao
interface ReferenceDao {
    // Measurement Units
    @Query("SELECT COUNT(*) FROM measurement_units")
    suspend fun countUnits(): Int

    @Query("SELECT * FROM measurement_units ORDER BY sort_order ASC, symbol ASC")
    fun observeUnits(): Flow<List<MeasurementUnitEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnits(units: List<MeasurementUnitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnit(unit: MeasurementUnitEntity): Long

    // Dosage Forms
    @Query("SELECT COUNT(*) FROM dosage_forms")
    suspend fun countDosageForms(): Int

    @Query("SELECT * FROM dosage_forms ORDER BY sort_order ASC, name_ar ASC")
    fun observeDosageForms(): Flow<List<DosageFormEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDosageForms(forms: List<DosageFormEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDosageForm(form: DosageFormEntity): Long

    // Currencies
    @Query("SELECT COUNT(*) FROM currencies")
    suspend fun countCurrencies(): Int

    @Query("SELECT * FROM currencies ORDER BY sort_order ASC, code ASC")
    fun observeCurrencies(): Flow<List<CurrencyEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCurrencies(currencies: List<CurrencyEntity>)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM expiry_alert_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<ExpiryAlertSettingsEntity?>

    @Query("SELECT * FROM expiry_alert_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): ExpiryAlertSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: ExpiryAlertSettingsEntity)

    // Scheduled alerts
    @Query("DELETE FROM scheduled_expiry_alerts WHERE product_id = :productId")
    suspend fun deleteScheduledForProduct(productId: Long)

    @Query("DELETE FROM scheduled_expiry_alerts")
    suspend fun clearAllScheduled()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduledAlerts(alerts: List<ScheduledExpiryAlertEntity>)

    @Query("SELECT * FROM scheduled_expiry_alerts WHERE is_triggered = 0 AND trigger_time_millis >= :now ORDER BY trigger_time_millis ASC LIMIT 1")
    suspend fun getNextPendingAlert(now: Long): ScheduledExpiryAlertEntity?

    // Notification History
    @Query(
        """
        SELECT * FROM notification_history
        WHERE (:unreadOnly = 0 OR is_read = 0)
          AND (:supplierId IS NULL OR supplier_id = :supplierId)
          AND (:alertLevel IS NULL OR alert_level = :alertLevel)
        ORDER BY sent_at_millis DESC
        """
    )
    fun observeHistory(
        unreadOnly: Boolean = false,
        supplierId: Long? = null,
        alertLevel: String? = null
    ): Flow<List<NotificationHistoryEntity>>

    @Query("SELECT COUNT(*) FROM notification_history WHERE is_read = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM notification_history
        WHERE product_id = :productId
          AND alert_level = :alertLevel
          AND expiry_date_epoch_day = :expiryEpochDay
        """
    )
    suspend fun countHistoryEntry(
        productId: Long,
        alertLevel: String,
        expiryEpochDay: Long
    ): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHistory(entry: NotificationHistoryEntity): Long

    @Query("UPDATE notification_history SET is_read = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notification_history SET is_read = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notification_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM notification_history WHERE is_read = 1")
    suspend fun clearReadHistory()
}
