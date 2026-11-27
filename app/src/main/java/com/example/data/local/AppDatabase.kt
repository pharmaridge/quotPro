package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.calculator.QuotationCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CustomerProfileEntity::class,
        QuotationEntity::class,
        QuotationItemEntity::class,
        ProjectStageEntity::class,
        MaterialRateEntity::class,
        LocalAccountEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun quotationDao(): QuotationDao
    abstract fun customerProfileDao(): CustomerProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customer_profiles` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `siteAddress` TEXT NOT NULL,
                        `companyOrLabel` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customer_profiles_ownerUserId` ON `customer_profiles` (`ownerUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customer_profiles_ownerUserId_fullName_phone` ON `customer_profiles` (`ownerUserId`, `fullName`, `phone`)")
                db.execSQL("ALTER TABLE `quotations` ADD COLUMN `customerId` INTEGER DEFAULT NULL REFERENCES `customer_profiles`(`id`) ON DELETE SET NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_ownerUserId` ON `quotations` (`ownerUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_customerId` ON `quotations` (`customerId`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "naijaquote_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.quotationDao()?.let { dao ->
                                    seedDefaultRates(dao)
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun ensureSeededRates(dao: QuotationDao) {
            if (dao.getAllRatesOnce().isEmpty()) {
                seedDefaultRates(dao)
            }
        }

        private suspend fun seedDefaultRates(dao: QuotationDao) {
            val entities = QuotationCalculator.defaultMarketRates.map { (key, pair) ->
                val category = when {
                    key.startsWith("alum_") -> "Aluminum"
                    key.startsWith("weld_") -> "Welding"
                    key.startsWith("wood_") || key.startsWith("roof_") || key.startsWith("carpenter_") -> "Woodwork & Roofing"
                    else -> "Blockwork & Masonry"
                }
                MaterialRateEntity(
                    rateKey = key,
                    label = pair.first,
                    category = category,
                    unitPriceNgn = pair.second
                )
            }
            dao.upsertRates(entities)
        }
    }
}
