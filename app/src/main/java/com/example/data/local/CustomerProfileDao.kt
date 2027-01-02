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
interface CustomerProfileDao {

    @Query("SELECT * FROM customer_profiles WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC")
    fun observeCustomersForUser(ownerUserId: String): Flow<List<CustomerProfileEntity>>

    @Transaction
    @Query("SELECT * FROM customer_profiles WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC")
    fun observeCustomersWithQuotations(ownerUserId: String): Flow<List<CustomerWithQuotations>>

    @Query(
        """
        SELECT * FROM customer_profiles
        WHERE ownerUserId = :ownerUserId
          AND (fullName LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR siteAddress LIKE '%' || :query || '%')
        ORDER BY updatedAt DESC
        """
    )
    fun searchCustomers(ownerUserId: String, query: String): Flow<List<CustomerProfileEntity>>

    @Query("SELECT * FROM customer_profiles WHERE id = :customerId LIMIT 1")
    suspend fun getCustomerById(customerId: Long): CustomerProfileEntity?

    @Query(
        """
        SELECT * FROM customer_profiles
        WHERE ownerUserId = :ownerUserId
          AND LOWER(TRIM(fullName)) = LOWER(TRIM(:fullName))
          AND TRIM(phone) = TRIM(:phone)
        LIMIT 1
        """
    )
    suspend fun findMatchingCustomer(ownerUserId: String, fullName: String, phone: String): CustomerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerProfileEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerProfileEntity)

    @Query("DELETE FROM customer_profiles WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)
}
