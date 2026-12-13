package com.rzlabs.pricehub.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.rzlabs.pricehub.model.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
  @Query("SELECT * FROM products ORDER BY groupName ASC, sellingPrice ASC")
  fun getAllProducts(): Flow<List<ProductEntity>>

  @Query("SELECT * FROM products ORDER BY groupName ASC, sellingPrice ASC")
  suspend fun getAllProductsSnapshot(): List<ProductEntity>

  @Query("SELECT COUNT(*) FROM products")
  suspend fun getProductCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProduct(product: ProductEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(products: List<ProductEntity>)

  @Query("DELETE FROM products WHERE id = :id")
  suspend fun deleteProductById(id: String)

  @Query("DELETE FROM products")
  suspend fun deleteAllProducts()

  @Transaction
  suspend fun replaceAllProducts(products: List<ProductEntity>) {
    deleteAllProducts()
    upsertAll(products)
  }
}
