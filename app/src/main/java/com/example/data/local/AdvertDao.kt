// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AdvertDao {
    @Query("SELECT * FROM advert_subscriptions ORDER BY priority DESC, updatedAt DESC")
    fun observeAll(): Flow<List<AdvertSubscriptionEntity>>

    @Query("SELECT * FROM advert_subscriptions WHERE isActive = 1 AND (placement = 'ALL' OR placement = :placement) ORDER BY priority DESC, updatedAt DESC")
    fun observeActiveForPlacement(placement: String): Flow<List<AdvertSubscriptionEntity>>

    @Query("SELECT * FROM advert_subscriptions WHERE isActive = 1 ORDER BY priority DESC, updatedAt DESC")
    fun observeAllActive(): Flow<List<AdvertSubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AdvertSubscriptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AdvertSubscriptionEntity)

    @Query("DELETE FROM advert_subscriptions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM advert_subscriptions")
    suspend fun clearAll()
}
