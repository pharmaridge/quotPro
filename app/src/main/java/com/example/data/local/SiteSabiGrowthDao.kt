// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SiteSabiGrowthDao {
    // Subscription Plans
    @Query("SELECT * FROM subscription_plans ORDER BY roleGroup ASC, sortOrder ASC, priceNgn ASC")
    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlanEntity>>

    @Query("SELECT * FROM subscription_plans ORDER BY roleGroup ASC, sortOrder ASC, priceNgn ASC")
    suspend fun getSubscriptionPlansOnce(): List<SubscriptionPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptionPlans(plans: List<SubscriptionPlanEntity>)

    @Query("DELETE FROM subscription_plans WHERE planUid = :planUid")
    suspend fun deleteSubscriptionPlan(planUid: String)

    @Query("DELETE FROM subscription_plans")
    suspend fun clearSubscriptionPlans()

    // Portfolio / Work Samples
    @Query("SELECT * FROM portfolio_samples WHERE ownerUserId = :ownerUserId ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeSamplesForOwner(ownerUserId: String): Flow<List<PortfolioSampleEntity>>

    @Query("SELECT * FROM portfolio_samples WHERE ownerUserId = :ownerUserId ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getSamplesForOwnerOnce(ownerUserId: String): List<PortfolioSampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSamples(samples: List<PortfolioSampleEntity>)

    @Query("DELETE FROM portfolio_samples WHERE sampleUid = :sampleUid")
    suspend fun deleteSample(sampleUid: String)

    @Query("DELETE FROM portfolio_samples WHERE ownerUserId = :ownerUserId")
    suspend fun clearSamplesForOwner(ownerUserId: String)

    // About Page Content
    @Query("SELECT * FROM about_page_content WHERE id = 1 LIMIT 1")
    fun observeAboutPageContent(): Flow<AboutPageContentEntity?>

    @Query("SELECT * FROM about_page_content WHERE id = 1 LIMIT 1")
    suspend fun getAboutPageContentOnce(): AboutPageContentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAboutPageContent(content: AboutPageContentEntity)

    // Advert Packages
    @Query("SELECT * FROM advert_packages ORDER BY sortOrder ASC, priceNgn ASC")
    fun observeAdvertPackages(): Flow<List<AdvertPackageEntity>>

    @Query("SELECT * FROM advert_packages ORDER BY sortOrder ASC, priceNgn ASC")
    suspend fun getAdvertPackagesOnce(): List<AdvertPackageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdvertPackages(packages: List<AdvertPackageEntity>)

    @Query("DELETE FROM advert_packages WHERE packageUid = :packageUid")
    suspend fun deleteAdvertPackage(packageUid: String)

    @Query("DELETE FROM advert_packages")
    suspend fun clearAdvertPackages()
}
