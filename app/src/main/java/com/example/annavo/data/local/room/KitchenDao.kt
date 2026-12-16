package com.example.annavo.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KitchenDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKitchen(entity: KitchenEntity)

    @Query("SELECT * FROM kitchen WHERE userId = :userId")
    fun getKitchen(userId: String): Flow<KitchenEntity?>

    @Query("SELECT * FROM kitchen WHERE userId = :userId")
    suspend fun getKitchenSync(userId: String): KitchenEntity?

    @Query("DELETE FROM kitchen WHERE userId = :userId")
    suspend fun deleteKitchen(userId: String)
}