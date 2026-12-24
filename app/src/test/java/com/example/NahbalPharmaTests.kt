package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlertLevel
import com.example.data.local.ExpiryAlertSettingsEntity
import com.example.data.local.ExpiryBucket
import com.example.data.local.ExpiryEvaluator
import com.example.data.local.NahbalDatabase
import com.example.data.local.ProductEntity
import com.example.data.local.ProductIngredientEntity
import com.example.data.local.ReferenceDataSeed
import com.example.data.local.SupplierEntity
import com.example.util.DateUtils
import com.example.util.FormatUtils
import com.example.util.TextNormalizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NahbalPharmaTests {

    private lateinit var context: Context
    private lateinit var db: NahbalDatabase

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NahbalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ReferenceDataSeed.ensureSeeded(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun referenceDatasetsMeetAllRequirements() = runBlocking {
        val ingredientCount = db.activeIngredientDao().countAll()
        assertTrue("Expected at least 1000 active ingredients, got $ingredientCount", ingredientCount >= 1000)

        val units = db.referenceDao().observeUnits().first()
        assertEquals("mg", units.first().symbol)
        assertTrue(units.any { it.symbol == "mg/5ml" && it.isCompound })
        assertTrue(units.any { it.symbol == "IU/ml" && it.isCompound })
        assertTrue(units.size >= 26)

        val forms = db.referenceDao().observeDosageForms().first()
        assertTrue(forms.size >= 26)
        assertTrue(forms.any { it.nameEn == "Tablets" && it.nameAr == "أقراص" })
        assertTrue(forms.any { it.nameEn == "Lozenges" && it.nameAr == "أقراص استحلاب" })

        val currencies = db.referenceDao().observeCurrencies().first()
        assertEquals("YER", currencies[0].code)
        assertEquals("SAR", currencies[1].code)
        assertEquals("USD", currencies[2].code)
        assertTrue(currencies.size >= 150)
    }

    @Test
    fun bilingualInstantAutocompleteWorksForAllRequiredExamples() = runBlocking {
        val dao = db.activeIngredientDao()

        val cef = dao.search(TextNormalizer.normalize("cef"))
        assertTrue(cef.any { it.nameEn.equals("Ceftriaxone", ignoreCase = true) })
        assertTrue(cef.any { it.nameEn.equals("Cefixime", ignoreCase = true) })
        assertTrue(cef.any { it.nameEn.equals("Cefuroxime", ignoreCase = true) })

        val amo = dao.search(TextNormalizer.normalize("amo"))
        assertTrue(amo.any { it.nameEn == "Amoxicillin" })
        assertTrue(amo.any { it.nameEn == "Amoxicillin + Clavulanic Acid" && it.isCompound })

        val arCef = dao.search(TextNormalizer.normalize("سفت"))
        assertTrue(arCef.any { it.nameEn == "Ceftriaxone" })
        assertTrue(arCef.any { it.nameEn == "Cefixime" })
        assertTrue(arCef.any { it.nameEn == "Cefotaxime" })

        val arCef2 = dao.search(TextNormalizer.normalize("سيف"))
        assertTrue(arCef2.any { it.nameEn == "Ceftriaxone" })
    }

    @Test
    fun supplierUpdateReflectsInProductsAndTransferReassignsSafely() = runBlocking {
        val s1 = db.supplierDao().insertSupplier(
            SupplierEntity(name = "شركة النور الدوائية", normalizedName = TextNormalizer.normalize("شركة النور الدوائية"))
        )
        val s2 = db.supplierDao().insertSupplier(
            SupplierEntity(name = "مؤسسة الشفاء", normalizedName = TextNormalizer.normalize("مؤسسة الشفاء"))
        )
        val pid = db.productDao().insertProduct(
            ProductEntity(
                supplierId = s1,
                nameAr = "سيفترياكسون",
                nameEn = "Ceftriaxone",
                normalizedSearch = TextNormalizer.buildProductSearchIndex(
                    "سيفترياكسون", "Ceftriaxone", "سيفترياكسون", "Ceftriaxone", 1.0, "g", "شركة النور الدوائية"
                ),
                strengthValue = 1.0,
                strengthUnit = "g",
                ingredientAr = "سيفترياكسون",
                ingredientEn = "Ceftriaxone",
                quantity = 250.0,
                dosageFormAr = "حقن",
                dosageFormEn = "Injection",
                price = 1200.0,
                currencyCode = "YER"
            )
        )

        // Updating supplier name updates joined product display automatically
        val old = db.supplierDao().getSupplierById(s1)!!
        db.supplierDao().updateSupplier(old.copy(name = "شركة النور المحدثة", normalizedName = TextNormalizer.normalize("شركة النور المحدثة")))
        val updatedView = db.productDao().getProductDetailsById(pid)!!
        assertEquals("شركة النور المحدثة", updatedView.supplierName)

        // Transfer & delete moves product cleanly to s2
        db.supplierDao().transferAndDeleteSupplier(s1, s2)
        assertEquals(null, db.supplierDao().getSupplierById(s1))
        val movedView = db.productDao().getProductDetailsById(pid)!!
        assertEquals(s2, movedView.product.supplierId)
        assertEquals("مؤسسة الشفاء", movedView.supplierName)
    }

    @Test
    fun expiryEvaluatorHandlesAllLevelsCorrectly() {
        val settings = ExpiryAlertSettingsEntity(
            earlyAlertDays = 60,
            importantDays = 30,
            urgentDays = 7,
            criticalDays = 1
        )
        val today = DateUtils.toEpochDay(2026, 11, 24)

        val valid = ExpiryEvaluator.evaluate(today + 120, settings, today)
        assertEquals(AlertLevel.VALID, valid.level)
        assertEquals(ExpiryBucket.VALID, valid.bucket)

        val early = ExpiryEvaluator.evaluate(today + 45, settings, today)
        assertEquals(AlertLevel.EARLY, early.level)
        assertEquals(ExpiryBucket.APPROACHING, early.bucket)

        val important = ExpiryEvaluator.evaluate(today + 25, settings, today)
        assertEquals(AlertLevel.IMPORTANT, important.level)
        assertEquals(ExpiryBucket.APPROACHING, important.bucket)

        val urgent = ExpiryEvaluator.evaluate(today + 5, settings, today)
        assertEquals(AlertLevel.URGENT, urgent.level)
        assertEquals(ExpiryBucket.URGENT, urgent.bucket)

        val critical = ExpiryEvaluator.evaluate(today + 1, settings, today)
        assertEquals(AlertLevel.CRITICAL, critical.level)
        assertEquals(ExpiryBucket.URGENT, critical.bucket)

        val expired = ExpiryEvaluator.evaluate(today - 3, settings, today)
        assertEquals(AlertLevel.EXPIRED, expired.level)
        assertEquals(ExpiryBucket.EXPIRED, expired.bucket)
    }

    @Test
    fun productSearchAndFormattersPreserveIndependentFields() = runBlocking {
        val sId = db.supplierDao().insertSupplier(
            SupplierEntity(name = "شركة نهبل", normalizedName = TextNormalizer.normalize("شركة نهبل"))
        )
        val amoxClav = db.activeIngredientDao().search("amoxicillin + clavulanic").first()
        db.productDao().saveProductWithLinks(
            product = ProductEntity(
                supplierId = sId,
                nameAr = "أوغمنتين",
                nameEn = "Augmentin",
                normalizedSearch = TextNormalizer.buildProductSearchIndex(
                    "أوغمنتين", "Augmentin", amoxClav.nameAr, amoxClav.nameEn, 625.0, "mg", "شركة نهبل"
                ),
                strengthValue = 625.0,
                strengthUnit = "mg",
                ingredientAr = amoxClav.nameAr,
                ingredientEn = amoxClav.nameEn,
                isCompoundIngredient = true,
                compoundComponents = amoxClav.componentsText,
                quantity = 120.5,
                price = 3500.0,
                currencyCode = "YER"
            ),
            ingredientIds = listOf(amoxClav.id),
            mediaList = emptyList()
        )

        val foundByAlias = db.productDao().observeProducts(null, TextNormalizer.normalize("co-amoxiclav")).first()
        assertFalse(foundByAlias.isEmpty())
        assertEquals(625.0, foundByAlias.first().product.strengthValue!!, 0.001)
        assertEquals("mg", foundByAlias.first().product.strengthUnit)
        assertEquals(120.5, foundByAlias.first().product.quantity, 0.001)
        assertEquals(3500.0, foundByAlias.first().product.price, 0.001)
        assertEquals("YER", foundByAlias.first().product.currencyCode)
        assertTrue(FormatUtils.formatPrice(1200.0, "YER").contains("1,200 YER"))
    }
}
