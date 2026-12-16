package com.example.annavo.data.remote.firestore

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.Kitchen
import com.example.annavo.domain.model.KitchenItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreKitchenDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val usersCollection = firestore.collection("users")

    suspend fun getKitchen(userId: String): Result<Kitchen> = try {
        val doc = usersCollection.document(userId).collection("kitchen").document("inventory").get().await()
        if (!doc.exists()) {
            return success(Kitchen(items = emptyList()))
        }
        val dto = doc.toObject(KitchenDto::class.java) ?: return success(Kitchen(items = emptyList()))
        success(dto.toDomain())
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get kitchen", e))
    }

    suspend fun saveKitchen(kitchen: Kitchen, userId: String): Result<Unit> = try {
        val dto = KitchenDto.fromDomain(kitchen)
        usersCollection.document(userId).collection("kitchen").document("inventory").set(dto).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to save kitchen", e))
    }

    suspend fun addItem(item: KitchenItem, userId: String): Result<Unit> = try {
        val dto = KitchenItemDto.fromDomain(item)
        usersCollection.document(userId).collection("kitchen").document("inventory")
            .collection("items").document(item.id).set(dto).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to add kitchen item", e))
    }

    suspend fun removeItem(itemId: String, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("kitchen").document("inventory")
            .collection("items").document(itemId).delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to remove kitchen item", e))
    }

    suspend fun updateItem(item: KitchenItem, userId: String): Result<Unit> = try {
        val dto = KitchenItemDto.fromDomain(item)
        usersCollection.document(userId).collection("kitchen").document("inventory")
            .collection("items").document(item.id).set(dto).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to update kitchen item", e))
    }

    fun observeKitchen(userId: String): Flow<Result<Kitchen>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("kitchen").document("inventory")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(failure(DomainError.Unknown("Snapshot error", error)))
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val dto = snapshot.toObject(KitchenDto::class.java)
                    trySend(success(dto?.toDomain() ?: Kitchen(items = emptyList())))
                } else {
                    trySend(success(Kitchen(items = emptyList())))
                }
            }
        awaitClose { listener.remove() }
    }

    fun observeKitchenItems(userId: String): Flow<Result<List<KitchenItem>>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("kitchen").document("inventory")
            .collection("items")
            .orderBy("addedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(failure(DomainError.Unknown("Snapshot error", error)))
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.mapNotNull { it.toObject(KitchenItemDto::class.java)?.toDomain() }
                    ?: emptyList()
                trySend(success(items))
            }
        awaitClose { listener.remove() }
    }
}
