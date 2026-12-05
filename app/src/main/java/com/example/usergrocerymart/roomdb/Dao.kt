package com.example.usergrocerymart.roomdb

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface Dao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertcartprod(products: CartProducts)

    @Update
    suspend fun updatecartprod(products: CartProducts)

    @Query("SELECT * FROM CartProducts ")
    fun getallcartprod(): LiveData<List<CartProducts>>

    @Query("Delete FROM CartProducts WHERE Prod_id = :productId")
    suspend fun deletecartprod(productId: String)

    @Query("DELETE FROM CartProducts")
    suspend fun deleteallcartprod()
}