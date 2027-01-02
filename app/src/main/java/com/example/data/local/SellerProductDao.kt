// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SellerProductDao {

    @Query("SELECT * FROM seller_products WHERE sellerUserId = :sellerUserId ORDER BY updatedAt DESC, name ASC")
    fun observeProductsForSeller(sellerUserId: String): Flow<List<SellerProductEntity>>

    @Query("SELECT * FROM seller_products WHERE sellerUserId = :sellerUserId ORDER BY updatedAt DESC, name ASC")
    suspend fun getProductsForSellerOnce(sellerUserId: String): List<SellerProductEntity>

    @Query("SELECT * FROM seller_products WHERE productUid = :productUid LIMIT 1")
    suspend fun getProductByUid(productUid: String): SellerProductEntity?

    @Query("SELECT * FROM seller_products WHERE sellerUserId = :sellerUserId AND isSynced = 0")
    suspend fun getUnsyncedProducts(sellerUserId: String): List<SellerProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: SellerProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<SellerProductEntity>)

    @Query(
        """
        UPDATE seller_products
        SET priceNgn = :priceNgn,
            stockQuantity = :stockQuantity,
            isAvailable = :isAvailable,
            isNegotiable = :isNegotiable,
            updatedAt = :updatedAt,
            isSynced = :isSynced
        WHERE productUid = :productUid
        """
    )
    suspend fun updatePriceAndAvailability(
        productUid: String,
        priceNgn: Double,
        stockQuantity: Int,
        isAvailable: Boolean,
        isNegotiable: Boolean,
        updatedAt: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query("UPDATE seller_products SET isSynced = 1, updatedAt = :updatedAt WHERE productUid = :productUid")
    suspend fun markProductSynced(productUid: String, updatedAt: Long)

    @Query("UPDATE seller_products SET imageUrl = :imageUrl, updatedAt = :updatedAt, isSynced = :isSynced WHERE productUid = :productUid")
    suspend fun updateProductImage(
        productUid: String,
        imageUrl: String,
        updatedAt: Long = System.currentTimeMillis(),
        isSynced: Boolean = false
    )

    @Query("DELETE FROM seller_products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    @Query("DELETE FROM seller_products WHERE productUid = :productUid")
    suspend fun deleteProductByUid(productUid: String)
}
