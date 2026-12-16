package com.example.annavo.data.remote.firestore

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.DefaultKitchenCatalog
import com.example.annavo.domain.model.EquipmentCategory
import com.example.annavo.domain.model.Kitchen
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.PantryStaple
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class KitchenEquipmentDto(
    val id: String = "",
    val name: String = "",
    val category: String = EquipmentCategory.COOKWARE.name,
    val available: Boolean = true,
    val notes: String? = null,
    val isCustom: Boolean = false
) {
    fun toDomain(): KitchenEquipmentItem = KitchenEquipmentItem(
        id = id,
        name = name,
        category = EquipmentCategory.entries.firstOrNull { it.name == category } ?: EquipmentCategory.TOOLS,
        available = available,
        notes = notes,
        isCustom = isCustom
    )

    companion object {
        fun fromDomain(item: KitchenEquipmentItem): KitchenEquipmentDto = KitchenEquipmentDto(
            id = item.id,
            name = item.name,
            category = item.category.name,
            available = item.available,
            notes = item.notes,
            isCustom = item.isCustom
        )
    }
}

data class PantryStapleDto(
    val id: String = "",
    val name: String = ""
) {
    fun toDomain(): PantryStaple = PantryStaple(id = id, name = name)

    companion object {
        fun fromDomain(staple: PantryStaple): PantryStapleDto = PantryStapleDto(
            id = staple.id,
            name = staple.name
        )
    }
}

@Singleton
class FirestoreKitchenDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val usersCollection = firestore.collection("users")

    suspend fun getKitchen(userId: String): Result<Kitchen> = try {
        val userRef = usersCollection.document(userId)
        val equipmentSnap = userRef.collection("kitchen").get().await()
        val staplesSnap = userRef.collection("staples").get().await()
        val itemsSnap = userRef.collection("pantry").get().await()

        val equipment = if (equipmentSnap.isEmpty) {
            DefaultKitchenCatalog.equipment
        } else {
            equipmentSnap.documents.mapNotNull { it.toObject(KitchenEquipmentDto::class.java)?.toDomain() }
        }
        val staples = if (staplesSnap.isEmpty) {
            DefaultKitchenCatalog.staples
        } else {
            staplesSnap.documents.mapNotNull { it.toObject(PantryStapleDto::class.java)?.toDomain() }
        }
        val items = itemsSnap.documents.mapNotNull { it.toObject(KitchenItemDto::class.java)?.toDomain() }

        success(
            Kitchen(
                items = items,
                equipment = equipment,
                staples = staples,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get kitchen", e))
    }

    suspend fun saveKitchen(kitchen: Kitchen, userId: String): Result<Unit> = try {
        val userRef = usersCollection.document(userId)
        val batch = firestore.batch()
        kitchen.equipment.forEach { eq ->
            batch.set(userRef.collection("kitchen").document(eq.id), KitchenEquipmentDto.fromDomain(eq))
        }
        kitchen.staples.forEach { staple ->
            batch.set(userRef.collection("staples").document(staple.id), PantryStapleDto.fromDomain(staple))
        }
        kitchen.items.forEach { item ->
            batch.set(userRef.collection("pantry").document(item.id), KitchenItemDto.fromDomain(item))
        }
        batch.commit().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to save kitchen", e))
    }

    suspend fun saveEquipmentItem(item: KitchenEquipmentItem, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("kitchen").document(item.id)
            .set(KitchenEquipmentDto.fromDomain(item)).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to save equipment item", e))
    }

    suspend fun removeEquipmentItem(itemId: String, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("kitchen").document(itemId)
            .delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to remove equipment item", e))
    }

    suspend fun addStaple(staple: PantryStaple, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("staples").document(staple.id)
            .set(PantryStapleDto.fromDomain(staple)).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to add staple", e))
    }

    suspend fun removeStaple(stapleId: String, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("staples").document(stapleId)
            .delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to remove staple", e))
    }

    suspend fun addItem(item: KitchenItem, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("pantry").document(item.id)
            .set(KitchenItemDto.fromDomain(item)).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to add kitchen item", e))
    }

    suspend fun removeItem(itemId: String, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("pantry").document(itemId)
            .delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to remove kitchen item", e))
    }

    suspend fun updateItem(item: KitchenItem, userId: String): Result<Unit> = addItem(item, userId)

    fun observeKitchen(userId: String): Flow<Result<Kitchen>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("kitchen")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(failure(DomainError.Unknown("Snapshot error", error)))
                    return@addSnapshotListener
                }
                val equipment = snapshot?.documents
                    ?.mapNotNull { it.toObject(KitchenEquipmentDto::class.java)?.toDomain() }
                    ?.ifEmpty { DefaultKitchenCatalog.equipment }
                    ?: DefaultKitchenCatalog.equipment
                trySend(success(Kitchen(equipment = equipment)))
            }
        awaitClose { listener.remove() }
    }
}
