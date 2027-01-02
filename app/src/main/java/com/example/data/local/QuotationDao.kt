// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuotationDao {

    @Transaction
    @Query("SELECT * FROM quotations WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC")
    fun observeQuotationsForUser(ownerUserId: String): Flow<List<QuotationWithDetails>>

    @Transaction
    @Query("SELECT * FROM quotations WHERE customerId = :customerId ORDER BY updatedAt DESC")
    fun observeQuotationsByCustomer(customerId: Long): Flow<List<QuotationWithDetails>>

    @Transaction
    @Query("SELECT * FROM quotations WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeQuotationsByProject(projectId: Long): Flow<List<QuotationWithDetails>>

    @Transaction
    @Query("SELECT * FROM quotations WHERE id = :quotationId LIMIT 1")
    fun observeQuotationById(quotationId: Long): Flow<QuotationWithDetails?>

    @Transaction
    @Query("SELECT * FROM quotations WHERE id = :quotationId LIMIT 1")
    suspend fun getQuotationByIdOnce(quotationId: Long): QuotationWithDetails?

    @Query("SELECT COUNT(*) FROM quotations WHERE ownerUserId = :ownerUserId")
    suspend fun countQuotationsForUser(ownerUserId: String): Int

    @Query("SELECT * FROM quotation_items WHERE quotationId = :quotationId ORDER BY id ASC")
    fun observeItemsForQuotation(quotationId: Long): Flow<List<QuotationItemEntity>>

    @Query("SELECT * FROM project_stages WHERE quotationId = :quotationId ORDER BY stageOrder ASC")
    fun observeStagesForQuotation(quotationId: Long): Flow<List<ProjectStageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotation(quotation: QuotationEntity): Long

    @Update
    suspend fun updateQuotation(quotation: QuotationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: QuotationItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<QuotationItemEntity>)

    @Update
    suspend fun updateItem(item: QuotationItemEntity)

    @Query("DELETE FROM quotation_items WHERE id = :itemId")
    suspend fun deleteItemById(itemId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStages(stages: List<ProjectStageEntity>)

    @Query("DELETE FROM quotation_items WHERE quotationId = :quotationId")
    suspend fun deleteItemsByQuotation(quotationId: Long)

    @Query("DELETE FROM project_stages WHERE quotationId = :quotationId")
    suspend fun deleteStagesByQuotation(quotationId: Long)

    @Query("DELETE FROM quotations WHERE id = :quotationId")
    suspend fun deleteQuotationById(quotationId: Long)

    @Query("UPDATE quotations SET status = :status, updatedAt = :updatedAt WHERE id = :quotationId")
    suspend fun updateQuotationStatus(quotationId: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun saveFullQuotation(
        quotation: QuotationEntity,
        items: List<QuotationItemEntity>,
        stages: List<ProjectStageEntity>
    ): Long {
        val quoteId = if (quotation.id == 0L) {
            insertQuotation(quotation)
        } else {
            updateQuotation(quotation)
            deleteItemsByQuotation(quotation.id)
            deleteStagesByQuotation(quotation.id)
            quotation.id
        }
        insertItems(items.map { it.copy(quotationId = quoteId) })
        insertStages(stages.map { it.copy(quotationId = quoteId) })
        return quoteId
    }

    // --- Local Materials & Market Rates ---
    @Query("SELECT * FROM material_rates ORDER BY category ASC, label ASC")
    fun observeAllRates(): Flow<List<MaterialRateEntity>>

    @Query(
        """
        SELECT * FROM material_rates
        WHERE ownerUserId = 'SYSTEM' OR ownerUserId = :ownerUserId
        ORDER BY category ASC, label ASC
        """
    )
    fun observeRatesForUser(ownerUserId: String): Flow<List<MaterialRateEntity>>

    @Query("SELECT * FROM material_rates")
    suspend fun getAllRatesOnce(): List<MaterialRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRates(rates: List<MaterialRateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRate(rate: MaterialRateEntity)

    @Query("DELETE FROM material_rates WHERE rateKey = :rateKey AND isCustom = 1")
    suspend fun deleteCustomRate(rateKey: String)

    // --- Local Offline Accounts (Used for offline verification & first-run local admin setup) ---
    @Query("SELECT * FROM local_accounts ORDER BY createdAt DESC")
    fun observeLocalAccounts(): Flow<List<LocalAccountEntity>>

    @Query("SELECT * FROM local_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getLocalAccountByEmail(email: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE id = :userId LIMIT 1")
    suspend fun getLocalAccountById(userId: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE id = :userId LIMIT 1")
    fun observeLocalAccountById(userId: String): Flow<LocalAccountEntity?>

    @Query("SELECT COUNT(*) FROM local_accounts WHERE role = 'ADMIN'")
    suspend fun countLocalAdmins(): Int

    @Query("SELECT COUNT(*) FROM local_accounts")
    suspend fun countLocalAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalAccount(account: LocalAccountEntity)

    @Query(
        """
        UPDATE local_accounts
        SET subscriptionStartEpoch = CASE WHEN :resetQuotesUsed THEN :newStartEpoch ELSE subscriptionStartEpoch END,
            subscriptionEndEpoch = :newEndEpoch,
            maxQuotes = :maxQuotes,
            quotesUsed = CASE
                WHEN :resetQuotesUsed THEN 0
                WHEN :quotesUsedOverride IS NOT NULL THEN :quotesUsedOverride
                ELSE quotesUsed
            END,
            pendingQuotesDelta = CASE WHEN :resetQuotesUsed THEN 0 ELSE pendingQuotesDelta END,
            pendingQuoteUidsCsv = CASE WHEN :resetQuotesUsed THEN '' ELSE pendingQuoteUidsCsv END,
            maxDevices = CASE WHEN :maxDevices IS NOT NULL THEN :maxDevices ELSE maxDevices END,
            role = CASE WHEN :role IS NOT NULL THEN :role ELSE role END,
            fullName = CASE WHEN :fullName IS NOT NULL THEN :fullName ELSE fullName END,
            businessName = CASE WHEN :businessName IS NOT NULL THEN :businessName ELSE businessName END,
            businessPhone = CASE WHEN :businessPhone IS NOT NULL THEN :businessPhone ELSE businessPhone END,
            businessAddress = CASE WHEN :businessAddress IS NOT NULL THEN :businessAddress ELSE businessAddress END,
            isActive = :isActive,
            allowedVerticals = :allowedVerticals,
            customPlanPriceNgn = CASE
                WHEN :clearCustomPlanPrice THEN NULL
                WHEN :customPlanPriceNgn IS NOT NULL THEN :customPlanPriceNgn
                ELSE customPlanPriceNgn
            END,
            adminNotes = CASE WHEN :adminNotes IS NOT NULL THEN :adminNotes ELSE adminNotes END,
            quoteLimitPeriod = COALESCE(:quoteLimitPeriod, quoteLimitPeriod),
            quoteLimitCustomDays = COALESCE(:quoteLimitCustomDays, quoteLimitCustomDays),
            quoteWindowStartEpoch = CASE
                WHEN :resetQuotesUsed THEN :newStartEpoch
                WHEN :quoteWindowStartEpoch IS NOT NULL THEN :quoteWindowStartEpoch
                ELSE quoteWindowStartEpoch
            END,
            attendantName = COALESCE(:attendantName, attendantName),
            contactNumbers = COALESCE(:contactNumbers, contactNumbers),
            contactEmail = COALESCE(:contactEmail, contactEmail),
            shopNumber = COALESCE(:shopNumber, shopNumber),
            state = COALESCE(:state, state),
            lga = COALESCE(:lga, lga),
            marketOrPlaza = COALESCE(:marketOrPlaza, marketOrPlaza),
            productCategories = COALESCE(:productCategories, productCategories),
            latitude = CASE
                WHEN :clearLocationCoordinates THEN NULL
                WHEN :latitude IS NOT NULL AND :longitude IS NOT NULL THEN :latitude
                ELSE latitude
            END,
            longitude = CASE
                WHEN :clearLocationCoordinates THEN NULL
                WHEN :latitude IS NOT NULL AND :longitude IS NOT NULL THEN :longitude
                ELSE longitude
            END,
            locationUpdatedAt = CASE
                WHEN :clearLocationCoordinates THEN 0
                WHEN :locationUpdatedAt IS NOT NULL THEN :locationUpdatedAt
                ELSE locationUpdatedAt
            END
        WHERE id = :userId
          AND role <> 'ADMIN'
        """
    )
    suspend fun updateLocalSubscription(
        userId: String,
        newEndEpoch: Long,
        maxQuotes: Int,
        isActive: Boolean,
        allowedVerticals: String,
        newStartEpoch: Long = System.currentTimeMillis(),
        resetQuotesUsed: Boolean = false,
        maxDevices: Int? = null,
        role: String? = null,
        fullName: String? = null,
        businessName: String? = null,
        businessPhone: String? = null,
        businessAddress: String? = null,
        quotesUsedOverride: Int? = null,
        customPlanPriceNgn: Double? = null,
        clearCustomPlanPrice: Boolean = false,
        adminNotes: String? = null,
        quoteLimitPeriod: String? = null,
        quoteLimitCustomDays: Int? = null,
        quoteWindowStartEpoch: Long? = null,
        attendantName: String? = null,
        contactNumbers: String? = null,
        contactEmail: String? = null,
        shopNumber: String? = null,
        state: String? = null,
        lga: String? = null,
        marketOrPlaza: String? = null,
        productCategories: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        locationUpdatedAt: Long? = null,
        clearLocationCoordinates: Boolean = false
    )

    @Query("SELECT * FROM platform_settings WHERE id = 1 LIMIT 1")
    suspend fun getPlatformSettingsOnce(): PlatformSettingsEntity?

    @Query("SELECT * FROM platform_settings WHERE id = 1 LIMIT 1")
    fun observePlatformSettings(): Flow<PlatformSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformSettings(settings: PlatformSettingsEntity)

    @Query(
        """
        UPDATE local_accounts
        SET quotesUsed = quotesUsed + :delta,
            pendingQuotesDelta = pendingQuotesDelta + :delta,
            pendingQuoteUidsCsv = :updatedPendingCsv
        WHERE id = :userId
        """
    )
    suspend fun recordOfflineQuoteUsage(
        userId: String,
        delta: Int = 1,
        updatedPendingCsv: String
    )

    @Query(
        """
        UPDATE local_accounts
        SET quotesUsed = CASE WHEN :resetWindow != 0 THEN :delta ELSE quotesUsed + :delta END,
            quoteWindowStartEpoch = :windowStartEpoch,
            pendingQuotesDelta = pendingQuotesDelta + :delta,
            pendingQuoteUidsCsv = :updatedPendingCsv
        WHERE id = :userId
        """
    )
    suspend fun recordOfflineQuoteUsageInWindow(
        userId: String,
        delta: Int = 1,
        updatedPendingCsv: String,
        windowStartEpoch: Long,
        resetWindow: Int = 0
    )

    @Query(
        """
        UPDATE local_accounts
        SET quotesUsed = quotesUsed + :delta,
            pendingQuotesDelta = pendingQuotesDelta + :delta
        WHERE id = :userId
        """
    )
    suspend fun incrementLocalQuotesUsed(userId: String, delta: Int = 1)

    @Query(
        """
        UPDATE local_accounts
        SET quotesUsed = :quotesUsed,
            quoteWindowStartEpoch = CASE WHEN :windowStartEpoch > 0 THEN :windowStartEpoch ELSE quoteWindowStartEpoch END,
            pendingQuotesDelta = 0,
            pendingQuoteUidsCsv = ''
        WHERE id = :userId
        """
    )
    suspend fun syncLocalQuotesUsedFromServer(
        userId: String,
        quotesUsed: Int,
        windowStartEpoch: Long = 0L
    )

    @Query(
        """
        UPDATE local_accounts
        SET pendingQuotesDelta = :pendingDelta,
            pendingQuoteUidsCsv = :pendingCsv
        WHERE id = :userId
        """
    )
    suspend fun updateLocalPendingQuoteUids(userId: String, pendingCsv: String, pendingDelta: Int)

    @Query(
        """
        UPDATE local_accounts
        SET pendingQuotesDelta = 0,
            pendingQuoteUidsCsv = ''
        WHERE id = :userId
        """
    )
    suspend fun clearLocalPendingDelta(userId: String)

    @Query(
        """
        UPDATE local_accounts
        SET maxDevices = :maxDevices,
            activeDevicesCount = :activeDevicesCount
        WHERE id = :userId
        """
    )
    suspend fun updateLocalDeviceStats(userId: String, maxDevices: Int, activeDevicesCount: Int)

    @Query(
        """
        UPDATE local_accounts
        SET fullName = :fullName,
            businessName = :businessName,
            businessPhone = :businessPhone,
            businessAddress = :businessAddress,
            attendantName = :attendantName,
            contactNumbers = :contactNumbers,
            contactEmail = :contactEmail,
            shopNumber = :shopNumber,
            state = :state,
            lga = :lga,
            marketOrPlaza = :marketOrPlaza,
            productCategories = :productCategories,
            latitude = CASE
                WHEN :clearLocationCoordinates THEN NULL
                WHEN :latitude IS NOT NULL AND :longitude IS NOT NULL THEN :latitude
                ELSE latitude
            END,
            longitude = CASE
                WHEN :clearLocationCoordinates THEN NULL
                WHEN :latitude IS NOT NULL AND :longitude IS NOT NULL THEN :longitude
                ELSE longitude
            END,
            locationUpdatedAt = CASE
                WHEN :clearLocationCoordinates THEN 0
                WHEN :locationUpdatedAt IS NOT NULL THEN :locationUpdatedAt
                ELSE locationUpdatedAt
            END
        WHERE id = :userId
        """
    )
    suspend fun updateLocalBranding(
        userId: String,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        attendantName: String = "",
        contactNumbers: String = "",
        contactEmail: String = "",
        shopNumber: String = "",
        state: String = "",
        lga: String = "",
        marketOrPlaza: String = "",
        productCategories: String = "",
        latitude: Double? = null,
        longitude: Double? = null,
        locationUpdatedAt: Long? = null,
        clearLocationCoordinates: Boolean = false
    )

    @Query(
        """
        UPDATE local_accounts
        SET passwordHash = :passwordHash,
            passwordSalt = :passwordSalt
        WHERE id = :userId
          AND role <> 'ADMIN'
        """
    )
    suspend fun updateLocalPassword(
        userId: String,
        passwordHash: String,
        passwordSalt: String
    )

    @Query("UPDATE local_accounts SET planTier = :planTier WHERE id = :userId")
    suspend fun updateLocalAccountPlanTier(userId: String, planTier: String)

    @Query("UPDATE local_accounts SET logoUrl = :logoUrl WHERE id = :userId")
    suspend fun updateLocalAccountLogoUrl(userId: String, logoUrl: String)

    @Query("UPDATE local_accounts SET whatsappNumber = :whatsappNumber WHERE id = :userId")
    suspend fun updateLocalAccountWhatsappNumber(userId: String, whatsappNumber: String)
}
