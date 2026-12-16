package com.example.annavo.domain.repository

import com.example.annavo.core.Result
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.KitchenInventory
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.PantryStaple
import kotlinx.coroutines.flow.Flow

interface KitchenRepository {
    suspend fun getInventory(userId: String): Result<KitchenInventory>
    suspend fun getItem(userId: String, itemId: String): Result<KitchenItem>
    suspend fun addItem(userId: String, item: KitchenItem): Result<KitchenItem>
    suspend fun updateItem(userId: String, item: KitchenItem): Result<KitchenItem>
    suspend fun removeItem(userId: String, itemId: String): Result<Unit>
    suspend fun removeItems(userId: String, itemIds: List<String>): Result<Unit>
    suspend fun clearInventory(userId: String): Result<Unit>
    suspend fun saveEquipmentItem(userId: String, equipment: KitchenEquipmentItem): Result<KitchenEquipmentItem>
    suspend fun removeEquipmentItem(userId: String, equipmentId: String): Result<Unit>
    suspend fun addStaple(userId: String, staple: PantryStaple): Result<PantryStaple>
    suspend fun removeStaple(userId: String, stapleId: String): Result<Unit>
    fun observeInventory(userId: String): Flow<Result<KitchenInventory>>
    fun observeExpiringItems(userId: String): Flow<Result<List<KitchenItem>>>
}
