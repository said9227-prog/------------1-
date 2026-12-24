package com.example.data.repository

import android.content.Context
import com.example.alerts.ExpiryNotificationManager
import com.example.data.local.ActiveIngredientEntity
import com.example.data.local.CurrencyEntity
import com.example.data.local.DosageFormEntity
import com.example.data.local.ExpiryAlertSettingsEntity
import com.example.data.local.IngredientAliasEntity
import com.example.data.local.IngredientSuggestion
import com.example.data.local.MeasurementUnitEntity
import com.example.data.local.NahbalDatabase
import com.example.data.local.NotificationHistoryEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ProductFormDraft
import com.example.data.local.ProductListItem
import com.example.data.local.ProductMediaEntity
import com.example.data.local.SupplierEntity
import com.example.data.local.SupplierWithCount
import com.example.media.MediaStorageManager
import com.example.util.FormatUtils
import com.example.util.TextNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed class RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>()
    data class Error(val messageAr: String) : RepoResult<Nothing>()
}

class NahbalRepository(
    private val context: Context,
    private val db: NahbalDatabase,
    val mediaStorage: MediaStorageManager
) {
    private val supplierDao = db.supplierDao()
    private val productDao = db.productDao()
    private val ingredientDao = db.activeIngredientDao()
    private val refDao = db.referenceDao()
    private val alertDao = db.alertDao()

    // Reactive streams
    fun observeSuppliersWithCount(): Flow<List<SupplierWithCount>> =
        supplierDao.observeSuppliersWithCount()

    fun observeAllSuppliers(): Flow<List<SupplierEntity>> =
        supplierDao.observeAllSuppliers()

    fun observeProducts(supplierId: Long?, rawQuery: String): Flow<List<ProductListItem>> =
        productDao.observeProducts(supplierId, TextNormalizer.normalize(rawQuery))

    fun observeProductById(productId: Long): Flow<ProductListItem?> =
        productDao.observeProductById(productId)

    fun observeProductIngredients(productId: Long): Flow<List<ActiveIngredientEntity>> =
        productDao.observeIngredientsForProduct(productId)

    fun observeUnits(): Flow<List<MeasurementUnitEntity>> = refDao.observeUnits()
    fun observeDosageForms(): Flow<List<DosageFormEntity>> = refDao.observeDosageForms()
    fun observeCurrencies(): Flow<List<CurrencyEntity>> = refDao.observeCurrencies()

    fun observeSettings(): Flow<ExpiryAlertSettingsEntity> =
        alertDao.observeSettings().map { it ?: ExpiryAlertSettingsEntity() }

    fun observeNotificationHistory(
        unreadOnly: Boolean = false,
        supplierId: Long? = null,
        alertLevel: String? = null
    ): Flow<List<NotificationHistoryEntity>> =
        alertDao.observeHistory(unreadOnly, supplierId, alertLevel)

    fun observeUnreadNotificationCount(): Flow<Int> = alertDao.observeUnreadCount()

    // Suppliers
    suspend fun saveSupplier(
        id: Long = 0L,
        name: String,
        phone: String = "",
        email: String = "",
        address: String = "",
        notes: String = ""
    ): RepoResult<Long> = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return@withContext RepoResult.Error("يرجى إدخال اسم المورد.")
        }
        try {
            val now = System.currentTimeMillis()
            val savedId = if (id == 0L) {
                supplierDao.insertSupplier(
                    SupplierEntity(
                        name = trimmed,
                        normalizedName = TextNormalizer.normalize(trimmed),
                        phone = phone.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        notes = notes.trim(),
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val existing = supplierDao.getSupplierById(id)
                    ?: return@withContext RepoResult.Error("المورد غير موجود.")
                supplierDao.updateSupplier(
                    existing.copy(
                        name = trimmed,
                        normalizedName = TextNormalizer.normalize(trimmed),
                        phone = phone.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        notes = notes.trim(),
                        updatedAt = now
                    )
                )
                id
            }
            // Refresh notifications snapshot on next check if needed
            RepoResult.Success(savedId)
        } catch (_: Exception) {
            RepoResult.Error("تعذر حفظ بيانات المورد. يرجى المحاولة مرة أخرى.")
        }
    }

    suspend fun countProductsForSupplier(supplierId: Long): Int = withContext(Dispatchers.IO) {
        supplierDao.countProductsForSupplier(supplierId)
    }

    suspend fun deleteSupplier(supplierId: Long): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val count = supplierDao.countProductsForSupplier(supplierId)
            if (count > 0) {
                return@withContext RepoResult.Error(
                    "لا يمكن حذف هذا المورد لوجود $count صنف مرتبط به. انقل الأصناف إلى مورد آخر أولًا."
                )
            }
            supplierDao.deleteSupplierById(supplierId)
            RepoResult.Success(Unit)
        } catch (_: Exception) {
            RepoResult.Error("تعذر حذف المورد لوجود سجلات مرتبطة به.")
        }
    }

    suspend fun transferProductsAndDeleteSupplier(
        fromSupplierId: Long,
        toSupplierId: Long
    ): RepoResult<Unit> = withContext(Dispatchers.IO) {
        if (fromSupplierId == toSupplierId) {
            return@withContext RepoResult.Error("يرجى اختيار مورد آخر مختلف لنقل الأصناف إليه.")
        }
        try {
            supplierDao.transferAndDeleteSupplier(fromSupplierId, toSupplierId)
            ExpiryNotificationManager.enqueueImmediateCheck(context)
            RepoResult.Success(Unit)
        } catch (_: Exception) {
            RepoResult.Error("تعذر نقل الأصناف وحذف المورد.")
        }
    }

    // Active Ingredients autocomplete & custom additions
    suspend fun searchIngredients(query: String, limit: Int = 25): List<IngredientSuggestion> =
        withContext(Dispatchers.IO) {
            val norm = TextNormalizer.normalize(query)
            if (norm.isEmpty()) return@withContext emptyList()
            ingredientDao.search(norm, limit)
        }

    suspend fun countActiveIngredients(): Int = withContext(Dispatchers.IO) {
        ingredientDao.countAll()
    }

    suspend fun addCustomIngredient(
        nameAr: String,
        nameEn: String,
        isCompound: Boolean = false,
        componentsText: String = ""
    ): RepoResult<ActiveIngredientEntity> = withContext(Dispatchers.IO) {
        val en = nameEn.trim()
        val ar = nameAr.trim()
        if (en.isEmpty() && ar.isEmpty()) {
            return@withContext RepoResult.Error("يرجى إدخال اسم المادة العلمية بالعربية أو الإنجليزية.")
        }
        val finalEn = en.ifEmpty { ar }
        val finalAr = ar.ifEmpty { en }
        val normEn = TextNormalizer.normalize(finalEn)
        try {
            val existing = ingredientDao.findByNormalizedEn(normEn)
            if (existing != null) return@withContext RepoResult.Success(existing)
            val entity = ActiveIngredientEntity(
                nameEn = finalEn,
                nameAr = finalAr,
                normalizedEn = normEn,
                normalizedAr = TextNormalizer.normalize(finalAr),
                isCompound = isCompound,
                componentsText = componentsText.trim(),
                isCustom = true
            )
            val id = ingredientDao.insertOne(entity)
            val resolved = if (id > 0L) entity.copy(id = id) else ingredientDao.findByNormalizedEn(normEn)!!
            RepoResult.Success(resolved)
        } catch (_: Exception) {
            RepoResult.Error("تعذر إضافة المادة العلمية الجديدة.")
        }
    }

    // Custom Measurement Units & Dosage Forms
    suspend fun addCustomUnit(symbol: String, nameAr: String, nameEn: String): RepoResult<MeasurementUnitEntity> =
        withContext(Dispatchers.IO) {
            val sym = symbol.trim()
            if (sym.isEmpty()) return@withContext RepoResult.Error("يرجى إدخال رمز الوحدة.")
            try {
                val unit = MeasurementUnitEntity(
                    symbol = sym,
                    nameAr = nameAr.trim().ifEmpty { sym },
                    nameEn = nameEn.trim().ifEmpty { sym },
                    sortOrder = 200,
                    isCompound = sym.contains("/"),
                    isCustom = true
                )
                val id = refDao.insertUnit(unit)
                RepoResult.Success(unit.copy(id = id))
            } catch (_: Exception) {
                RepoResult.Error("تعذر إضافة وحدة القياس.")
            }
        }

    suspend fun addCustomDosageForm(nameAr: String, nameEn: String): RepoResult<DosageFormEntity> =
        withContext(Dispatchers.IO) {
            val ar = nameAr.trim()
            val en = nameEn.trim()
            if (ar.isEmpty() && en.isEmpty()) {
                return@withContext RepoResult.Error("يرجى إدخال اسم الشكل العلاجي.")
            }
            try {
                val form = DosageFormEntity(
                    nameEn = en.ifEmpty { ar },
                    nameAr = ar.ifEmpty { en },
                    sortOrder = 200,
                    isCustom = true
                )
                val id = refDao.insertDosageForm(form)
                RepoResult.Success(form.copy(id = id))
            } catch (_: Exception) {
                RepoResult.Error("تعذر إضافة الشكل العلاجي.")
            }
        }

    // Products
    suspend fun loadDraftForEdit(productId: Long): ProductFormDraft? = withContext(Dispatchers.IO) {
        val product = productDao.getProductById(productId) ?: return@withContext null
        val ingIds = productDao.getIngredientIdsForProduct(productId)
        ProductFormDraft(
            id = product.id,
            supplierId = product.supplierId,
            nameAr = product.nameAr,
            nameEn = product.nameEn,
            strengthValueText = product.strengthValue?.let { FormatUtils.formatNumber(it) }.orEmpty(),
            strengthUnit = product.strengthUnit ?: "mg",
            ingredientAr = product.ingredientAr,
            ingredientEn = product.ingredientEn,
            selectedIngredientIds = ingIds,
            isCompoundIngredient = product.isCompoundIngredient,
            compoundComponents = product.compoundComponents,
            quantityText = FormatUtils.formatNumber(product.quantity),
            dosageFormId = product.dosageFormId,
            dosageFormAr = product.dosageFormAr,
            dosageFormEn = product.dosageFormEn,
            priceText = FormatUtils.formatNumber(product.price),
            currencyCode = product.currencyCode,
            expiryDateEpochDay = product.expiryDateEpochDay,
            quotationDateEpochDay = product.quotationDateEpochDay,
            imagePath = product.imagePath,
            thumbnailPath = product.thumbnailPath,
            audioPath = product.audioPath,
            audioFileName = product.audioFileName,
            audioMimeType = product.audioMimeType,
            audioSizeBytes = product.audioSizeBytes,
            audioDurationMs = product.audioDurationMs,
            notes = product.notes
        )
    }

    suspend fun saveProduct(draft: ProductFormDraft): RepoResult<Long> = withContext(Dispatchers.IO) {
        val supplierId = draft.supplierId
            ?: return@withContext RepoResult.Error("يرجى اختيار المورد أولًا.")
        val nameAr = draft.nameAr.trim()
        val nameEn = draft.nameEn.trim()
        if (nameAr.isEmpty() && nameEn.isEmpty()) {
            return@withContext RepoResult.Error("يرجى إدخال اسم الصنف باللغة العربية أو الإنجليزية.")
        }

        val strengthVal = if (draft.strengthValueText.isBlank()) {
            null
        } else {
            val parsed = FormatUtils.parseFlexibleNumber(draft.strengthValueText)
                ?: return@withContext RepoResult.Error("قيمة تركيز العلاج غير صالحة.")
            if (parsed <= 0.0) {
                return@withContext RepoResult.Error("يجب أن يكون تركيز العلاج أكبر من الصفر.")
            }
            parsed
        }
        val strengthUnit = if (strengthVal != null) {
            draft.strengthUnit.trim().ifEmpty {
                return@withContext RepoResult.Error("يرجى اختيار وحدة قياس التركيز.")
            }
        } else {
            draft.strengthUnit.trim().takeIf { it.isNotEmpty() }
        }

        val quantity = if (draft.quantityText.isBlank()) {
            0.0
        } else {
            val parsed = FormatUtils.parseFlexibleNumber(draft.quantityText)
                ?: return@withContext RepoResult.Error("قيمة الكمية غير صالحة.")
            if (parsed < 0.0) {
                return@withContext RepoResult.Error("لا يمكن أن تكون الكمية سالبة.")
            }
            parsed
        }

        val price = if (draft.priceText.isBlank()) {
            0.0
        } else {
            val parsed = FormatUtils.parseFlexibleNumber(draft.priceText)
                ?: return@withContext RepoResult.Error("قيمة السعر غير صالحة.")
            if (parsed < 0.0) {
                return@withContext RepoResult.Error("لا يمكن أن يكون السعر سالبًا.")
            }
            parsed
        }

        val supplier = supplierDao.getSupplierById(supplierId)
            ?: return@withContext RepoResult.Error("المورد المختار غير موجود.")

        val aliases = if (draft.selectedIngredientIds.isNotEmpty()) {
            ingredientDao.getAliasesForIngredients(draft.selectedIngredientIds)
        } else {
            emptyList()
        }

        val existing = if (draft.id != 0L) productDao.getProductById(draft.id) else null
        val now = System.currentTimeMillis()
        val searchIndex = TextNormalizer.buildProductSearchIndex(
            nameAr = nameAr,
            nameEn = nameEn,
            ingredientAr = draft.ingredientAr,
            ingredientEn = draft.ingredientEn,
            strengthValue = strengthVal,
            strengthUnit = strengthUnit,
            supplierName = supplier.name,
            aliases = aliases
        )

        val entity = ProductEntity(
            id = draft.id,
            supplierId = supplierId,
            nameAr = nameAr,
            nameEn = nameEn,
            normalizedSearch = searchIndex,
            strengthValue = strengthVal,
            strengthUnit = strengthUnit,
            ingredientAr = draft.ingredientAr.trim(),
            ingredientEn = draft.ingredientEn.trim(),
            isCompoundIngredient = draft.isCompoundIngredient,
            compoundComponents = draft.compoundComponents.trim(),
            quantity = quantity,
            dosageFormId = draft.dosageFormId,
            dosageFormAr = draft.dosageFormAr.trim(),
            dosageFormEn = draft.dosageFormEn.trim(),
            price = price,
            currencyCode = draft.currencyCode.ifBlank { "YER" },
            expiryDateEpochDay = draft.expiryDateEpochDay,
            quotationDateEpochDay = draft.quotationDateEpochDay,
            imagePath = draft.imagePath,
            thumbnailPath = draft.thumbnailPath,
            audioPath = draft.audioPath,
            audioFileName = draft.audioFileName,
            audioMimeType = draft.audioMimeType,
            audioSizeBytes = draft.audioSizeBytes,
            audioDurationMs = draft.audioDurationMs,
            notes = draft.notes.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )

        val mediaRecords = mutableListOf<ProductMediaEntity>()
        if (!draft.imagePath.isNullOrBlank()) {
            mediaRecords += ProductMediaEntity(
                productId = draft.id,
                mediaType = "IMAGE",
                filePath = draft.imagePath,
                mimeType = "image/jpeg"
            )
        }
        if (!draft.audioPath.isNullOrBlank()) {
            mediaRecords += ProductMediaEntity(
                productId = draft.id,
                mediaType = "AUDIO",
                filePath = draft.audioPath,
                fileName = draft.audioFileName.orEmpty(),
                mimeType = draft.audioMimeType.orEmpty(),
                sizeBytes = draft.audioSizeBytes ?: 0L,
                durationMs = draft.audioDurationMs ?: 0L
            )
        }

        try {
            val savedId = productDao.saveProductWithLinks(
                product = entity,
                ingredientIds = draft.selectedIngredientIds,
                mediaList = mediaRecords
            )

            // Clean up replaced old media files if no longer referenced anywhere
            if (existing != null) {
                if (existing.imagePath != draft.imagePath && !existing.imagePath.isNullOrBlank()) {
                    if (productDao.countImageReferences(existing.imagePath) == 0) {
                        mediaStorage.deleteFileQuietly(existing.imagePath)
                    }
                }
                if (existing.thumbnailPath != draft.thumbnailPath && !existing.thumbnailPath.isNullOrBlank()) {
                    if (productDao.countImageReferences(existing.thumbnailPath) == 0) {
                        mediaStorage.deleteFileQuietly(existing.thumbnailPath)
                    }
                }
                if (existing.audioPath != draft.audioPath && !existing.audioPath.isNullOrBlank()) {
                    if (productDao.countAudioReferences(existing.audioPath) == 0) {
                        mediaStorage.deleteFileQuietly(existing.audioPath)
                    }
                }
            }

            // Re-evaluate expiry schedule & alerts immediately whenever product or expiry date changes
            alertDao.deleteScheduledForProduct(savedId)
            ExpiryNotificationManager.enqueueImmediateCheck(context)

            RepoResult.Success(savedId)
        } catch (_: Exception) {
            RepoResult.Error("تعذر حفظ بيانات الصنف في قاعدة البيانات.")
        }
    }

    suspend fun deleteProduct(productId: Long): RepoResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val product = productDao.getProductById(productId)
                ?: return@withContext RepoResult.Error("الصنف غير موجود.")

            // Cancel scheduled alerts and remove product (CASCADE removes links & alert history)
            alertDao.deleteScheduledForProduct(productId)
            productDao.deleteProductById(productId)

            // Clean up media files only if unused by any other record
            if (!product.imagePath.isNullOrBlank() && productDao.countImageReferences(product.imagePath) == 0) {
                mediaStorage.deleteFileQuietly(product.imagePath)
            }
            if (!product.thumbnailPath.isNullOrBlank() && productDao.countImageReferences(product.thumbnailPath) == 0) {
                mediaStorage.deleteFileQuietly(product.thumbnailPath)
            }
            if (!product.audioPath.isNullOrBlank() && productDao.countAudioReferences(product.audioPath) == 0) {
                mediaStorage.deleteFileQuietly(product.audioPath)
            }

            ExpiryNotificationManager.enqueueImmediateCheck(context)
            RepoResult.Success(Unit)
        } catch (_: Exception) {
            RepoResult.Error("تعذر حذف الصنف. يرجى المحاولة مرة أخرى.")
        }
    }

    // Settings & Alerts
    suspend fun updateSettings(settings: ExpiryAlertSettingsEntity) = withContext(Dispatchers.IO) {
        alertDao.upsertSettings(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
        ExpiryNotificationManager.enqueueImmediateCheck(context)
    }

    suspend fun runManualExpiryCheck(): Int = withContext(Dispatchers.IO) {
        ExpiryNotificationManager.evaluateAndDispatchAlerts(context)
    }

    suspend fun markNotificationRead(id: Long) = withContext(Dispatchers.IO) {
        alertDao.markRead(id)
    }

    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        alertDao.markAllRead()
    }

    suspend fun deleteNotification(id: Long) = withContext(Dispatchers.IO) {
        alertDao.deleteHistoryById(id)
    }

    suspend fun clearReadNotifications() = withContext(Dispatchers.IO) {
        alertDao.clearReadHistory()
    }
}
