package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SupplierEntity::class,
        ActiveIngredientEntity::class,
        IngredientAliasEntity::class,
        DosageFormEntity::class,
        MeasurementUnitEntity::class,
        CurrencyEntity::class,
        ProductEntity::class,
        ProductIngredientEntity::class,
        ProductMediaEntity::class,
        ExpiryAlertSettingsEntity::class,
        ScheduledExpiryAlertEntity::class,
        NotificationHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NahbalDatabase : RoomDatabase() {
    abstract fun supplierDao(): SupplierDao
    abstract fun productDao(): ProductDao
    abstract fun activeIngredientDao(): ActiveIngredientDao
    abstract fun referenceDao(): ReferenceDao
    abstract fun alertDao(): AlertDao

    companion object {
        const val DATABASE_NAME = "nahbal_pharma.db"

        @Volatile
        private var INSTANCE: NahbalDatabase? = null

        fun getInstance(context: Context): NahbalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NahbalDatabase::class.java,
                    DATABASE_NAME
                )
                    // Never silently wipe user inventory data on schema upgrade.
                    // Future schema versions must register explicit Migration(v, v+1) objects here.
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
