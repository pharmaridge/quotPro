// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ArtisanServiceDao {

    @Query(
        """
        SELECT * FROM artisan_services
        WHERE ownerUserId = 'SYSTEM' OR ownerUserId = :ownerUserId
        ORDER BY tradeCategory ASC, name ASC
        """
    )
    fun observeServicesForUser(ownerUserId: String): Flow<List<ArtisanServiceEntity>>

    @Query("SELECT * FROM artisan_services ORDER BY tradeCategory ASC, name ASC")
    suspend fun getAllServicesOnce(): List<ArtisanServiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: ArtisanServiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(services: List<ArtisanServiceEntity>)

    @Update
    suspend fun updateService(service: ArtisanServiceEntity)

    @Query("DELETE FROM artisan_services WHERE id = :serviceId AND isCustom = 1")
    suspend fun deleteCustomServiceById(serviceId: Long)
}
