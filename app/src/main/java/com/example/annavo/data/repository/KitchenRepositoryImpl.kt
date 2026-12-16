package com.example.annavo.data.repository

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.data.local.room.AppDatabase
import com.example.annavo.data.local.room.KitchenEntity
import com.example.annavo.data.remote.firestore.FirestoreKitchenDataSource
import com.example.annavo.domain.model.DefaultKitchenCatalog
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.KitchenInventory
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.PantryStaple
import com.example.annavo.domain.repository.KitchenRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val kitchenJson = Json { ignoreUnknownKeys = true }

@Singleton
class KitchenRepositoryImpl @Inject constructor(
    private val firestoreDataSource: FirestoreKitchenDataSource,
    private val appDatabase: AppDatabase
) : KitchenRepository {

    override suspend fun getInventory(userId: String): Result<KitchenInventory> = withContext(Dispatchers.IO) {
        val localEntity = appDatabase.kitchenDao().getKitchenSync(userId)
        if (localEntity != null) {
            return@withContext success(localEntity.toDomain())
        }
        val remoteResult = if (userId != "guest") {
            firestoreDataSource.getKitchen(userId)
        } else {
            success(KitchenInventory())
        }
        remoteResult.onSuccess { kitchen ->
            appDatabase.kitchenDao().insertKitchen(kitchen.toEntity(userId))
        }
        remoteResult
    }

    override suspend fun getItem(userId: String, itemId: String): Result<KitchenItem> =
        getInventory(userId).flatMap { inventory ->
            val item = inventory.items.firstOrNull { it.id == itemId }
            if (item != null) success(item) else failure(DomainError.NotFound("KitchenItem", itemId))
        }

    override suspend fun addItem(userId: String, item: KitchenItem): Result<KitchenItem> = withContext(Dispatchers.IO) {
        val inventory = getInventory(userId).getOrElse { KitchenInventory() }
        val updated = inventory.copy(items = inventory.items + item, lastSyncedAt = System.currentTimeMillis())
        appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
        if (userId != "guest") {
            firestoreDataSource.addItem(item, userId)
        }
        success(item)
    }

    override suspend fun updateItem(userId: String, item: KitchenItem): Result<KitchenItem> = withContext(Dispatchers.IO) {
        val inventory = getInventory(userId).getOrElse { KitchenInventory() }
        val updated = inventory.copy(
            items = inventory.items.map { if (it.id == item.id) item else it },
            lastSyncedAt = System.currentTimeMillis()
        )
        appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
        if (userId != "guest") {
            firestoreDataSource.updateItem(item, userId)
        }
        success(item)
    }

    override suspend fun removeItem(userId: String, itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val inventory = getInventory(userId).getOrElse { KitchenInventory() }
        val updated = inventory.copy(
            items = inventory.items.filterNot { it.id == itemId },
            lastSyncedAt = System.currentTimeMillis()
        )
        appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
        if (userId != "guest") {
            firestoreDataSource.removeItem(itemId, userId)
        }
        success(Unit)
    }

    override suspend fun removeItems(userId: String, itemIds: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        val idSet = itemIds.toSet()
        val inventory = getInventory(userId).getOrElse { KitchenInventory() }
        val updated = inventory.copy(
            items = inventory.items.filterNot { it.id in idSet },
            lastSyncedAt = System.currentTimeMillis()
        )
        appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
        if (userId != "guest") {
            idSet.forEach { firestoreDataSource.removeItem(it, userId) }
        }
        success(Unit)
    }

    override suspend fun clearInventory(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleared = KitchenInventory(
            items = emptyList(),
            equipment = DefaultKitchenCatalog.equipment,
            staples = DefaultKitchenCatalog.staples,
            lastSyncedAt = System.currentTimeMillis()
        )
        appDatabase.kitchenDao().insertKitchen(cleared.toEntity(userId))
        if (userId != "guest") {
            firestoreDataSource.saveKitchen(cleared, userId)
        }
        success(Unit)
    }

    override suspend fun saveEquipmentItem(userId: String, equipment: KitchenEquipmentItem): Result<KitchenEquipmentItem> =
        withContext(Dispatchers.IO) {
            val inventory = getInventory(userId).getOrElse { KitchenInventory() }
            val exists = inventory.equipment.any { it.id == equipment.id }
            val updatedList = if (exists) {
                inventory.equipment.map { if (it.id == equipment.id) equipment else it }
            } else {
                inventory.equipment + equipment
            }
            val updated = inventory.copy(equipment = updatedList, lastSyncedAt = System.currentTimeMillis())
            appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
            if (userId != "guest") {
                firestoreDataSource.saveEquipmentItem(equipment, userId)
            }
            success(equipment)
        }

    override suspend fun removeEquipmentItem(userId: String, equipmentId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val inventory = getInventory(userId).getOrElse { KitchenInventory() }
            val updated = inventory.copy(
                equipment = inventory.equipment.filterNot { it.id == equipmentId },
                lastSyncedAt = System.currentTimeMillis()
            )
            appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
            if (userId != "guest") {
                firestoreDataSource.removeEquipmentItem(equipmentId, userId)
            }
            success(Unit)
        }

    override suspend fun addStaple(userId: String, staple: PantryStaple): Result<PantryStaple> =
        withContext(Dispatchers.IO) {
            val inventory = getInventory(userId).getOrElse { KitchenInventory() }
            val updated = inventory.copy(
                staples = (inventory.staples.filterNot { it.id == staple.id } + staple),
                lastSyncedAt = System.currentTimeMillis()
            )
            appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
            if (userId != "guest") {
                firestoreDataSource.addStaple(staple, userId)
            }
            success(staple)
        }

    override suspend fun removeStaple(userId: String, stapleId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val inventory = getInventory(userId).getOrElse { KitchenInventory() }
            val updated = inventory.copy(
                staples = inventory.staples.filterNot { it.id == stapleId },
                lastSyncedAt = System.currentTimeMillis()
            )
            appDatabase.kitchenDao().insertKitchen(updated.toEntity(userId))
            if (userId != "guest") {
                firestoreDataSource.removeStaple(stapleId, userId)
            }
            success(Unit)
        }

    override fun observeInventory(userId: String): Flow<Result<KitchenInventory>> {
        return appDatabase.kitchenDao().getKitchen(userId)
            .map { entity ->
                success(entity?.toDomain() ?: KitchenInventory())
            }
            .catch { emit(failure(DomainError.Unknown("Local observation error", it))) }
    }

    override fun observeExpiringItems(userId: String): Flow<Result<List<KitchenItem>>> {
        return observeInventory(userId).map { result ->
            result.map { it.expiringItems() }
        }
    }
}

private fun KitchenEntity.toDomain(): KitchenInventory {
    if (itemsJson.isBlank()) return KitchenInventory(lastSyncedAt = updatedAt)
    return try {
        kitchenJson.decodeFromString<KitchenInventory>(itemsJson)
    } catch (_: Exception) {
        val legacyItems: List<KitchenItem> = runCatching {
            kitchenJson.decodeFromString<List<KitchenItem>>(itemsJson)
        }.getOrDefault(emptyList())
        KitchenInventory(items = legacyItems, lastSyncedAt = updatedAt)
    }
}

private fun KitchenInventory.toEntity(userId: String): KitchenEntity {
    return KitchenEntity(
        userId = userId,
        itemsJson = kitchenJson.encodeToString(this),
        updatedAt = System.currentTimeMillis()
    )
}
