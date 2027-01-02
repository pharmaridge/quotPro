// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ToolListingDao {

    @Query("SELECT * FROM tool_listings WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC, toolName ASC")
    fun observeMyTools(ownerUserId: String): Flow<List<ToolListingEntity>>

    @Query("SELECT * FROM tool_listings WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC, toolName ASC")
    suspend fun getMyToolsOnce(ownerUserId: String): List<ToolListingEntity>

    @Query("SELECT * FROM tool_listings WHERE listingUid = :listingUid LIMIT 1")
    suspend fun getToolByUid(listingUid: String): ToolListingEntity?

    @Query("SELECT * FROM tool_listings WHERE ownerUserId = :ownerUserId AND isSynced = 0")
    suspend fun getUnsyncedTools(ownerUserId: String): List<ToolListingEntity>

    @Query("SELECT * FROM tool_listings ORDER BY isAvailable DESC, updatedAt DESC, toolName ASC")
    suspend fun getAllCachedToolsOnce(): List<ToolListingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTool(tool: ToolListingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTools(tools: List<ToolListingEntity>)

    @Query(
        """
        UPDATE tool_listings
        SET isAvailable = :isAvailable,
            updatedAt = :updatedAt,
            isSynced = :isSynced
        WHERE listingUid = :listingUid
        """
    )
    suspend fun updateAvailability(
        listingUid: String,
        isAvailable: Boolean,
        updatedAt: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query("UPDATE tool_listings SET isSynced = 1, updatedAt = :updatedAt WHERE listingUid = :listingUid")
    suspend fun markToolSynced(listingUid: String, updatedAt: Long)

    @Query("UPDATE tool_listings SET imageUrl = :imageUrl, updatedAt = :updatedAt, isSynced = :isSynced WHERE listingUid = :listingUid")
    suspend fun updateToolImage(
        listingUid: String,
        imageUrl: String,
        updatedAt: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query("DELETE FROM tool_listings WHERE listingUid = :listingUid")
    suspend fun deleteToolByUid(listingUid: String)

    @Query("SELECT * FROM local_accounts WHERE isActive = 1")
    suspend fun getActiveLocalAccounts(): List<LocalAccountEntity>
}
