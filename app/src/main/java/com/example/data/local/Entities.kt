// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.UUID

@Entity(
    tableName = "customer_profiles",
    indices = [
        Index(value = ["ownerUserId"]),
        Index(value = ["ownerUserId", "fullName", "phone"])
    ]
)
data class CustomerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val fullName: String,
    val phone: String = "",
    val email: String = "",
    val siteAddress: String = "",
    val companyOrLabel: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "projects",
    foreignKeys = [
        ForeignKey(
            entity = CustomerProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("ownerUserId"), Index("customerId")]
)
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val customerId: Long? = null,
    val title: String,
    val siteAddress: String = "",
    val tradeCategory: String,
    val description: String = "",
    val status: String = "PLANNING", // PLANNING, IN_PROGRESS, COMPLETED, ON_HOLD
    val startDateEpoch: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quotations",
    foreignKeys = [
        ForeignKey(
            entity = CustomerProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("ownerUserId"), Index("customerId"), Index("projectId")]
)
data class QuotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val customerId: Long? = null,
    val projectId: Long? = null,
    val quoteNumber: String,
    val quoteUid: String = UUID.randomUUID().toString(),
    val tradeType: String,
    val title: String,
    val scopeSummary: String,
    val dimensionSummary: String,
    val clientName: String,
    val clientPhone: String,
    val clientAddress: String,
    val preparedByName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val projectStartDateEpoch: Long,
    val workerCount: Int,
    val materialsSubtotal: Double,
    val servicesSubtotal: Double = 0.0,
    val damagesPlusTotal: Double,
    val damagesMinusTotal: Double,
    val laborFee: Double,
    val logisticsFee: Double,
    val grandTotal: Double,
    val blockSummaryJson: String? = null,
    val notes: String = "",
    val status: String = "DRAFT",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quotation_items",
    foreignKeys = [
        ForeignKey(
            entity = QuotationEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("quotationId")]
)
data class QuotationItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationId: Long,
    val category: String,
    val name: String,
    val specification: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double,
    val totalPrice: Double,
    val stageOrder: Int = 1,
    val stageName: String = "",
    val sellerUserId: String? = null,
    val sellerName: String? = null,
    val sellerShopNumber: String? = null,
    val sellerProductUid: String? = null,
    val isPriceNegotiable: Boolean? = null,
    val sellerRating: Double? = null
)

@Entity(
    tableName = "project_stages",
    foreignKeys = [
        ForeignKey(
            entity = QuotationEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("quotationId")]
)
data class ProjectStageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationId: Long,
    val stageOrder: Int,
    val stageName: String,
    val durationDays: Int,
    val milestonePercent: Int,
    val estimatedCompletionEpoch: Long
)

@Entity(
    tableName = "material_rates",
    indices = [Index("category"), Index("ownerUserId")]
)
data class MaterialRateEntity(
    @PrimaryKey val rateKey: String,
    val label: String,
    val category: String,
    val unitPriceNgn: Double,
    val unit: String = "unit",
    val unitQuantity: Double = 1.0,
    val isCustom: Boolean = false,
    val ownerUserId: String = "SYSTEM",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun effectiveUnitPriceNgn(): Double = unitPriceNgn / unitQuantity.coerceAtLeast(1.0)
}

@Entity(
    tableName = "artisan_services",
    indices = [Index("ownerUserId"), Index("tradeCategory")]
)
data class ArtisanServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String = "SYSTEM",
    val serviceCode: String,
    val name: String,
    val tradeCategory: String,
    val description: String = "",
    val unitLabel: String = "service",
    val unitPriceNgn: Double,
    val unitQuantity: Double = 1.0,
    val estimatedDays: Int = 1,
    val isCustom: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun effectiveUnitPriceNgn(): Double = unitPriceNgn / unitQuantity.coerceAtLeast(1.0)
}

@Entity(
    tableName = "seller_products",
    indices = [
        Index(value = ["sellerUserId"]),
        Index(value = ["productUid"], unique = true),
        Index(value = ["sellerUserId", "category"])
    ]
)
data class SellerProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productUid: String = UUID.randomUUID().toString(),
    val sellerUserId: String,
    val name: String,
    val category: String,
    val brandOrSpec: String = "",
    val skuCode: String = "",
    val description: String = "",
    val unitLabel: String = "unit",
    val priceNgn: Double = 0.0,
    val stockQuantity: Int = 0,
    val isAvailable: Boolean = true,
    val isNegotiable: Boolean = false,
    val minOrderQuantity: Int = 1,
    val imageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

@Entity(
    tableName = "directory_ratings_cache",
    indices = [
        Index(value = ["targetType", "targetId"]),
        Index(value = ["raterDeviceId"]),
        Index(value = ["raterUserId"])
    ]
)
data class DirectoryRatingEntity(
    @PrimaryKey val id: String,
    val targetType: String, // PROVIDER, SELLER, PRODUCT
    val targetId: String,
    val targetLabel: String = "",
    val raterDeviceId: String = "",
    val raterUserId: String? = null,
    val raterDeviceHint: String = "",
    val raterName: String,
    val raterRole: String = "GUEST",
    val rating: Int,
    val comment: String = "",
    val avgRating: Double = 0.0,
    val ratingCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)

@Entity(
    tableName = "tool_listings",
    indices = [
        Index(value = ["ownerUserId"]),
        Index(value = ["listingUid"], unique = true),
        Index(value = ["listingType", "isAvailable"]),
        Index(value = ["locationState", "locationLga"])
    ]
)
data class ToolListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listingUid: String = UUID.randomUUID().toString(),
    val ownerUserId: String,
    val toolName: String,
    val category: String = "Tools & Hardware",
    val listingType: String = "LEASE", // LEASE, SALE, LEASE_OR_SALE
    val toolCondition: String = "GOOD", // NEW, LIKE_NEW, GOOD, FAIR
    val leaseRateNgn: Double = 0.0,
    val leasePeriod: String = "DAY", // HOUR, DAY, WEEK, MONTH
    val salePriceNgn: Double = 0.0,
    val depositNgn: Double = 0.0,
    val quantityAvailable: Int = 1,
    val isAvailable: Boolean = true,
    val isNegotiable: Boolean = false,
    val description: String = "",
    val locationState: String = "",
    val locationLga: String = "",
    val locationArea: String = "",
    val contactPhone: String = "",
    val imageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

@Entity(tableName = "local_accounts", indices = [Index(value = ["email"], unique = true)])
data class LocalAccountEntity(
    @PrimaryKey val id: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val fullName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val role: String, // "ADMIN", "ARTISAN", "SITE_ENGINEER", or "SELLER"
    val subscriptionStartEpoch: Long,
    val subscriptionEndEpoch: Long,
    val maxQuotes: Int = -1,
    val quotesUsed: Int = 0,
    val pendingQuotesDelta: Int = 0,
    val pendingQuoteUidsCsv: String = "",
    val maxDevices: Int = 1,
    val activeDevicesCount: Int = 1,
    val allowedVerticals: String = DEFAULT_VERTICALS_CSV,
    val isActive: Boolean = true,
    val customPlanPriceNgn: Double? = null,
    val adminNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val quoteLimitPeriod: String = "ENTIRE_PLAN",
    val quoteLimitCustomDays: Int = 30,
    val quoteWindowStartEpoch: Long = subscriptionStartEpoch,
    val attendantName: String = "",
    val contactNumbers: String = "",
    val contactEmail: String = "",
    val shopNumber: String = "",
    val state: String = "",
    val lga: String = "",
    val marketOrPlaza: String = "",
    val productCategories: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationUpdatedAt: Long = 0L,
    val planTier: String = "FREE", // FREE, PAID, PREMIUM
    val logoUrl: String = "",
    val whatsappNumber: String = ""
)

@Entity(
    tableName = "advert_subscriptions",
    indices = [
        Index(value = ["placement", "isActive"]),
        Index(value = ["endEpoch"])
    ]
)
data class AdvertSubscriptionEntity(
    @PrimaryKey val id: String,
    val advertiserUserId: String? = null,
    val advertiserBusinessName: String = "",
    val title: String,
    val subtitle: String = "",
    val bannerImageUrl: String = "",
    val targetUrl: String = "",
    val contactPhone: String = "",
    val contactWhatsapp: String = "",
    val placement: String = "ALL", // ALL, HOME_HERO, SERVICE_PLACE, MATERIALS_PLACE, TOOL_MARKET
    val adTier: String = "ALL_USERS", // VERTICAL_GUEST, TARGETED_LOCAL, ALL_USERS
    val targetAudience: String = "ALL", // ALL, UNREGISTERED, ARTISAN, SITE_ENGINEER, SELLER, CLIENT
    val targetVertical: String = "",
    val targetState: String = "",
    val targetLga: String = "",
    val targetPlace: String = "",
    val priceNgn: Double = 0.0,
    val startEpoch: Long = System.currentTimeMillis(),
    val endEpoch: Long = System.currentTimeMillis() + 30L * 86_400_000L,
    val priority: Int = 0,
    val isActive: Boolean = true,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "platform_settings")
data class PlatformSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val ownerContactPhone: String = "",
    val ownerWhatsAppNumber: String = "",
    val ownerBankName: String = "",
    val ownerAccountNumber: String = "",
    val ownerAccountName: String = "",
    val ownerPaymentInstructions: String = "",
    val ratePerDayNgn: Double = 0.0,
    val ratePerVerticalNgn: Double = 0.0,
    val ratePerQuoteNgn: Double = 0.0,
    val quotesPerRateUnit: Int = 1,
    val updatedAtEpoch: Long = System.currentTimeMillis(),
    val rateTimeUnit: String = "PER_DAY",
    val rateTimeCustomDays: Int = 1,
    val rateTimeAmountNgn: Double = 0.0,
    val rateQuotePeriod: String = "ENTIRE_PLAN",
    val rateQuoteCustomDays: Int = 30
)

@Entity(tableName = "subscription_plans")
data class SubscriptionPlanEntity(
    @PrimaryKey val planUid: String,
    val roleGroup: String = "ARTISAN_ENGINEER", // ARTISAN_ENGINEER, SELLER, ALL
    val planTier: String = "FREE", // FREE, PAID, PREMIUM
    val planName: String,
    val tagline: String = "",
    val priceNgn: Double = 0.0,
    val durationDays: Int = 30,
    val maxQuotes: Int = 2,
    val maxDevices: Int = 1,
    val canEditDp: Boolean = false,
    val sampleImageSlots: Int = 0,
    val canBulkCsv: Boolean = false,
    val canFlashDeals: Boolean = false,
    val canPriceAlerts: Boolean = false,
    val canListTools: Boolean = false,
    val searchPriorityBoost: Int = 0,
    val verifiedBadge: Boolean = false,
    val customPdfLogo: Boolean = false,
    val benefitsText: String = "",
    val isTrialPlan: Boolean = false,
    val isDefaultFree: Boolean = false,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "portfolio_samples",
    indices = [Index(value = ["ownerUserId"])]
)
data class PortfolioSampleEntity(
    @PrimaryKey val sampleUid: String,
    val ownerUserId: String,
    val title: String = "",
    val category: String = "WORK_SAMPLE",
    val imageUrl: String,
    val caption: String = "",
    val isBlurred: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "about_page_content")
data class AboutPageContentEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "SiteSabi",
    val heroHeadline: String = "",
    val heroSubheadline: String = "",
    val mission: String = "",
    val vision: String = "",
    val executiveStory: String = "",
    val marketOpportunity: String = "",
    val goalsJson: String = "[]",
    val coreValuesJson: String = "[]",
    val metricsJson: String = "[]",
    val teamJson: String = "[]",
    val investorPitch: String = "",
    val partnerCtaHeadline: String = "",
    val partnerCtaBody: String = "",
    val officialWhatsapp: String = "07043979846",
    val officialPhone: String = "07019923947",
    val officialEmail: String = "",
    val headquarters: String = "Nigeria",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "advert_packages")
data class AdvertPackageEntity(
    @PrimaryKey val packageUid: String,
    val packageName: String,
    val adTier: String = "ALL_USERS", // VERTICAL_GUEST, TARGETED_LOCAL, ALL_USERS
    val targetAudience: String = "ALL", // ALL, UNREGISTERED, CLIENT, ARTISAN, SITE_ENGINEER, SELLER
    val scopeType: String = "STATE", // MARKET, LGA, STATE, NATIONAL
    val targetVertical: String = "ALL",
    val description: String = "",
    val priceNgn: Double = 0.0,
    val durationDays: Int = 30,
    val maxSlots: Int = 1,
    val benefitsText: String = "",
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

data class QuotationWithDetails(
    @Embedded val quotation: QuotationEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "quotationId"
    )
    val items: List<QuotationItemEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "quotationId"
    )
    val stages: List<ProjectStageEntity>,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customerProfile: CustomerProfileEntity? = null,
    @Relation(
        parentColumn = "projectId",
        entityColumn = "id"
    )
    val project: ProjectEntity? = null
)

data class CustomerWithQuotations(
    @Embedded val customer: CustomerProfileEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "customerId"
    )
    val quotations: List<QuotationEntity>
)

data class ProjectWithQuotations(
    @Embedded val project: ProjectEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val quotations: List<QuotationEntity>,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customerProfile: CustomerProfileEntity? = null
)
