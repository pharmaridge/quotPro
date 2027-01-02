// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectoryRatingDao {

    @Query(
        """
        SELECT * FROM directory_ratings_cache
        WHERE targetType = :targetType AND targetId = :targetId
        ORDER BY updatedAt DESC
        """
    )
    fun observeRatingsForTarget(targetType: String, targetId: String): Flow<List<DirectoryRatingEntity>>

    @Query(
        """
        SELECT * FROM directory_ratings_cache
        WHERE targetType = :targetType AND targetId = :targetId
        ORDER BY updatedAt DESC
        """
    )
    suspend fun getRatingsForTargetOnce(targetType: String, targetId: String): List<DirectoryRatingEntity>

    @Query("SELECT * FROM directory_ratings_cache ORDER BY updatedAt DESC")
    suspend fun getAllCachedRatingsOnce(): List<DirectoryRatingEntity>

    @Query(
        """
        SELECT * FROM directory_ratings_cache
        WHERE targetType = :targetType AND targetId = :targetId
          AND (
              (:userId IS NOT NULL AND :userId != '' AND raterUserId = :userId)
              OR (:deviceId != '' AND raterDeviceId = :deviceId)
          )
        ORDER BY CASE WHEN :userId IS NOT NULL AND :userId != '' AND raterUserId = :userId THEN 0 ELSE 1 END ASC,
                 updatedAt DESC
        LIMIT 1
        """
    )
    suspend fun getMyRatingForTarget(
        targetType: String,
        targetId: String,
        deviceId: String,
        userId: String? = null
    ): DirectoryRatingEntity?

    @Query(
        """
        SELECT * FROM directory_ratings_cache
        WHERE (:userId IS NOT NULL AND :userId != '' AND raterUserId = :userId)
           OR (:deviceId != '' AND raterDeviceId = :deviceId)
        ORDER BY updatedAt DESC
        """
    )
    suspend fun getMyRatingsByRater(deviceId: String, userId: String? = null): List<DirectoryRatingEntity>

    @Query(
        """
        DELETE FROM directory_ratings_cache
        WHERE targetType = :targetType AND targetId = :targetId
          AND id != :keepId
          AND (
              (:userId IS NOT NULL AND :userId != '' AND raterUserId = :userId)
              OR (:deviceId != '' AND raterDeviceId = :deviceId)
          )
        """
    )
    suspend fun deleteDuplicateRatingsForRater(
        targetType: String,
        targetId: String,
        deviceId: String,
        userId: String?,
        keepId: String
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRatings(items: List<DirectoryRatingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(item: DirectoryRatingEntity)

    @Query(
        """
        DELETE FROM directory_ratings_cache
        WHERE targetType = :targetType AND targetId = :targetId AND isSynced = 1
        """
    )
    suspend fun clearSyncedRatingsForTarget(targetType: String, targetId: String)

    @Query("SELECT * FROM local_accounts WHERE role IN ('ARTISAN', 'SITE_ENGINEER', 'SELLER') AND isActive = 1 ORDER BY businessName ASC")
    suspend fun getLocalDirectoryAccounts(): List<LocalAccountEntity>

    @Query("SELECT * FROM seller_products ORDER BY isAvailable DESC, priceNgn ASC, name ASC")
    suspend fun getAllLocalSellerProducts(): List<SellerProductEntity>
}
