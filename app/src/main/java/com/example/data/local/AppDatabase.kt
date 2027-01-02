// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
        ProjectEntity::class,
        QuotationEntity::class,
        QuotationItemEntity::class,
        ProjectStageEntity::class,
        MaterialRateEntity::class,
        ArtisanServiceEntity::class,
        LocalAccountEntity::class,
        PlatformSettingsEntity::class,
        SellerProductEntity::class,
        DirectoryRatingEntity::class,
        ToolListingEntity::class,
        AdvertSubscriptionEntity::class,
        SubscriptionPlanEntity::class,
        PortfolioSampleEntity::class,
        AboutPageContentEntity::class,
        AdvertPackageEntity::class
    ],
    version = 24,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun quotationDao(): QuotationDao
    abstract fun customerProfileDao(): CustomerProfileDao
    abstract fun projectDao(): ProjectDao
    abstract fun artisanServiceDao(): ArtisanServiceDao
    abstract fun sellerProductDao(): SellerProductDao
    abstract fun directoryRatingDao(): DirectoryRatingDao
    abstract fun toolListingDao(): ToolListingDao
    abstract fun advertDao(): AdvertDao
    abstract fun siteSabiGrowthDao(): SiteSabiGrowthDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `projects` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `customerId` INTEGER DEFAULT NULL,
                        `title` TEXT NOT NULL,
                        `siteAddress` TEXT NOT NULL,
                        `tradeCategory` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `startDateEpoch` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`customerId`) REFERENCES `customer_profiles`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_ownerUserId` ON `projects` (`ownerUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_customerId` ON `projects` (`customerId`)")

                db.execSQL("ALTER TABLE `quotations` ADD COLUMN `projectId` INTEGER DEFAULT NULL REFERENCES `projects`(`id`) ON DELETE SET NULL")
                db.execSQL("ALTER TABLE `quotations` ADD COLUMN `servicesSubtotal` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quotations_projectId` ON `quotations` (`projectId`)")

                db.execSQL("ALTER TABLE `material_rates` ADD COLUMN `unit` TEXT NOT NULL DEFAULT 'unit'")
                db.execSQL("ALTER TABLE `material_rates` ADD COLUMN `isCustom` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `material_rates` ADD COLUMN `ownerUserId` TEXT NOT NULL DEFAULT 'SYSTEM'")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_material_rates_category` ON `material_rates` (`category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_material_rates_ownerUserId` ON `material_rates` (`ownerUserId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `artisan_services` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `serviceCode` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `tradeCategory` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `unitLabel` TEXT NOT NULL,
                        `unitPriceNgn` REAL NOT NULL,
                        `estimatedDays` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_artisan_services_ownerUserId` ON `artisan_services` (`ownerUserId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_artisan_services_tradeCategory` ON `artisan_services` (`tradeCategory`)")

                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `maxQuotes` INTEGER NOT NULL DEFAULT -1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `allowedVerticals` TEXT NOT NULL DEFAULT 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `stageOrder` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `stageName` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `quotesUsed` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `pendingQuotesDelta` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE `local_accounts`
                    SET `quotesUsed` = (
                        SELECT COUNT(*)
                        FROM `quotations`
                        WHERE `quotations`.`ownerUserId` = `local_accounts`.`id`
                          AND `quotations`.`createdAt` >= `local_accounts`.`subscriptionStartEpoch`
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `quotations` ADD COLUMN `quoteUid` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `quotations` SET `quoteUid` = 'legacy-' || `id` WHERE `quoteUid` = ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `maxDevices` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `activeDevicesCount` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `pendingQuoteUidsCsv` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `local_accounts`
                    SET `allowedVerticals` = '$DEFAULT_VERTICALS_CSV'
                    WHERE `role` = 'ADMIN'
                       OR TRIM(`allowedVerticals`) = ''
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `material_rates` ADD COLUMN `unitQuantity` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `artisan_services` ADD COLUMN `unitQuantity` REAL NOT NULL DEFAULT 1.0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `local_accounts`
                    SET `allowedVerticals` = '$DEFAULT_VERTICALS_CSV'
                    WHERE `role` = 'ADMIN'
                       OR TRIM(`allowedVerticals`) = ''
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `artisan_services`
                    SET `tradeCategory` = 'General Engineering',
                        `name` = CASE
                            WHEN `serviceCode` = 'svc_site_supervision'
                                OR `name` = 'Site Engineer Structural Inspection & QA Sign-Off'
                            THEN 'Engineer Structural Inspection & QA Sign-Off'
                            ELSE `name`
                        END
                    WHERE `tradeCategory` = 'Site Engineering'
                       OR `serviceCode` = 'svc_site_supervision'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `local_accounts`
                    SET `allowedVerticals` = '$DEFAULT_VERTICALS_CSV'
                    WHERE `role` = 'ADMIN'
                       OR TRIM(`allowedVerticals`) = ''
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `local_accounts`
                    SET `allowedVerticals` = '$DEFAULT_VERTICALS_CSV'
                    WHERE `role` = 'ADMIN'
                       OR TRIM(`allowedVerticals`) = ''
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,PAINTING,ELECTRICAL,PLUMBING,SOLAR,TILING,POP,INTERLOCK,HVAC_AC,SECURITY_CCTV'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `customPlanPriceNgn` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `adminNotes` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `platform_settings` (
                        `id` INTEGER NOT NULL PRIMARY KEY,
                        `ownerContactPhone` TEXT NOT NULL,
                        `ownerWhatsAppNumber` TEXT NOT NULL,
                        `ownerBankName` TEXT NOT NULL,
                        `ownerAccountNumber` TEXT NOT NULL,
                        `ownerAccountName` TEXT NOT NULL,
                        `ownerPaymentInstructions` TEXT NOT NULL,
                        `ratePerDayNgn` REAL NOT NULL,
                        `ratePerVerticalNgn` REAL NOT NULL,
                        `ratePerQuoteNgn` REAL NOT NULL,
                        `quotesPerRateUnit` INTEGER NOT NULL,
                        `updatedAtEpoch` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `local_accounts`
                    SET `allowedVerticals` = '$DEFAULT_VERTICALS_CSV'
                    WHERE `role` = 'ADMIN'
                       OR TRIM(`allowedVerticals`) = ''
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,PAINTING,ELECTRICAL,PLUMBING,SOLAR,TILING,POP,INTERLOCK,HVAC_AC,SECURITY_CCTV'
                       OR `allowedVerticals` = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL'
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `quoteLimitPeriod` TEXT NOT NULL DEFAULT 'ENTIRE_PLAN'")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `quoteLimitCustomDays` INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `quoteWindowStartEpoch` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `local_accounts` SET `quoteWindowStartEpoch` = `subscriptionStartEpoch` WHERE `quoteWindowStartEpoch` = 0")
                db.execSQL("ALTER TABLE `platform_settings` ADD COLUMN `rateTimeUnit` TEXT NOT NULL DEFAULT 'PER_DAY'")
                db.execSQL("ALTER TABLE `platform_settings` ADD COLUMN `rateTimeCustomDays` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `platform_settings` ADD COLUMN `rateTimeAmountNgn` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `platform_settings` ADD COLUMN `rateQuotePeriod` TEXT NOT NULL DEFAULT 'ENTIRE_PLAN'")
                db.execSQL("ALTER TABLE `platform_settings` ADD COLUMN `rateQuoteCustomDays` INTEGER NOT NULL DEFAULT 30")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `attendantName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `contactNumbers` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `contactEmail` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `shopNumber` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `state` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `lga` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `marketOrPlaza` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `productCategories` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `seller_products` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `productUid` TEXT NOT NULL,
                        `sellerUserId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `brandOrSpec` TEXT NOT NULL,
                        `skuCode` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `unitLabel` TEXT NOT NULL,
                        `priceNgn` REAL NOT NULL,
                        `stockQuantity` INTEGER NOT NULL,
                        `isAvailable` INTEGER NOT NULL,
                        `isNegotiable` INTEGER NOT NULL,
                        `minOrderQuantity` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_seller_products_sellerUserId` ON `seller_products` (`sellerUserId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_seller_products_productUid` ON `seller_products` (`productUid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_seller_products_sellerUserId_category` ON `seller_products` (`sellerUserId`, `category`)")
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `latitude` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `longitude` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `locationUpdatedAt` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `sellerUserId` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `sellerName` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `sellerShopNumber` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `sellerProductUid` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `isPriceNegotiable` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `quotation_items` ADD COLUMN `sellerRating` REAL DEFAULT NULL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `directory_ratings_cache` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `targetType` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `targetLabel` TEXT NOT NULL,
                        `raterDeviceId` TEXT NOT NULL,
                        `raterName` TEXT NOT NULL,
                        `raterRole` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `comment` TEXT NOT NULL,
                        `avgRating` REAL NOT NULL,
                        `ratingCount` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_directory_ratings_cache_targetType_targetId` ON `directory_ratings_cache` (`targetType`, `targetId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_directory_ratings_cache_raterDeviceId` ON `directory_ratings_cache` (`raterDeviceId`)")
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `directory_ratings_cache` ADD COLUMN `raterUserId` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `directory_ratings_cache` ADD COLUMN `raterDeviceHint` TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_directory_ratings_cache_raterUserId` ON `directory_ratings_cache` (`raterUserId`)")
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tool_listings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `listingUid` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `toolName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `listingType` TEXT NOT NULL,
                        `toolCondition` TEXT NOT NULL,
                        `leaseRateNgn` REAL NOT NULL,
                        `leasePeriod` TEXT NOT NULL,
                        `salePriceNgn` REAL NOT NULL,
                        `depositNgn` REAL NOT NULL,
                        `quantityAvailable` INTEGER NOT NULL,
                        `isAvailable` INTEGER NOT NULL,
                        `isNegotiable` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `locationState` TEXT NOT NULL,
                        `locationLga` TEXT NOT NULL,
                        `locationArea` TEXT NOT NULL,
                        `contactPhone` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isSynced` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tool_listings_ownerUserId` ON `tool_listings` (`ownerUserId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tool_listings_listingUid` ON `tool_listings` (`listingUid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tool_listings_listingType_isAvailable` ON `tool_listings` (`listingType`, `isAvailable`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tool_listings_locationState_locationLga` ON `tool_listings` (`locationState`, `locationLga`)")
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `planTier` TEXT NOT NULL DEFAULT 'FREE'")
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `logoUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `seller_products` ADD COLUMN `imageUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tool_listings` ADD COLUMN `imageUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `advert_subscriptions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `advertiserUserId` TEXT DEFAULT NULL,
                        `advertiserBusinessName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `bannerImageUrl` TEXT NOT NULL,
                        `targetUrl` TEXT NOT NULL,
                        `contactPhone` TEXT NOT NULL,
                        `placement` TEXT NOT NULL,
                        `priceNgn` REAL NOT NULL,
                        `startEpoch` INTEGER NOT NULL,
                        `endEpoch` INTEGER NOT NULL,
                        `priority` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_advert_subscriptions_placement_isActive` ON `advert_subscriptions` (`placement`, `isActive`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_advert_subscriptions_endEpoch` ON `advert_subscriptions` (`endEpoch`)")
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `whatsappNumber` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `contactWhatsapp` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `adTier` TEXT NOT NULL DEFAULT 'ALL_USERS'")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `targetAudience` TEXT NOT NULL DEFAULT 'ALL'")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `targetVertical` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `targetState` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `targetLga` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `advert_subscriptions` ADD COLUMN `targetPlace` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subscription_plans` (
                        `planUid` TEXT NOT NULL PRIMARY KEY,
                        `roleGroup` TEXT NOT NULL,
                        `planTier` TEXT NOT NULL,
                        `planName` TEXT NOT NULL,
                        `tagline` TEXT NOT NULL,
                        `priceNgn` REAL NOT NULL,
                        `durationDays` INTEGER NOT NULL,
                        `maxQuotes` INTEGER NOT NULL,
                        `maxDevices` INTEGER NOT NULL,
                        `canEditDp` INTEGER NOT NULL,
                        `sampleImageSlots` INTEGER NOT NULL,
                        `canBulkCsv` INTEGER NOT NULL,
                        `canFlashDeals` INTEGER NOT NULL,
                        `canPriceAlerts` INTEGER NOT NULL,
                        `canListTools` INTEGER NOT NULL,
                        `searchPriorityBoost` INTEGER NOT NULL,
                        `verifiedBadge` INTEGER NOT NULL,
                        `customPdfLogo` INTEGER NOT NULL,
                        `benefitsText` TEXT NOT NULL,
                        `isTrialPlan` INTEGER NOT NULL,
                        `isDefaultFree` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `portfolio_samples` (
                        `sampleUid` TEXT NOT NULL PRIMARY KEY,
                        `ownerUserId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `caption` TEXT NOT NULL,
                        `isBlurred` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_portfolio_samples_ownerUserId` ON `portfolio_samples` (`ownerUserId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `about_page_content` (
                        `id` INTEGER NOT NULL PRIMARY KEY,
                        `companyName` TEXT NOT NULL,
                        `heroHeadline` TEXT NOT NULL,
                        `heroSubheadline` TEXT NOT NULL,
                        `mission` TEXT NOT NULL,
                        `vision` TEXT NOT NULL,
                        `executiveStory` TEXT NOT NULL,
                        `marketOpportunity` TEXT NOT NULL,
                        `goalsJson` TEXT NOT NULL,
                        `coreValuesJson` TEXT NOT NULL,
                        `metricsJson` TEXT NOT NULL,
                        `teamJson` TEXT NOT NULL,
                        `investorPitch` TEXT NOT NULL,
                        `partnerCtaHeadline` TEXT NOT NULL,
                        `partnerCtaBody` TEXT NOT NULL,
                        `officialWhatsapp` TEXT NOT NULL,
                        `officialPhone` TEXT NOT NULL,
                        `officialEmail` TEXT NOT NULL,
                        `headquarters` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `advert_packages` (
                        `packageUid` TEXT NOT NULL PRIMARY KEY,
                        `packageName` TEXT NOT NULL,
                        `adTier` TEXT NOT NULL,
                        `targetAudience` TEXT NOT NULL,
                        `scopeType` TEXT NOT NULL,
                        `targetVertical` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `priceNgn` REAL NOT NULL,
                        `durationDays` INTEGER NOT NULL,
                        `maxSlots` INTEGER NOT NULL,
                        `benefitsText` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "quoteridge_local.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24
                    )
                    .fallbackToDestructiveMigration(true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { database ->
                                    ensureSeededCatalog(database.quotationDao(), database.artisanServiceDao())
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun ensureSeededCatalog(dao: QuotationDao, serviceDao: ArtisanServiceDao) {
            seedMissingDefaultRates(dao)
            seedMissingDefaultServices(serviceDao)
        }

        private suspend fun seedMissingDefaultRates(dao: QuotationDao) {
            val existingKeys = dao.getAllRatesOnce().map { it.rateKey }.toSet()
            val missing = QuotationCalculator.defaultMarketRates
                .filterKeys { it !in existingKeys }
                .map { (key, pair) ->
                    val category = when {
                        key.startsWith("alum_") -> "Aluminum"
                        key.startsWith("weld_") -> "Welding"
                        key.startsWith("iron_") -> "Iron Bending"
                        key.startsWith("wood_") || key.startsWith("roof_") || key.startsWith("carpenter_") -> "Woodwork & Roofing"
                        key.startsWith("excav_") -> "Excavation & Concrete"
                        key.startsWith("plaster_") -> "Plastering & Rendering"
                        key.startsWith("paint_") -> "Painting"
                        key.startsWith("cab_") -> "Cabinetry & Joinery"
                        key.startsWith("glass_") -> "Glass & Cubicles"
                        key.startsWith("elec_") -> "Electrical"
                        key.startsWith("plumb_") -> "Plumbing"
                        key.startsWith("bore_") -> "Borehole & Water"
                        key.startsWith("solar_") -> "Solar & Power"
                        key.startsWith("tile_") -> "Tiling"
                        key.startsWith("pop_") -> "P.O.P. & Ceilings"
                        key.startsWith("interlock_") -> "Interlocking & Paving"
                        key.startsWith("land_") -> "Landscaping & Garden"
                        key.startsWith("hvac_") -> "HVAC & AC"
                        key.startsWith("sec_") -> "CCTV & Security"
                        key.startsWith("smart_") -> "Smart & Access"
                        key.startsWith("scaff_") -> "Scaffolding & Hire"
                        key.startsWith("arch_") -> "Architecture"
                        key.startsWith("eng_") -> "Site Engineering"
                        key.startsWith("surv_") -> "Survey & Geotech"
                        else -> "Blockwork & Masonry"
                    }
                    val unit = when {
                        key.endsWith("_6m") || key.endsWith("_12ft") || key.endsWith("_12m") || key.endsWith("_3m") || key.endsWith("_len") || key.endsWith("_riser") || key.endsWith("_20mm") || key.endsWith("_25mm") -> "length"
                        key.endsWith("_set_day") -> "set-day"
                        key.endsWith("_plank_day") -> "plank-day"
                        key.endsWith("_prop_day") -> "prop-day"
                        key.endsWith("_day") -> "day"
                        key.endsWith("_week") || key == "eng_weekly_supervision" -> "week"
                        key.endsWith("_visit") -> "visit"
                        key.endsWith("_view") -> "view"
                        key.endsWith("_report") -> "report"
                        key.endsWith("_batch") -> "batch"
                        key.endsWith("_plot") -> "plot"
                        key.endsWith("_beacon_unit") -> "beacon"
                        key.endsWith("_cum") -> "m³"
                        key.endsWith("_sqm") -> "m²"
                        key.endsWith("_ctn") -> "carton"
                        key.endsWith("_set") -> "set"
                        key.endsWith("_pkt") -> "packet"
                        key.endsWith("_20l") -> "bucket"
                        key.endsWith("_5l") -> "keg"
                        key.endsWith("_tin") || key.endsWith("_4l") -> "tin"
                        key.endsWith("_kit") -> "kit"
                        key.endsWith("_tonne") -> "tonne"
                        key.endsWith("_kg") -> "kg"
                        key.endsWith("_50kg") || key.endsWith("_40kg") || key.endsWith("_20kg") || key.endsWith("_bag") -> "bag"
                        key.endsWith("_roll") -> "roll"
                        key.endsWith("_5kg") || key.endsWith("_pack") -> "pack"
                        key.endsWith("_coil") -> "coil"
                        key.endsWith("_prop") || key.endsWith("_pole_unit") -> "pole"
                        key.endsWith("_camera_hd_unit") -> "camera"
                        key.endsWith("_door_slab") -> "door"
                        key == "pop_gypsum_board_4x8" -> "board"
                        key.endsWith("_4x8") || key.endsWith("_18mm") -> "sheet"
                        key.endsWith("_lot") -> "lot"
                        key.endsWith("_m") -> "meter"
                        key.endsWith("_avg") || key.endsWith("_per_point") || key.endsWith("_point") -> "point"
                        key.endsWith("_bar_labor") -> "bar"
                        key.endsWith("_450w") || key.endsWith("_550w") -> "panel"
                        key.startsWith("block_") -> "block"
                        else -> "unit"
                    }
                    MaterialRateEntity(
                        rateKey = key,
                        label = pair.first,
                        category = category,
                        unitPriceNgn = pair.second,
                        unit = unit,
                        isCustom = false,
                        ownerUserId = "SYSTEM"
                    )
                }
            if (missing.isNotEmpty()) {
                dao.upsertRates(missing)
            }
        }

        private suspend fun seedMissingDefaultServices(serviceDao: ArtisanServiceDao) {
            val existingCodes = serviceDao.getAllServicesOnce().map { it.serviceCode }.toSet()
            val defaults = listOf(
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_alum_survey",
                    name = "Aluminum Opening Laser Survey & Shop Drawing",
                    tradeCategory = "Aluminum",
                    description = "On-site millimeter measurement, sill/lintel check & cutting optimization",
                    unitLabel = "visit",
                    unitPriceNgn = 18000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_alum_silicone",
                    name = "Exterior Weatherproof Silicone & Flashing Sealing",
                    tradeCategory = "Aluminum",
                    description = "Perimeter structural silicone waterproofing per window/door opening",
                    unitLabel = "opening",
                    unitPriceNgn = 6500.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_weld_install",
                    name = "Heavy Gate Pillar Anchoring & Site Welding",
                    tradeCategory = "Welding",
                    description = "Concreting anchor plates, hinge alignment & on-site arc welding",
                    unitLabel = "gate/unit",
                    unitPriceNgn = 35000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_weld_finish",
                    name = "Anti-Rust Red Oxide & Spray Gloss Finishing",
                    tradeCategory = "Welding",
                    description = "Wire-brushing, priming & dual-coat automotive/gloss spray finish",
                    unitLabel = "set",
                    unitPriceNgn = 22000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_block_setout",
                    name = "Building Setting Out & Profile Board Alignment",
                    tradeCategory = "Blockwork & Masonry",
                    description = "Site pegging, squareness triangulation & foundation trench marking",
                    unitLabel = "project",
                    unitPriceNgn = 45000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_block_plaster",
                    name = "Sand-Cement Wall Rendering / Plastering",
                    tradeCategory = "Blockwork & Masonry",
                    description = "Smooth 12mm internal/external plaster coat workmanship",
                    unitLabel = "m²",
                    unitPriceNgn = 2200.0,
                    estimatedDays = 2
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_iron_bbs",
                    name = "Bar Bending Schedule (BBS) & Cut-Optimization Audit",
                    tradeCategory = "Iron Bending",
                    description = "BS 4449 cut-list preparation to minimize 12m rebar off-cut wastage on site",
                    unitLabel = "drawing",
                    unitPriceNgn = 28000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_iron_spacer_qa",
                    name = "Pre-Cast Rebar Cover & Binding Wire Inspection",
                    tradeCategory = "Iron Bending",
                    description = "Check concrete cover spacers, starter lap lengths & stirrup hook ties prior to casting",
                    unitLabel = "stage",
                    unitPriceNgn = 18000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_roof_treatment",
                    name = "Timber Anti-Termite Dipping & Treatment",
                    tradeCategory = "Woodwork & Roofing",
                    description = "Full brush/dip preservative application prior to truss assembly",
                    unitLabel = "bundle",
                    unitPriceNgn = 15000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_roof_formwork_prop",
                    name = "Decking Shuttering Bracing & Post-Cure De-Propping",
                    tradeCategory = "Woodwork & Roofing",
                    description = "Plumb alignment of formwork boxing, heavy prop wedging & controlled striking after 14–21 days",
                    unitLabel = "stage",
                    unitPriceNgn = 35000.0,
                    estimatedDays = 2
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_elec_megger",
                    name = "Megger Insulation & Phase Load Balancing Audit",
                    tradeCategory = "Electrical",
                    description = "Earth loop impedance check, circuit labeling & DB load balancing",
                    unitLabel = "building",
                    unitPriceNgn = 25000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_elec_avs_relay",
                    name = "Whole-House AVS Voltage Protector & Surge Installation",
                    tradeCategory = "Electrical",
                    description = "Protects inverter, ACs and appliances from PHCN surge spikes",
                    unitLabel = "unit",
                    unitPriceNgn = 32000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_plumb_pressure_test",
                    name = "PPR 6-Bar Hydrostatic Pressure & Leak Certification",
                    tradeCategory = "Plumbing",
                    description = "24-hour pressurized pipe hold test before tiling & plastering",
                    unitLabel = "unit",
                    unitPriceNgn = 20000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_plumb_tank_wash",
                    name = "Overhead Tank Stanchion Welding & Piping Hookup",
                    tradeCategory = "Plumbing",
                    description = "Elevate tank platform tie-in, overflow & automatic float valve",
                    unitLabel = "tank",
                    unitPriceNgn = 38000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_solar_audit",
                    name = "Energy Load Audit, Shading Survey & Breaker Separation",
                    tradeCategory = "Solar & Power",
                    description = "DB essential-load split so ACs/heaters bypass inverter bank",
                    unitLabel = "project",
                    unitPriceNgn = 28000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_tiling_screed_level",
                    name = "Laser-Datum Floor Leveling & Slope Screeding",
                    tradeCategory = "Tiling",
                    description = "Laser check across rooms & wet-zone drainage fall preparation",
                    unitLabel = "m²",
                    unitPriceNgn = 1600.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_tiling_wet_waterproof",
                    name = "Bathroom / Balcony Waterproof Membrane Tanking",
                    tradeCategory = "Tiling",
                    description = "Two-coat flexible cementitious waterproofing under wet wall/floor tiles",
                    unitLabel = "bathroom",
                    unitPriceNgn = 24000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_pop_casting_bench",
                    name = "Custom P.O.P. Medallion / 3D TV Console Moulding",
                    tradeCategory = "P.O.P. & Ceilings",
                    description = "On-site cast floating TV wall shelf, arches & indirect LED channels",
                    unitLabel = "feature",
                    unitPriceNgn = 48000.0,
                    estimatedDays = 2
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_pop_cove_lighting_prep",
                    name = "Recessed Cove Rope-Light & Spotlight Coring Prep",
                    tradeCategory = "P.O.P. & Ceilings",
                    description = "Clean LED lip plastering & precision core holes wired w/ electrician",
                    unitLabel = "room",
                    unitPriceNgn = 18000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_paint_damp_sealer",
                    name = "Damp Wall Scraping, Anti-Fungus Seal & POP Screeding",
                    tradeCategory = "Painting",
                    description = "Scrapes peeling damp wall spots, treats algae & applies double POP skim coat",
                    unitLabel = "wall zone",
                    unitPriceNgn = 22000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_interlock_drain_grade",
                    name = "Compound Drainage Grading & Plate Compactor Service",
                    tradeCategory = "Interlocking & Paving",
                    description = "Mechanical soil/hardcore compaction & storm fall grading toward compound drain",
                    unitLabel = "compound",
                    unitPriceNgn = 42000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_hvac_deep_wash",
                    name = "Split AC High-Pressure Chemical Wash & Drain Flush",
                    tradeCategory = "HVAC & AC",
                    description = "Removes indoor coil slime, cleans outdoor condenser & clears blocked drain line",
                    unitLabel = "AC unit",
                    unitPriceNgn = 15000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_sec_phone_view",
                    name = "CCTV Mobile Phone App Setup & Electric Fence Test",
                    tradeCategory = "CCTV & Security",
                    description = "Configures remote phone live view, DVR playback & perimeter fence alarm trip test",
                    unitLabel = "site",
                    unitPriceNgn = 20000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_excav_settingout",
                    name = "Building Profile Setting-Out & Cube Compressive Test",
                    tradeCategory = "Excavation & Concrete",
                    description = "3-4-5 squareness triangulation, profile boards & BS 8110 concrete slump/cube check",
                    unitLabel = "project",
                    unitPriceNgn = 48000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_plaster_waterproof",
                    name = "Damp Wall Hacking, Chase Mesh & Waterproof Render Coat",
                    tradeCategory = "Plastering & Rendering",
                    description = "Expanded metal lath over pipe chases + damp-proof external rendering prep",
                    unitLabel = "wall zone",
                    unitPriceNgn = 28000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_cab_3d_design",
                    name = "Kitchen / Wardrobe Laser Survey & 3D Cut Optimization",
                    tradeCategory = "Cabinetry & Joinery",
                    description = "Plumb wall laser survey, MEP sink/socket check & 4×8 sheet nesting cutlist",
                    unitLabel = "kitchen/room",
                    unitPriceNgn = 35000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_glass_laser_template",
                    name = "Post-Tiling Digital Glass Template & Silicone Cure Check",
                    tradeCategory = "Glass & Cubicles",
                    description = "Precision laser width/rake measurement after tiling + watertight sweep seal test",
                    unitLabel = "enclosure",
                    unitPriceNgn = 22000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_bore_water_test",
                    name = "Borehole Water Lab TDS/pH/Iron Analysis & Pump Servicing",
                    tradeCategory = "Borehole & Water",
                    description = "Raw vs treated water quality lab report + media backwash & float switch calibration",
                    unitLabel = "borehole",
                    unitPriceNgn = 32000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_land_irrigation_tune",
                    name = "Garden Drainage Grading & Sprinkler Zone Balancing",
                    tradeCategory = "Landscaping & Garden",
                    description = "Strips cement rubble, grades 1:80 lawn drainage & calibrates sprinkler head arcs",
                    unitLabel = "compound",
                    unitPriceNgn = 36000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_smart_app_setup",
                    name = "Smart Home App Integration, Fence Earth Check & Gate Tune",
                    tradeCategory = "Smart & Access",
                    description = "Independent <5 Ohm fence earth spike test, gate safety photocell & phone app sync",
                    unitLabel = "site",
                    unitPriceNgn = 26000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_scaff_safety_audit",
                    name = "Scaffold Tower Tie-In Safety Audit & Plant Operator Day",
                    tradeCategory = "Scaffolding & Hire",
                    description = "BS EN 12811 plumb, wall-tie & guardrail check + dedicated mixer/vibrator operator",
                    unitLabel = "day",
                    unitPriceNgn = 24000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_arch_3d_walkthrough",
                    name = "3D Architectural Facade Modeling & Interior Render Package",
                    tradeCategory = "Architecture",
                    description = "Photorealistic day/night exterior & interior render stills + material palette",
                    unitLabel = "view",
                    unitPriceNgn = 38000.0,
                    estimatedDays = 2
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_eng_rebar_inspection",
                    name = "Resident Site Engineer Pre-Pour Rebar, Cube & Valuation Audit",
                    tradeCategory = "Site Engineering",
                    description = "Independent structural steel inspection, slump/cube logging & contractor valuation",
                    unitLabel = "visit",
                    unitPriceNgn = 40000.0,
                    estimatedDays = 1
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_surv_charting",
                    name = "Ministry Red-Copy Survey Charting & Foundation Soil Check",
                    tradeCategory = "Survey & Geotech",
                    description = "SURCON perimeter beacon survey, land-use charting & CPT soil bearing verification",
                    unitLabel = "plot",
                    unitPriceNgn = 95000.0,
                    estimatedDays = 2
                ),
                ArtisanServiceEntity(
                    ownerUserId = "SYSTEM",
                    serviceCode = "svc_site_supervision",
                    name = "Engineer Structural Inspection & QA Sign-Off",
                    tradeCategory = "General Engineering",
                    description = "Reinforcement check, concrete mix supervision & stage sign-off",
                    unitLabel = "day",
                    unitPriceNgn = 30000.0,
                    estimatedDays = 1
                )
            ).filter { it.serviceCode !in existingCodes }

            if (defaults.isNotEmpty()) {
                serviceDao.insertServices(defaults)
            }
        }
    }
}
